"use strict";

const YOUTUBE_API_BASE = "https://www.googleapis.com/youtube/v3";
const MIN_TUTORIAL_DURATION_SECONDS = 90;

/**
 * Exact seven existing Skill Up AI skill categories.
 * Never invent or rename categories outside this allowlist.
 */
const SKILL_QUERY_MAP = Object.freeze({
  DIGITAL_MARKETING: {
    categoryId: "DIGITAL_MARKETING",
    primaryQuery: "digital marketing full course tutorial SEO social media ads",
  },
  GRAPHIC_DESIGNING: {
    categoryId: "GRAPHIC_DESIGNING",
    primaryQuery: "graphic design course tutorial Canva Photoshop typography branding",
  },
  COMMUNICATION_SKILLS: {
    categoryId: "COMMUNICATION_SKILLS",
    primaryQuery: "communication skills training public speaking interview confidence tutorial",
  },
  AI_TOOLS_PROMPTING: {
    categoryId: "AI_TOOLS_PROMPTING",
    primaryQuery: "prompt engineering AI tools tutorial productivity workflow course",
  },
  FREELANCING: {
    categoryId: "FREELANCING",
    primaryQuery: "freelancing for beginners tutorial portfolio client proposals pricing",
  },
  COMPUTER_SKILLS: {
    categoryId: "COMPUTER_SKILLS",
    primaryQuery: "computer skills course tutorial Excel spreadsheets office productivity",
  },
  ENTREPRENEURSHIP: {
    categoryId: "ENTREPRENEURSHIP",
    primaryQuery: "entrepreneurship startup business model marketing sales tutorial course",
  },
});

const ISO_DURATION_REGEX = /^P(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?)?$/i;

function parseIsoDurationToSeconds(isoDuration) {
  if (typeof isoDuration !== "string" || !isoDuration.trim()) return 0;
  const match = ISO_DURATION_REGEX.exec(isoDuration.trim());
  if (!match) return 0;
  const days = Number(match[1] || 0);
  const hours = Number(match[2] || 0);
  const minutes = Number(match[3] || 0);
  const seconds = Number(match[4] || 0);
  return days * 86400 + hours * 3600 + minutes * 60 + seconds;
}

function formatDuration(totalSeconds) {
  const safe = Math.max(0, Math.floor(Number(totalSeconds) || 0));
  const hours = Math.floor(safe / 3600);
  const minutes = Math.floor((safe % 3600) / 60);
  const seconds = safe % 60;
  const pad = (n) => String(n).padStart(2, "0");
  return hours > 0 ? `${hours}:${pad(minutes)}:${pad(seconds)}` : `${minutes}:${pad(seconds)}`;
}

function extractBearerToken(req) {
  const rawHeader = (req.headers && (req.headers.authorization || req.headers.Authorization)) || "";
  if (typeof rawHeader !== "string") return null;
  const match = /^Bearer\s+([A-Za-z0-9\-._~+/]+=*)$/i.exec(rawHeader.trim());
  return match ? match[1] : null;
}

function normalizePath(req) {
  const raw = (req.path || req.url || "/").split("?")[0];
  return raw.replace(/\/+$/, "") || "/";
}

