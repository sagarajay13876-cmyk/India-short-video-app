const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "ajaysagar37532@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function ts(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("videos").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("promotions").where("creatorId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("monetization_config").doc("global").get());
});

test("Private user PII isolation & role escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "creator",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: ts(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("ShortVideo create, engagement, and public query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const videoId = "vid_001";

  await assertSucceeds(
    aliceDb.collection("videos").doc(videoId).set({
      creatorId: ALICE_UID,
      creatorUsername: "alice_creates",
      creatorDisplayName: "Alice Sharma",
      creatorPhotoUrl: "",
      caption: "Sunset in Jaipur",
      topic: "Travel",
      hashtags: ["jaipur"],
      videoUrl: "https://example.com/jaipur.mp4",
      thumbnailUrl: "",
      durationSec: 28,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      status: "active",
      featured: false,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(bobDb.collection("videos").where("status", "==", "active").get());
  await assertFails(bobDb.collection("videos").get());
});

test("Boost Video promotions & Transactions cannot be self-verified or forged", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Seed video first
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_boost").set({
      creatorId: ALICE_UID,
      creatorUsername: "alice_creates",
      creatorDisplayName: "Alice Sharma",
      creatorPhotoUrl: "",
      caption: "Dance Showcase",
      topic: "Dance",
      hashtags: ["dance"],
      videoUrl: "https://example.com/dance.mp4",
      thumbnailUrl: "",
      durationSec: 20,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      status: "active",
      featured: false,
      createdAt: ts(5000),
      updatedAt: ts(5000),
    })
  );

  // Alice creates demo_recorded transaction + pending_payment promotion
  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      userName: "Alice Sharma",
      purpose: "video_promotion",
      referenceId: "promo_1",
      amountInr: 499,
      currency: "INR",
      gatewayMode: "demo_pending",
      paymentStatus: "demo_recorded",
      gatewayReference: "",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("promotions").doc("promo_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice Sharma",
      videoId: "vid_boost",
      videoCaption: "Dance Showcase",
      packageName: "City Spotlight",
      targetBudgetInr: 499,
      targetImpressions: 7500,
      deliveredImpressions: 0,
      status: "pending_payment",
      paymentStatus: "demo_pending",
      transactionId: "tx_1",
      adminNote: "",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Alice CANNOT forge verified transaction or active promotion
  await assertFails(
    aliceDb.collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      userName: "Alice Sharma",
      purpose: "video_promotion",
      referenceId: "promo_2",
      amountInr: 499,
      currency: "INR",
      gatewayMode: "demo_pending",
      paymentStatus: "verified",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("promotions").doc("promo_1").update({
      status: "active",
      paymentStatus: "verified",
      updatedAt: ts(500),
    })
  );
  // Bob cannot list Alice's promotions or transactions
  await assertFails(bobDb.collection("promotions").where("creatorId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("transactions").where("userId", "==", ALICE_UID).get());

  // Verified Admin can approve promotion & verify transaction
  await assertSucceeds(
    adminDb.collection("transactions").doc("tx_1").update({
      paymentStatus: "verified",
      gatewayReference: "ADMIN_DEMO_OK",
      updatedAt: ts(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("promotions").doc("promo_1").update({
      status: "active",
      paymentStatus: "verified",
      adminNote: "Approved",
      updatedAt: ts(500),
    })
  );
});

test("Premium Membership, Creator Rewards, Brand Inquiries, and Owner AdMob Config security", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Alice requests Creator Plus membership (cannot self-enable adFreeEnabled)
  await assertSucceeds(
    aliceDb.collection("memberships").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userName: "Alice",
      planId: "creator_plus",
      planName: "Creator Plus",
      monthlyPriceInr: 149,
      status: "pending_verification",
      paymentStatus: "demo_pending",
      transactionId: "tx_mem_1",
      adFreeEnabled: false,
      analyticsProEnabled: false,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("memberships").doc(ALICE_UID).update({
      status: "active",
      adFreeEnabled: true,
      updatedAt: ts(500),
    })
  );

  // Admin activates Alice's membership
  await assertSucceeds(
    adminDb.collection("memberships").doc(ALICE_UID).update({
      status: "active",
      paymentStatus: "verified",
      adFreeEnabled: true,
      analyticsProEnabled: true,
      updatedAt: ts(500),
    })
  );

  // Creator Reward claim: Alice submits under_review; cannot self-approve
  await assertSucceeds(
    aliceDb.collection("reward_claims").doc("claim_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      eligibleViews: 2500,
      eligibleLikes: 320,
      estimatedRewardInr: 125,
      eligibilityTier: "Silver",
      status: "pending_review",
      fraudCheckStatus: "under_review",
      adminNote: "",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("reward_claims").doc("claim_1").update({
      status: "approved",
      fraudCheckStatus: "passed",
      updatedAt: ts(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("reward_claims").doc("claim_1").update({
      status: "approved",
      fraudCheckStatus: "passed",
      adminNote: "Verified organic engagement",
      updatedAt: ts(500),
    })
  );

  // Brand inquiry PII protection: Bob cannot read Alice's brand inquiry
  await assertSucceeds(
    aliceDb.collection("brand_inquiries").doc("brand_1").set({
      submitterId: ALICE_UID,
      brandName: "Chai Craft India",
      contactEmail: "marketing@chaicraft.in",
      campaignGoal: "Sponsored Challenges",
      budgetRange: "INR 25,000 - 50,000",
      brief: "Looking for regional lifestyle creators for Diwali campaign.",
      status: "submitted",
      adminNote: "",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("brand_inquiries").doc("brand_1").get());
  await assertSucceeds(adminDb.collection("brand_inquiries").get());

  // Owner Monetization & AdMob Config: non-admin can read global, only admin can write
  await assertFails(
    aliceDb.collection("monetization_config").doc("global").set({
      configId: "global",
      admobConnected: true,
      adsEnabled: true,
      feedAdFrequency: 5,
      paymentGatewayMode: "demo_pending",
      paymentConnected: false,
      minRewardViewsThreshold: 1000,
      estimatedRpmInr: 45,
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    adminDb.collection("monetization_config").doc("global").set({
      configId: "global",
      admobConnected: false,
      admobAppId: "ca-app-pub-PENDING",
      bannerAdUnitId: "ca-app-pub-BANNER-PENDING",
      interstitialAdUnitId: "ca-app-pub-INTERSTITIAL-PENDING",
      rewardedAdUnitId: "ca-app-pub-REWARDED-PENDING",
      adsEnabled: false,
      feedAdFrequency: 5,
      paymentGatewayMode: "demo_pending",
      paymentConnected: false,
      minRewardViewsThreshold: 1000,
      estimatedRpmInr: 45,
      updatedAt: ts(),
    })
  );
  await assertSucceeds(aliceDb.collection("monetization_config").doc("global").get());
});
