#!/usr/bin/env bash
set -euo pipefail

PROJECT_ID="gen-lang-client-0373520660"
REGION="us-central1"
FUNCTION_NAME="youtubeProxy"
SECRET_NAME="YOUTUBE_API_KEY"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"

echo "============================================================"
echo " Skill Up AI — Secure YouTube Proxy Deployment (${REGION})"
echo " Firebase Project: ${PROJECT_ID}"
echo "============================================================"

# 1. Verify required local CLI tools
if ! command -v node >/dev/null 2>&1; then
  echo "ERROR: Node.js is not installed. Install Node.js 20+ first."
  exit 1
fi

NODE_MAJOR="$(node -p "process.versions.node.split('.')[0]")"
if [ "${NODE_MAJOR}" -lt 20 ]; then
  echo "ERROR: Node.js 20+ is required (found $(node -v))."
  exit 1
fi

if ! command -v npm >/dev/null 2>&1; then
  echo "ERROR: npm is not installed."
  exit 1
fi

if ! command -v firebase >/dev/null 2>&1; then
  echo "ERROR: Firebase CLI is not installed. Run: npm install -g firebase-tools"
  exit 1
fi

# 2. Verify Firebase CLI login
LOGIN_OUTPUT="$(firebase login:list 2>&1 || true)"
if echo "${LOGIN_OUTPUT}" | grep -qi "No authorized accounts"; then
  echo "ERROR: Firebase CLI is not logged in."
  echo "Run 'firebase login' first, then re-run: bash functions/deploy.sh"
  exit 1
fi
echo "[1/5] Firebase CLI authenticated ($(firebase --version))."

# 3. Install Cloud Function dependencies and run unit/security tests
echo "[2/5] Installing functions/ dependencies and running pre-deploy tests..."
(cd "${SCRIPT_DIR}" && npm install && npm test)

# 4. Ensure YOUTUBE_API_KEY exists in Firebase Secret Manager (never stored on disk)
echo "[3/5] Checking Secret Manager secret '${SECRET_NAME}' on ${PROJECT_ID}..."
if firebase functions:secrets:access "${SECRET_NAME}" --project "${PROJECT_ID}" >/dev/null 2>&1; then
  echo "      Secret '${SECRET_NAME}' is already configured in Firebase Secret Manager."
else
  echo "      Secret '${SECRET_NAME}' is not set yet. Enter your YouTube Data API v3 key below:"
  firebase functions:secrets:set "${SECRET_NAME}" --project "${PROJECT_ID}"
fi

# 5. Deploy strictly the youtubeProxy Cloud Function v2
echo "[4/5] Deploying functions:${FUNCTION_NAME} to ${REGION}..."
(cd "${ROOT_DIR}" && firebase deploy --only "functions:${FUNCTION_NAME}" --project "${PROJECT_ID}")

# 6. Retrieve and print the real deployed HTTPS trigger URL
echo "[5/5] Retrieving live deployed HTTPS endpoint URL..."
LIVE_URL="$(
  cd "${ROOT_DIR}" && \
  firebase functions:list --project "${PROJECT_ID}" --json 2>/dev/null | \
  node -e '
    const fs = require("fs");
    try {
      const parsed = JSON.parse(fs.readFileSync(0, "utf8"));
      const list = Array.isArray(parsed) ? parsed : (parsed.result || []);
      const fn = list.find(
        (item) => item && item.id === "youtubeProxy" && (!item.region || item.region === "us-central1")
      );
      const url = fn && (fn.uri || (fn.httpsTrigger && fn.httpsTrigger.url) || fn.url);
      if (url) process.stdout.write(url.endsWith("/") ? url : `${url}/`);
    } catch (_) {}
  ' || true
)"

echo ""
echo "============================================================"
if [ -n "${LIVE_URL}" ]; then
  echo " DEPLOYMENT SUCCEEDED!"
  echo " Verified Live HTTPS URL (copy into AI Studio Secrets):"
  echo ""
  echo "   YOUTUBE_PROXY_BASE_URL=${LIVE_URL}"
  echo ""
else
  echo " DEPLOYMENT SUCCEEDED!"
  echo " Run the command below to view your live Function URL:"
  echo "   firebase functions:list --project ${PROJECT_ID}"
fi
echo "============================================================"
