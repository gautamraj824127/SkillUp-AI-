"use strict";

const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { createYouTubeProxyHandler } = require("./youtubeProxyHandler");

if (getApps().length === 0) {
  initializeApp();
}

const youtubeApiKeySecret = defineSecret("YOUTUBE_API_KEY");

const proxyHandler = createYouTubeProxyHandler({
  getApiKey: () => youtubeApiKeySecret.value() || process.env.YOUTUBE_API_KEY || "",
  verifyIdToken: (idToken) => getAuth().verifyIdToken(idToken),
});

exports.youtubeProxy = onRequest(
  {
    region: "us-central1",
    secrets: [youtubeApiKeySecret],
    timeoutSeconds: 30,
    maxInstances: 10,
    cors: false,
  },
  proxyHandler
);
