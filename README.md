# SANJANA AI

A starter Android AI assistant app built with Kotlin and Jetpack Compose.
The app talks to a Cloudflare Worker backend (`backend/`) that calls Gemini,
so the API key never lives in the app or this repository.

## Build the APK

1. Open the **Actions** tab in this GitHub repository.
2. Select **Build SANJANA AI APK**.
3. Tap **Run workflow** (or wait for the build triggered by a push).
4. When the workflow succeeds, open the run and download the **SANJANA-AI-debug-apk** artifact.
5. Uninstall any older SANJANA AI build before installing the new one
   (CI debug builds are signed with a fresh key each run).

## Connect the real AI (one-time setup)

The app code is wired to the backend, but the backend must be deployed and
its URL pasted into the app:

1. Deploy the Worker in `backend/` to Cloudflare (see `backend/README.md`)
   and add the `GEMINI_API_KEY` secret in the Worker settings.
2. Open the deployed Worker URL in a browser — it should show
   `{"ok":true,...,"configured":true}`.
3. In `app/src/main/java/com/sanjanaai/app/MainActivity.kt`, replace
   `YOUR-SUBDOMAIN` in `BACKEND_URL` with the real Workers subdomain,
   e.g. `https://sanjana-ai-backend.<subdomain>.workers.dev/api/chat`.
   This URL is public and safe to commit. Never commit the API key.
4. Push — Actions builds a new APK that gives real AI replies.

## Current status

Kannada chat interface connected to the Gemini-backed Worker, with chat
history (last 12 turns), a typing indicator, error messages in Kannada,
and chat that survives screen rotation.
