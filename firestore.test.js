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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, email = "alice@example.com") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    email,
    displayName: "Alice User",
    role: "customer",
    accountStatus: "ACTIVE",
    kycStatus: "UNVERIFIED",
    walletBalanceCents: 0,
    currency: "USD",
    subscriptionTier: "FREE",
    billingCycle: "MONTHLY",
    subscriptionStatus: "ACTIVE",
    activeNumberId: "",
    activeNumberE164: "",
    preferredCountryIso: "GB",
    preferredProviderId: "TWILIO",
    smsNotificationsEnabled: true,
    callNotificationsEnabled: true,
    languageCode: "en",
    shareIdentityWithConsent: false,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any SOLEX collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("countries").get());
  await assertFails(unauthDb.collection("number_inventory").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
});

test("Customer profile enforces zero initial credit, prevents self-inflation, and isolates cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Reject creating profile with fake demo starter balance
  const fakeFunded = validProfilePayload(ALICE_UID);
  fakeFunded.walletBalanceCents = 2500;
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(fakeFunded));

  // Valid create succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  // Reject self-escalation to admin
  const adminSpoof = validProfilePayload(BOB_UID, "bob@example.com");
  adminSpoof.role = "admin";
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(adminSpoof));

  // Reject customer self-topup wallet inflation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceCents: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));

  // Owner partial update on allowed preferences succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredCountryIso: "PK",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Virtual numbers reject SIMULATED providers and enforce owner-only OTP/SMS inbox isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject SIMULATED provider
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("virtual_numbers").doc("num_1").set({
      userId: ALICE_UID,
      e164Number: "+447418350991",
      countryIso: "GB",
      countryName: "United Kingdom",
      dialCode: "+44",
      countryFlag: "🇬🇧",
      numberType: "MOBILE",
      monthlyPriceCents: 499,
      status: "ACTIVE",
      providerId: "SIMULATED",
      providerNumberSid: "PN_TEST_01",
      forwardingEnabled: false,
      forwardingNumber: "",
      smsEnabled: true,
      voiceEnabled: true,
      voicemailEnabled: false,
      activatedAtIso: "2026-12-09T13:00:00Z",
      expiresAtIso: "2027-01-09T13:00:00Z",
      renewalDateLabel: "2027-01-09",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Accept real TWILIO number with confirmed providerNumberSid
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("virtual_numbers").doc("num_1").set({
      userId: ALICE_UID,
      e164Number: "+447418350991",
      countryIso: "GB",
      countryName: "United Kingdom",
      dialCode: "+44",
      countryFlag: "🇬🇧",
      numberType: "MOBILE",
      monthlyPriceCents: 499,
      status: "ACTIVE",
      providerId: "TWILIO",
      providerNumberSid: "PN_REAL_TWILIO_001",
      forwardingEnabled: false,
      forwardingNumber: "",
      smsEnabled: true,
      voiceEnabled: true,
      voicemailEnabled: false,
      activatedAtIso: "2026-12-09T13:00:00Z",
      expiresAtIso: "2027-01-09T13:00:00Z",
      renewalDateLabel: "2027-01-09",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sms_messages").doc("msg_1").set({
      userId: ALICE_UID,
      numberId: "num_1",
      conversationId: "conv_1",
      virtualNumber: "+447418350991",
      remoteNumber: "+447911123456",
      senderName: "VerifyBank",
      direction: "INBOUND",
      body: "Your OTP code is 814920",
      otpCode: "814920",
      deliveryStatus: "RECEIVED",
      providerMessageSid: "SM_REAL_001",
      unread: true,
      costCents: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's OTP SMS or delete it
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sms_messages").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("sms_messages").doc("msg_1").delete());
});

test("Marketplace inventory allows admin creation of real carrier stock and atomic customer claim without price tampering", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "tahaahmad61357@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject SIMULATED inventory even by admin
  await assertFails(
    adminDb.collection("number_inventory").doc("uk_sim").set({
      e164Number: "+447418350991",
      countryIso: "GB",
      countryName: "United Kingdom",
      dialCode: "+44",
      countryFlag: "🇬🇧",
      cityRegion: "London",
      numberType: "MOBILE",
      setupPriceCents: 299,
      monthlyPriceCents: 499,
      voiceSupported: true,
      smsSupported: true,
      available: true,
      assignedUserId: "",
      providerId: "SIMULATED",
      providerNumberSid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates verified TWILIO stock
  await assertSucceeds(
    adminDb.collection("number_inventory").doc("uk_1").set({
      e164Number: "+447418350991",
      countryIso: "GB",
      countryName: "United Kingdom",
      dialCode: "+44",
      countryFlag: "🇬🇧",
      cityRegion: "London",
      numberType: "MOBILE",
      setupPriceCents: 299,
      monthlyPriceCents: 499,
      voiceSupported: true,
      smsSupported: true,
      available: true,
      assignedUserId: "",
      providerId: "TWILIO",
      providerNumberSid: "PN_TWILIO_STOCK_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot tamper with price while claiming
  await assertFails(
    aliceDb.collection("number_inventory").doc("uk_1").update({
      available: false,
      assignedUserId: ALICE_UID,
      monthlyPriceCents: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer valid claim succeeds
  await assertSucceeds(
    aliceDb.collection("number_inventory").doc("uk_1").update({
      available: false,
      assignedUserId: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Second customer cannot steal claimed number
  await assertFails(
    bobDb.collection("number_inventory").doc("uk_1").update({
      available: false,
      assignedUserId: BOB_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Number directory enforces explicit consent privacy and blocks verifiedBusiness self-spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "tahaahmad61357@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Customer cannot self-verify as a Verified Business
  await assertFails(
    aliceDb.collection("number_directory").doc("num_447418350991").set({
      ownerUid: ALICE_UID,
      e164Number: "+447418350991",
      countryIso: "GB",
      countryName: "United Kingdom",
      dialCode: "+44",
      countryFlag: "🇬🇧",
      displayName: "Alice User",
      organizationName: "Fake Corp",
      verifiedBusiness: true,
      consentGranted: true,
      identitySource: "SOLEX Consented Account Directory",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates private (consentGranted=false) directory entry
  await assertSucceeds(
    aliceDb.collection("number_directory").doc("num_447418350991").set({
      ownerUid: ALICE_UID,
      e164Number: "+447418350991",
      countryIso: "GB",
      countryName: "United Kingdom",
      dialCode: "+44",
      countryFlag: "🇬🇧",
      displayName: "Alice User",
      organizationName: "",
      verifiedBusiness: false,
      consentGranted: false,
      identitySource: "SOLEX Consented Account Directory",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob is denied reading Alice's non-consented entry; owner & admin allowed
  await assertFails(bobDb.collection("number_directory").doc("num_447418350991").get());
  await assertSucceeds(aliceDb.collection("number_directory").doc("num_447418350991").get());
  await assertSucceeds(adminDb.collection("number_directory").doc("num_447418350991").get());

  // Mass listing directory blocked for customers
  await assertFails(bobDb.collection("number_directory").get());

  // Alice grants consent -> Bob can read her consented display profile
  await assertSucceeds(
    aliceDb.collection("number_directory").doc("num_447418350991").update({
      consentGranted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(bobDb.collection("number_directory").doc("num_447418350991").get());
});
