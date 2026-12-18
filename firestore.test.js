const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A_UID = "student_a_101";
const STUDENT_B_UID = "student_b_202";
const ADMIN_UID = "admin_creator_999";
const ADMIN_EMAIL = "gautam824127000@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCoursePayload(createdBy = ADMIN_UID, published = true) {
  const now = new Date(Date.now() - 2000);
  return {
    titleEn: "Digital Marketing Mastery",
    titleHi: "डिजिटल मार्केटिंग मास्टरी",
    category: "DIGITAL_MARKETING",
    descriptionEn: "Learn SEO, social media campaigns, and practical analytics from scratch.",
    descriptionHi: "शुरुआत से SEO, सोशल मीडिया कैंपेन और प्रैक्टिकल एनालिटिक्स सीखें।",
    level: "BEGINNER",
    instructor: "Priya Sharma",
    durationLabel: "4 Weeks",
    thumbnailKey: "digital_ai",
    rating: 4.8,
    lessonCount: 3,
    published,
    createdBy,
    createdAt: now,
    updatedAt: now,
  };
}

function validLessonPayload(courseId = "course_dm_01") {
  const now = new Date(Date.now() - 2000);
  return {
    courseId,
    orderIndex: 0,
    titleEn: "SEO & Search Fundamentals",
    titleHi: "SEO और सर्च की मूल बातें",
    contentEn: "Search Engine Optimization helps businesses rank organically by matching user intent and quality content.",
    contentHi: "सर्च इंजन ऑप्टिमाइजेशन वेबसाइट को गूगल पर ऊपर लाने में मदद करता है।",
    durationMinutes: 15,
    materials: [
      { title: "SEO Checklist PDF", type: "PDF", url: "https://skillup.ai/guides/seo" }
    ],
    quizQuestions: [
      {
        question: "What does SEO stand for?",
        options: ["Search Engine Optimization", "Social Email Outreach", "Sales Engine Order", "Site Event Output"],
        correctIndex: 0,
        explanation: "SEO stands for Search Engine Optimization."
      }
    ],
    published: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validUserProfile(userId = STUDENT_A_UID) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    displayName: "Aarav Verma",
    careerGoal: "Digital Marketer",
    language: "en",
    xp: 120,
    streakDays: 3,
    favoriteCourseIds: ["course_dm_01"],
    enrolledCoursesCount: 1,
    completedCoursesCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validEnrollmentPayload(userId = STUDENT_A_UID, courseId = "course_dm_01") {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    courseId,
    courseTitle: "Digital Marketing Mastery",
    courseCategory: "DIGITAL_MARKETING",
    completedLessonIds: [],
    progressPercent: 0,
    quizBestScore: 0,
    status: "active",
    createdAt: now,
    updatedAt: now,
  };
}

function validDailyTaskPayload(userId = STUDENT_A_UID) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    titleEn: "Write 3 ChatGPT prompts for resume review",
    titleHi: "रिज्यूमे रिव्यू के लिए 3 AI प्रॉम्प्ट लिखें",
    category: "AI_TOOLS_PROMPTING",
    xpReward: 25,
    dateKey: "2026-12-02",
    completed: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validCertificatePayload(userId = STUDENT_A_UID, courseId = "course_dm_01") {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    studentName: "Aarav Verma",
    courseId,
    courseTitle: "Digital Marketing Mastery",
    scorePercent: 90,
    verificationCode: "SUA-2026-DM01",
    status: "issued",
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("courses").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(STUDENT_A_UID).get());
  await assertFails(unauthDb.collection("certificates").where("userId", "==", STUDENT_A_UID).get());
  await assertFails(unauthDb.collection("courses").doc("course_dm_01").set(validCoursePayload()));
});

