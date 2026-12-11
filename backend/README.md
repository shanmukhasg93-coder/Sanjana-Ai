# SANJANA AI backend

This folder contains a Cloudflare Worker that keeps the Gemini API key on the server.

## Required setup (adult/guardian should manage the cloud account and billing settings)

1. Create a Cloudflare Workers project for this repository.
2. Add the secret named `GEMINI_API_KEY` in the Worker settings. Never put the key in GitHub, Android source code, or chat.
3. Deploy the Worker.
4. Test the deployed `/api/chat` endpoint with a POST JSON body: `{"message":"Hello" }`.
5. Configure the Android app with the deployed HTTPS Worker URL.

## Endpoint

- Method: POST
- Path: `/api/chat`
- JSON request: `{"message":"ನಮಸ್ಕಾರ" }`
- JSON success response: `{"reply":"..." }`

The Worker accepts messages up to 4,000 characters. The model is configurable with `GEMINI_MODEL` and defaults to `gemini-2.5-flash`.

## Before public launch

This starter endpoint is not yet protected against automated abuse. Before making it publicly available, add server-side rate limiting and an app/user authentication mechanism, set restrictive allowed origins if using a web client, and configure spending/usage alerts. CORS is not authentication. Do not ship the Android app with a Gemini API key.
