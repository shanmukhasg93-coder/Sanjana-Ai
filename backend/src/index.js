// SANJANA AI backend — Cloudflare Worker proxy for Gemini.
// The GEMINI_API_KEY secret lives only here (Worker settings), never in the app or repo.

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
  "Content-Type": "application/json; charset=utf-8",
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: corsHeaders });
}

// Best-effort per-IP rate limit. Worker isolates are short-lived and there can
// be several of them, so this slows down abuse but is not a hard guarantee.
// For a public launch, replace with Cloudflare rate-limiting rules / KV / D1
// plus real app authentication.
const RATE_LIMIT_PER_MINUTE = 20;
const hits = new Map();

function isRateLimited(request) {
  const ip = request.headers.get("cf-connecting-ip") || "unknown";
  const now = Date.now();
  const windowStart = now - 60_000;
  const recent = (hits.get(ip) || []).filter((t) => t > windowStart);
  recent.push(now);
  hits.set(ip, recent);
  if (hits.size > 5000) hits.clear(); // keep memory bounded
  return recent.length > RATE_LIMIT_PER_MINUTE;
}

const SYSTEM_PROMPT =
  "You are SANJANA AI, a friendly personal AI assistant. " +
  "Reply in the same language and script the user writes in: " +
  "Kannada script for Kannada, English for English, and so on. " +
  "Keep answers clear, simple and helpful. Do not claim to be human.";

function cleanHistory(history) {
  if (!Array.isArray(history)) return [];
  const cleaned = [];
  for (const item of history.slice(-12)) {
    if (!item || typeof item.text !== "string") continue;
    const text = item.text.trim().slice(0, 4000);
    if (!text) continue;
    cleaned.push({
      role: item.role === "model" ? "model" : "user",
      parts: [{ text }],
    });
  }
  // Gemini expects the conversation to start with a user turn.
  while (cleaned.length && cleaned[0].role !== "user") cleaned.shift();
  return cleaned;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders });
    }

    // Health check: open the Worker URL in a browser to confirm it is deployed.
    if (request.method === "GET" && (url.pathname === "/" || url.pathname === "/health")) {
      return json({ ok: true, service: "sanjana-ai-backend", configured: Boolean(env.GEMINI_API_KEY) });
    }

    if (url.pathname !== "/api/chat") {
      return json({ error: "Not found. Use POST /api/chat." }, 404);
    }
    if (request.method !== "POST") {
      return json({ error: "Method not allowed. Use POST." }, 405);
    }
    if (!env.GEMINI_API_KEY) {
      return json({ error: "Backend is not configured yet." }, 503);
    }
    if (isRateLimited(request)) {
      return json({ error: "Too many requests. Please wait a minute and try again." }, 429);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ error: "Invalid JSON request." }, 400);
    }

    const message = typeof body.message === "string" ? body.message.trim() : "";
    if (!message || message.length > 4000) {
      return json({ error: "Message must contain 1 to 4000 characters." }, 400);
    }

    const contents = cleanHistory(body.history);
    contents.push({ role: "user", parts: [{ text: message }] });

    const model = env.GEMINI_MODEL || "gemini-2.5-flash";
    const upstreamUrl =
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;

    let upstream;
    try {
      upstream = await fetch(upstreamUrl, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": env.GEMINI_API_KEY,
        },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: SYSTEM_PROMPT }] },
          contents,
          generationConfig: {
            maxOutputTokens: 1024,
            // gemini-2.5-flash is a thinking model; without this, thinking
            // tokens can eat the whole budget and return an empty reply.
            thinkingConfig: { thinkingBudget: 0 },
          },
        }),
      });
    } catch {
      return json({ error: "Could not reach the AI service." }, 502);
    }

    let result;
    try {
      result = await upstream.json();
    } catch {
      return json({ error: "AI service returned an unreadable response." }, 502);
    }

    if (!upstream.ok) {
      // Do not expose provider details or credentials to the app.
      return json({ error: "AI service is temporarily unavailable. Please try again later." }, 502);
    }

    const answer = result?.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();

    if (!answer) {
      return json({ error: "The AI did not return a text response." }, 502);
    }
    return json({ reply: answer });
  },
};