function createYouTubeProxyHandler({ getApiKey, verifyIdToken, fetchImpl = globalThis.fetch }) {
  if (typeof getApiKey !== "function") {
    throw new Error("getApiKey function is required");
  }
  if (typeof verifyIdToken !== "function") {
    throw new Error("verifyIdToken function is required");
  }

  return async function handleRequest(req, res) {
    res.set("Cache-Control", "no-store");
    res.set("X-Content-Type-Options", "nosniff");

    if (req.method !== "GET") {
      return res.status(405).json({ error: "Method not allowed. Use GET." });
    }

    const token = extractBearerToken(req);
    if (!token) {
      return res.status(401).json({ error: "Missing Authorization Bearer Firebase ID token." });
    }

    let decodedToken;
    try {
      decodedToken = await verifyIdToken(token);
      if (!decodedToken || !decodedToken.uid) {
        return res.status(401).json({ error: "Invalid Firebase authentication token." });
      }
    } catch (_err) {
      return res.status(401).json({ error: "Firebase ID token verification failed." });
    }

    const path = normalizePath(req);
    const apiKey = String(getApiKey() || "").trim();

    if (path === "/health" || path === "/") {
      return res.status(200).json({
        status: "ok",
        service: "skill-up-ai-youtube-proxy",
        authenticatedUid: decodedToken.uid,
        youtubeApiConfigured: apiKey.length > 0,
        supportedCategories: Object.keys(SKILL_QUERY_MAP),
      });
    }

    if (path !== "/youtube/candidates") {
      return res.status(404).json({ error: "Unknown endpoint." });
    }

    const rawCategoryId = String((req.query && req.query.categoryId) || "").trim().toUpperCase();
    const skillSpec = SKILL_QUERY_MAP[rawCategoryId];
    if (!skillSpec) {
      return res.status(400).json({
        error: "Unsupported skill categoryId. Must match one of the 7 existing Skill Up AI categories.",
        allowedCategories: Object.keys(SKILL_QUERY_MAP),
      });
    }

    if (!apiKey) {
      return res.status(503).json({
        error: "Server YouTube Data API v3 secret is not configured. Set YOUTUBE_API_KEY in Firebase Functions Secret Manager.",
      });
    }

    const parsedMax = Number((req.query && req.query.maxResults) || 15);
    const maxResults = Number.isFinite(parsedMax) ? Math.min(18, Math.max(5, Math.floor(parsedMax))) : 15;

    try {
      // 1. search.list (100 quota units)
      const searchUrl = new URL(`${YOUTUBE_API_BASE}/search`);
      searchUrl.searchParams.set("part", "snippet");
      searchUrl.searchParams.set("q", skillSpec.primaryQuery);
      searchUrl.searchParams.set("type", "video");
      searchUrl.searchParams.set("videoEmbeddable", "true");
      searchUrl.searchParams.set("safeSearch", "strict");
      searchUrl.searchParams.set("relevanceLanguage", "en");
      searchUrl.searchParams.set("order", "relevance");
      searchUrl.searchParams.set("maxResults", String(maxResults));
      searchUrl.searchParams.set("key", apiKey);

      const searchResp = await fetchImpl(searchUrl.toString());
      if (!searchResp.ok) {
        return mapUpstreamFailure(res, searchResp.status, await safeReadText(searchResp));
      }
      const searchJson = await searchResp.json();
      const videoIds = Array.from(
        new Set(
          (searchJson.items || [])
            .filter((item) => {
              const live = item?.snippet?.liveBroadcastContent || "";
              return !live || live.toLowerCase() === "none";
            })
            .map((item) => String(item?.id?.videoId || "").trim())
            .filter((id) => id.length > 0)
        )
      ).slice(0, 18);

      if (videoIds.length === 0) {
        return res.status(200).json({
          categoryId: skillSpec.categoryId,
          queryUsed: skillSpec.primaryQuery,
          candidates: [],
        });
      }

      // 2. Batched videos.list (1 quota unit)
      const videosUrl = new URL(`${YOUTUBE_API_BASE}/videos`);
      videosUrl.searchParams.set("part", "snippet,contentDetails,statistics,status");
      videosUrl.searchParams.set("id", videoIds.join(","));
      videosUrl.searchParams.set("key", apiKey);

      const videosResp = await fetchImpl(videosUrl.toString());
      if (!videosResp.ok) {
        return mapUpstreamFailure(res, videosResp.status, await safeReadText(videosResp));
      }
      const videosJson = await videosResp.json();
      const videoItems = Array.isArray(videosJson.items) ? videosJson.items : [];

      // 3. Batched channels.list (1 quota unit, optional enrichment)
      const channelIds = Array.from(
        new Set(
          videoItems
            .map((item) => String(item?.snippet?.channelId || "").trim())
            .filter((id) => id.length > 0)
        )
      );

      const channelMap = new Map();
      if (channelIds.length > 0) {
        try {
          const channelsUrl = new URL(`${YOUTUBE_API_BASE}/channels`);
          channelsUrl.searchParams.set("part", "snippet,statistics");
          channelsUrl.searchParams.set("id", channelIds.join(","));
          channelsUrl.searchParams.set("key", apiKey);
          const channelsResp = await fetchImpl(channelsUrl.toString());
          if (channelsResp.ok) {
            const channelsJson = await channelsResp.json();
            for (const ch of channelsJson.items || []) {
              if (ch && ch.id) channelMap.set(ch.id, ch);
            }
          }
        } catch (_err) {
          // Non-fatal enrichment failure; video snippet still includes channelTitle.
        }
      }

      const seenIds = new Set();
      const candidates = [];
      for (const item of videoItems) {
        const videoId = String(item?.id || "").trim();
        if (!videoId || seenIds.has(videoId)) continue;
        const snippet = item?.snippet;
        if (!snippet) continue;

        const privacy = item?.status?.privacyStatus;
        const isPublic = !privacy || String(privacy).toLowerCase() === "public";
        const isEmbeddable = item?.status?.embeddable !== false;
        if (!isPublic || !isEmbeddable) continue;

        const durationIso = String(item?.contentDetails?.duration || "");
        const durationSeconds = parseIsoDurationToSeconds(durationIso);
        if (durationSeconds < MIN_TUTORIAL_DURATION_SECONDS) continue;

        const title = String(snippet.title || "").trim();
        if (!title) continue;

        const channelId = String(snippet.channelId || "").trim();
        const ch = channelMap.get(channelId);
        const hiddenSubs = ch?.statistics?.hiddenSubscriberCount === true;
        const subCount = hiddenSubs
          ? -1
          : Number.isFinite(Number(ch?.statistics?.subscriberCount))
            ? Number(ch.statistics.subscriberCount)
            : -1;

        const thumb =
          snippet?.thumbnails?.high?.url ||
          snippet?.thumbnails?.medium?.url ||
          snippet?.thumbnails?.default?.url ||
          `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;

        const viewCount = Number.isFinite(Number(item?.statistics?.viewCount))
          ? Number(item.statistics.viewCount)
          : 0;
        const rawLike = item?.statistics?.likeCount;
        const likeCount = rawLike !== undefined && Number.isFinite(Number(rawLike)) ? Number(rawLike) : -1;

        seenIds.add(videoId);
        candidates.push({
          videoId,
          title: title.slice(0, 180),
          description: String(snippet.description || "").trim().slice(0, 600),
          channelId: channelId.slice(0, 64),
          channelTitle: String(ch?.snippet?.title || snippet.channelTitle || "Educational Creator")
            .trim()
            .slice(0, 100),
          thumbnailUrl: thumb,
          publishedAt: String(snippet.publishedAt || "").trim().slice(0, 40),
          durationIso,
          durationSeconds,
          durationLabel: formatDuration(durationSeconds),
          viewCount,
          likeCount,
          channelSubscriberCount: subCount,
          channelDescription: String(ch?.snippet?.description || "").trim().slice(0, 240),
          embeddable: true,
        });
      }

      return res.status(200).json({
        categoryId: skillSpec.categoryId,
        queryUsed: skillSpec.primaryQuery,
        candidates,
      });
    } catch (_err) {
      return res.status(502).json({
        error: "Unable to complete upstream YouTube Data API v3 request. Please try again later.",
      });
    }
  };
}

async function safeReadText(resp) {
  try {
    return (await resp.text()) || "";
  } catch (_err) {
    return "";
  }
}

function mapUpstreamFailure(res, status, rawBody) {
  const lower = String(rawBody || "").toLowerCase();
  if (status === 403 && (lower.includes("quotaexceeded") || lower.includes("daily limit"))) {
    return res.status(429).json({
      error: "YouTube Data API daily quota limit reached on the backend proxy. Cached Firestore playlists remain available.",
    });
  }
  if (status === 403 || status === 401 || status === 400) {
    return res.status(502).json({
      error: "Backend YouTube Data API v3 credential or API enablement error. Verify YOUTUBE_API_KEY in Firebase Secret Manager.",
    });
  }
  return res.status(502).json({
    error: `Upstream YouTube Data API returned HTTP ${status}.`,
  });
}

module.exports = {
  SKILL_QUERY_MAP,
  parseIsoDurationToSeconds,
  formatDuration,
  createYouTubeProxyHandler,
};
