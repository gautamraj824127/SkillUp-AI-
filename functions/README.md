# Skill Up AI — Secure YouTube Proxy (Firebase Cloud Functions v2)

This backend proxy keeps `YOUTUBE_API_KEY` exclusively in **Firebase Secret Manager** so zero API keys are ever compiled into the Android APK. Every request requires a valid Firebase Auth Bearer ID token and restricts queries to the 7 existing Skill Up AI skill categories.

- **Firebase Project**: `gen-lang-client-0373520660` (Blaze plan + YouTube Data API v3 enabled)
- **Function Export**: `youtubeProxy`
- **Region**: `us-central1` (Cloud Functions v2 / Cloud Run)
- **Routes**:
  - `GET /health` — verifies Firebase ID token and server `YOUTUBE_API_KEY` readiness
  - `GET /youtube/candidates?categoryId=<SKILL_ID>&maxResults=15` — fetches filtered educational videos

## Quick Local Terminal Deploy (Recommended)

After exporting the project ZIP from AI Studio or cloning your GitHub repo locally:

1. Authenticate Firebase CLI (Node.js 20+ required):
   ```bash
   firebase login
   ```
2. Run the guided deployment script from the project root:
   ```bash
   bash functions/deploy.sh
   ```
   The script automatically:
   - Verifies Node.js 20+ and Firebase CLI login
   - Installs dependencies in `functions/` and runs the 7/7 proxy security & unit tests
   - Checks whether `YOUTUBE_API_KEY` is already stored in Firebase Secret Manager (prompts once if not set)
   - Deploys **only** `functions:youtubeProxy` to `us-central1` (leaves Firestore rules untouched)
   - Queries Firebase CLI and prints your **real live HTTPS URL**

## Manual Step-by-Step Alternative

```bash
firebase login
cd functions && npm install && npm test && cd ..
firebase functions:secrets:set YOUTUBE_API_KEY --project gen-lang-client-0373520660
firebase deploy --only functions:youtubeProxy --project gen-lang-client-0373520660
firebase functions:list --project gen-lang-client-0373520660
```

## Next Step After Deployment

Copy the exact live HTTPS URL printed by Firebase CLI (`https://youtubeproxy-...-uc.a.run.app/` or `https://us-central1-gen-lang-client-0373520660.cloudfunctions.net/youtubeProxy/`) into **`YOUTUBE_PROXY_BASE_URL`** in the **AI Studio Secrets panel**, then rebuild the APK and test live connectivity in **Profile → Admin Dashboard → Diagnostics**.