test("Verified Admin can create, update, and delete courses & lessons; students and unverified admin email cannot", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const studentDb = testEnv
    .authenticatedContext(STUDENT_A_UID, { email: "student@example.com", email_verified: true })
    .firestore();

  // Verified Admin creates course and lesson
  await assertSucceeds(adminDb.collection("courses").doc("course_dm_01").set(validCoursePayload()));
  await assertSucceeds(
    adminDb.collection("courses").doc("course_dm_01").collection("lessons").doc("lesson_1").set(validLessonPayload())
  );

  // Email spoofing test (email_verified == false) MUST FAIL
  await assertFails(spoofedAdminDb.collection("courses").doc("course_spoof").set(validCoursePayload("spoof_uid")));

  // Student cannot create or modify courses
  await assertFails(studentDb.collection("courses").doc("course_hack").set(validCoursePayload(STUDENT_A_UID)));
  await assertFails(
    studentDb.collection("courses").doc("course_dm_01").update({ titleEn: "Hacked", updatedAt: new Date(Date.now() - 1000) })
  );

  // Student CAN query published courses & lessons (matching Kotlin queries)
  await assertSucceeds(studentDb.collection("courses").where("published", "==", true).get());
  await assertSucceeds(
    studentDb.collection("courses").doc("course_dm_01").collection("lessons").where("published", "==", true).get()
  );

  // Unfiltered course list fails for non-admin student
  await assertFails(studentDb.collection("courses").get());

  // Verified Admin can update course preserving createdAt
  await assertSucceeds(
    adminDb.collection("courses").doc("course_dm_01").update({
      titleEn: "Digital Marketing Pro 2026",
      lessonCount: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cannot tamper with immutable createdAt
  await assertFails(
    adminDb.collection("courses").doc("course_dm_01").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Atomic WriteBatch creating a brand-new course and its lesson together succeeds
  const seedBatch = adminDb.batch();
  seedBatch.set(adminDb.collection("courses").doc("course_ai_seed"), validCoursePayload());
  seedBatch.set(
    adminDb.collection("courses").doc("course_ai_seed").collection("lessons").doc("ai_l1"),
    validLessonPayload("course_ai_seed")
  );
  await assertSucceeds(seedBatch.commit());

  // Creating an orphan lesson without a parent course still fails
  await assertFails(
    adminDb.collection("courses").doc("nonexistent_course").collection("lessons").doc("orphan_l1")
      .set(validLessonPayload("nonexistent_course"))
  );
});

test("User profile isolation, shadow update rejection, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(aliceDb.collection("users").doc(STUDENT_A_UID).set(validUserProfile(STUDENT_A_UID)));

  // Partial update of allowed keys succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).update({
      language: "hi",
      xp: 170,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field (role / isAdmin) MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp tampering MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/list/write MUST FAIL
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).update({ xp: 0, updatedAt: new Date(Date.now() - 1000) }));

  // Verified Admin CAN list users for Admin Dashboard progress tracking
  await assertSucceeds(adminDb.collection("users").get());
});

test("Enrollments, daily tasks, and terminal state locking", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("courses").doc("course_dm_01").set(validCoursePayload());
  });

  const aliceDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();

  // Enrollment requires existing parent course
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("enrollments").doc("course_dm_01").set(
      validEnrollmentPayload(STUDENT_A_UID, "course_dm_01")
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("enrollments").doc("nonexistent_course").set(
      validEnrollmentPayload(STUDENT_A_UID, "nonexistent_course")
    )
  );

  // Complete enrollment and verify terminal state lock prevents student downgrade to active
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("enrollments").doc("course_dm_01").update({
      completedLessonIds: ["lesson_1"],
      progressPercent: 100,
      quizBestScore: 95,
      status: "completed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("enrollments").doc("course_dm_01").update({
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Subcollection list works for owner, denied for other users
  await assertSucceeds(aliceDb.collection("users").doc(STUDENT_A_UID).collection("enrollments").get());
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).collection("enrollments").get());

  // Daily tasks CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("dailyTasks").doc("task_1").set(
      validDailyTaskPayload(STUDENT_A_UID)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("dailyTasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(STUDENT_A_UID).collection("dailyTasks").get());
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).collection("dailyTasks").get());
});

