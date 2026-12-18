"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  SKILL_QUERY_MAP,
  parseIsoDurationToSeconds,
  formatDuration,
  createYouTubeProxyHandler,
} = require("../youtubeProxyHandler");

function createMockRes() {
  const headers = {};
  return {
    statusCode: 200,
    headers,
    body: null,
    set(k, v) {
      headers[k.toLowerCase()] = v;
    },
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(payload) {
      this.body = payload;
      return this;
    },
  };
}

test("All 7 exact Skill Up AI skill categories are present in the server allowlist", () => {
  const keys = Object.keys(SKILL_QUERY_MAP).sort();
  assert.deepEqual(keys, [
    "AI_TOOLS_PROMPTING",
    "COMMUNICATION_SKILLS",
    "COMPUTER_SKILLS",
    "DIGITAL_MARKETING",
    "ENTREPRENEURSHIP",
    "FREELANCING",
    "GRAPHIC_DESIGNING",
  ]);
});

test("Rejects missing or invalid Firebase Bearer token with 401 Unauthorized", async () => {
  const handler = createYouTubeProxyHandler({
    getApiKey: () => "AIzaServerOnlySecret",
    verifyIdToken: async () => {
      throw new Error("invalid token");
    },
  });

  const resMissing = createMockRes();
  await handler({ method: "GET", path: "/youtube/candidates", headers: {}, query: { categoryId: "FREELANCING" } }, resMissing);
  assert.equal(resMissing.statusCode, 401);

  const resInvalid = createMockRes();
  await handler(
    { method: "GET", path: "/youtube/candidates", headers: { authorization: "Bearer bad.token.here" }, query: { categoryId: "FREELANCING" } },
    resInvalid
  );
  assert.equal(resInvalid.statusCode, 401);
});

test("Rejects invented or unsupported skill category with 400 Bad Request", async () => {
  const handler = createYouTubeProxyHandler({
    getApiKey: () => "AIzaServerOnlySecret",
    verifyIdToken: async () => ({ uid: "student_123" }),
  });

  const res = createMockRes();
  await handler(
    {
      method: "GET",
      path: "/youtube/candidates",
      headers: { authorization: "Bearer valid_token_123" },
      query: { categoryId: "CRYPTO_SCAM" },
    },
    res
  );
  assert.equal(res.statusCode, 400);
  assert.equal(res.body.allowedCategories.length, 7);
});

test("Health endpoint verifies Firebase auth and reports key readiness without exposing secret", async () => {
  const handler = createYouTubeProxyHandler({
    getApiKey: () => "AIzaServerOnlySecret",
    verifyIdToken: async () => ({ uid: "admin_uid_01" }),
  });

  const res = createMockRes();
  await handler(
    { method: "GET", path: "/health", headers: { authorization: "Bearer valid_token_123" }, query: {} },
    res
  );
  assert.equal(res.statusCode, 200);
  assert.equal(res.body.status, "ok");
  assert.equal(res.body.youtubeApiConfigured, true);
  assert.equal(res.body.authenticatedUid, "admin_uid_01");
  assert.equal(JSON.stringify(res.body).includes("AIzaServerOnlySecret"), false);
});

test("Returns safe 503 when server YOUTUBE_API_KEY secret is unset", async () => {
  const handler = createYouTubeProxyHandler({
    getApiKey: () => "",
    verifyIdToken: async () => ({ uid: "student_123" }),
  });

  const res = createMockRes();
  await handler(
    {
      method: "GET",
      path: "/youtube/candidates",
      headers: { authorization: "Bearer valid_token_123" },
      query: { categoryId: "DIGITAL_MARKETING" },
    },
    res
  );
  assert.equal(res.statusCode, 503);
});

test("Merges search, videos, and channels metadata while filtering Shorts and non-embeddable videos", async () => {
  const seenUrls = [];
  const fakeFetch = async (url) => {
    seenUrls.push(url);
    if (url.includes("/search?")) {
      return {
        ok: true,
        status: 200,
        json: async () => ({
          items: [
            { id: { videoId: "vidGood12345" }, snippet: { liveBroadcastContent: "none" } },
            { id: { videoId: "vidShort1234" }, snippet: { liveBroadcastContent: "none" } },
            { id: { videoId: "vidBlocked12" }, snippet: { liveBroadcastContent: "none" } },
          ],
        }),
      };
    }
    if (url.includes("/videos?")) {
      return {
        ok: true,
        status: 200,
        json: async () => ({
          items: [
            {
              id: "vidGood12345",
              snippet: {
                title: "Complete Digital Marketing Course",
                description: "Learn SEO and analytics",
                channelId: "UC_edu_1",
                channelTitle: "EduHub",
                publishedAt: "2025-11-10T00:00:00Z",
                thumbnails: { high: { url: "https://i.ytimg.com/vi/vidGood12345/hqdefault.jpg" } },
              },
              contentDetails: { duration: "PT22M15S" },
              statistics: { viewCount: "120000", likeCount: "4800" },
              status: { privacyStatus: "public", embeddable: true },
            },
            {
              id: "vidShort1234",
              snippet: { title: "Quick Short", channelId: "UC_edu_1", channelTitle: "EduHub" },
              contentDetails: { duration: "PT40S" },
              statistics: { viewCount: "5000" },
              status: { privacyStatus: "public", embeddable: true },
            },
            {
              id: "vidBlocked12",
              snippet: { title: "Non-embeddable video", channelId: "UC_edu_1", channelTitle: "EduHub" },
              contentDetails: { duration: "PT15M00S" },
              statistics: { viewCount: "10000" },
              status: { privacyStatus: "public", embeddable: false },
            },
          ],
        }),
      };
    }
    return {
      ok: true,
      status: 200,
      json: async () => ({
        items: [
          {
            id: "UC_edu_1",
            snippet: { title: "EduHub Official", description: "Practical skills channel" },
            statistics: { subscriberCount: "350000", hiddenSubscriberCount: false },
          },
        ],
      }),
    };
  };

  const handler = createYouTubeProxyHandler({
    getApiKey: () => "AIzaServerOnlySecret",
    verifyIdToken: async () => ({ uid: "student_123" }),
    fetchImpl: fakeFetch,
  });

  const res = createMockRes();
  await handler(
    {
      method: "GET",
      path: "/youtube/candidates",
      headers: { authorization: "Bearer valid_token_123" },
      query: { categoryId: "DIGITAL_MARKETING", maxResults: "10" },
    },
    res
  );

  assert.equal(res.statusCode, 200);
  assert.equal(seenUrls.length, 3);
  assert.equal(res.body.candidates.length, 1);
  assert.equal(res.body.candidates[0].videoId, "vidGood12345");
  assert.equal(res.body.candidates[0].channelTitle, "EduHub Official");
  assert.equal(res.body.candidates[0].durationLabel, "22:15");
  assert.equal(res.body.candidates[0].channelSubscriberCount, 350000);
  assert.equal(JSON.stringify(res.body).includes("AIzaServerOnlySecret"), false);
});

test("ISO-8601 duration parser formats hours, minutes, and seconds accurately", () => {
  assert.equal(parseIsoDurationToSeconds("PT1H04M09S"), 3849);
  assert.equal(formatDuration(3849), "1:04:09");
  assert.equal(formatDuration(95), "1:35");
});
