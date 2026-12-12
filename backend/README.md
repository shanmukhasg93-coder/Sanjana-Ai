# SANJANA AI backend

This folder contains a Cloudflare Worker that keeps the Gemini API key on the server.

## Required setup (adult/guardian should manage the cloud account and billing settings)

1. Create a Cloudflare Workers project for this repository
   (or run `npx wrangler deploy` from this `backend/` folder).
2. Add the secret named `GEMINI_API_KEY` in the Worker settings. Never put the key in GitHub, Android source code, or chat.
3. Deploy the Worker.
4. Open the deployed Worker URL in a browser — `GET /` is a health check and
   should return `{"ok":true,"service":"sanjana-ai-backend","configured":true}`.
   If `configured` is `false`, the secret is missing.
5. Test the chat endpoint with a POST JSON body: `{"message":"Hello"}` to `/api/chat`.
6. Put the deployed URL into `BACKEND_URL` in the Android app's
   `MainActivity.kt` (replace `YOUR-SUBDOMAIN`). The URL is public; the key is not.

## Endpoint

- Method: POST
- Path: `/api/chat` (other paths return 404)
- JSON request: `{"message":"ನಮಸ್ಕಾರ","history":[{"role":"user","text":"..."},{"role":"model","text":"..."}]}`
  (`history` is optional, last 12 turns are used)
- JSON success response: `{"reply":"..."}`

The Worker accepts messages up to 4,000 characters, replies in the user's
language via a system prompt, and has a best-effort per-IP rate limit
(20 requests/minute). The model is configurable with `GEMINI_MODEL` and
defaults to `gemini-2.5-flash`.

## Before public launch

The built-in rate limit is best-effort only (Worker isolates are
short-lived). Before making this publicly available, add Cloudflare
rate-limiting rules and an app/user authentication mechanism, set
restrictive allowed origins if using a web client, and configure
spending/usage alerts. CORS is not authentication. Do not ship the
Android app with a Gemini API key.