test("Certificates ownership, filtered queries, and Admin management", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("courses").doc("course_dm_01").set(validCoursePayload());
  });

  const aliceDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Student earns certificate for existing course
  await assertSucceeds(
    aliceDb.collection("certificates").doc("cert_dm_01").set(validCertificatePayload(STUDENT_A_UID, "course_dm_01"))
  );

  // Student cannot forge a certificate for another user
  await assertFails(
    aliceDb.collection("certificates").doc("cert_forged").set(validCertificatePayload(STUDENT_B_UID, "course_dm_01"))
  );

  // Filtered query succeeds for owner; unfiltered fails for student
  await assertSucceeds(aliceDb.collection("certificates").where("userId", "==", STUDENT_A_UID).get());
  await assertFails(aliceDb.collection("certificates").get());
  await assertFails(bobDb.collection("certificates").doc("cert_dm_01").get());

  // Student cannot update or delete certificate; Admin can revoke/update
  await assertFails(
    aliceDb.collection("certificates").doc("cert_dm_01").update({
      scorePercent: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("certificates").doc("cert_dm_01").update({
      status: "revoked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(adminDb.collection("certificates").get());
});

function validYouTubePlaylistPayload(refreshedBy = STUDENT_A_UID, categoryId = "DIGITAL_MARKETING", ageMs = 2000) {
  const ts = new Date(Date.now() - ageMs);
  return {
    categoryId,
    skillNameEn: "Digital Marketing",
    skillNameHi: "डिजिटल मार्केटिंग",
    searchQueryUsed: "digital marketing full course tutorial SEO social media ads",
    sourceScopeNote: "Curated from a targeted sample of public embeddable YouTube tutorials for this skill.",
    published: true,
    videoCount: 1,
    beginnerCount: 1,
    intermediateCount: 0,
    advancedCount: 0,
    averageAiScore: 88,
    featuredChannels: ["Learn Digital Academy"],
    videos: [
      {
        videoId: "dQw4w9WgXcQ",
        title: "Digital Marketing Complete Beginner Course",
        channelId: "UC_demo_01",
        channelTitle: "Learn Digital Academy",
        thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
        durationSeconds: 1840,
        durationLabel: "30:40",
        publishedAt: "2025-11-12T10:00:00Z",
        viewCount: 145000,
        likeCount: 6200,
        channelSubscriberCount: 320000,
        level: "BEGINNER",
        sequenceOrder: 1,
        aiQualityScore: 88,
        relevanceScore: 92,
        educationalScore: 90,
        engagementScore: 84,
        freshnessScore: 86,
        aiRationale: "Clear step-by-step introduction covering SEO and social media fundamentals."
      }
    ],
    refreshedBy,
    refreshedAt: ts,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validYouTubeProgressPayload(userId = STUDENT_A_UID, categoryId = "DIGITAL_MARKETING") {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    categoryId,
    completedVideoIds: ["dQw4w9WgXcQ"],
    lastWatchedVideoId: "dQw4w9WgXcQ",
    totalVideosCount: 6,
    progressPercent: 16,
    createdAt: now,
    updatedAt: now,
  };
}

test("YouTube AI playlists enforce 7 valid categories, 24h stale-cache guard, and filtered reads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Unauthenticated read/write blocked
  await assertFails(unauthDb.collection("youtubePlaylists").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").set(validYouTubePlaylistPayload())
  );

  // Invalid invented category name MUST FAIL
  await assertFails(
    aliceDb.collection("youtubePlaylists").doc("CRYPTO_TRADING").set(
      validYouTubePlaylistPayload(STUDENT_A_UID, "CRYPTO_TRADING")
    )
  );

  // Student can create initial missing playlist for valid existing category
  await assertSucceeds(
    aliceDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").set(
      validYouTubePlaylistPayload(STUDENT_A_UID, "DIGITAL_MARKETING")
    )
  );

  // Student filtered list query succeeds; unfiltered student list fails; Admin unfiltered succeeds
  await assertSucceeds(aliceDb.collection("youtubePlaylists").where("published", "==", true).get());
  await assertFails(aliceDb.collection("youtubePlaylists").get());
  await assertSucceeds(adminDb.collection("youtubePlaylists").get());

  // Fresh cache (< 24h) CANNOT be overwritten by a regular student
  await assertFails(
    bobDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").update({
      averageAiScore: 91,
      refreshedBy: STUDENT_B_UID,
      refreshedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin CAN refresh fresh cache anytime
  await assertSucceeds(
    adminDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").update({
      averageAiScore: 91,
      refreshedBy: ADMIN_UID,
      refreshedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Seed a stale (> 24h) playlist and verify regular student CAN refresh it
  const staleAgeMs = 25 * 60 * 60 * 1000;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("youtubePlaylists").doc("FREELANCING").set(
      validYouTubePlaylistPayload(ADMIN_UID, "FREELANCING", staleAgeMs)
    );
  });
  await assertSucceeds(
    bobDb.collection("youtubePlaylists").doc("FREELANCING").update({
      averageAiScore: 89,
      refreshedBy: STUDENT_B_UID,
      refreshedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field injection MUST FAIL
  await assertFails(
    adminDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").update({
      officialYouTubeRating: 5,
      refreshedBy: ADMIN_UID,
      refreshedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student cannot delete playlist; Admin can
  await assertFails(aliceDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").delete());
  await assertSucceeds(adminDb.collection("youtubePlaylists").doc("DIGITAL_MARKETING").delete());
});

test("Per-user YouTube learning progress enforces strict owner isolation and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();

  // Owner creates and updates progress for valid skill category
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").doc("DIGITAL_MARKETING")
      .set(validYouTubeProgressPayload(STUDENT_A_UID, "DIGITAL_MARKETING"))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").doc("DIGITAL_MARKETING")
      .update({
        completedVideoIds: ["dQw4w9WgXcQ", "abc12345678"],
        lastWatchedVideoId: "abc12345678",
        progressPercent: 33,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertSucceeds(aliceDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").get());

  // Invalid progress > 100 MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").doc("DIGITAL_MARKETING")
      .update({
        progressPercent: 150,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Cross-user read/list/write MUST FAIL
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").doc("DIGITAL_MARKETING").get());
  await assertFails(bobDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").get());
  await assertFails(
    bobDb.collection("users").doc(STUDENT_A_UID).collection("youtubeProgress").doc("DIGITAL_MARKETING")
      .update({ progressPercent: 0, updatedAt: new Date(Date.now() - 500) })
  );
});
