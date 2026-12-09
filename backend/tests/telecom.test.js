const { test } = require("node:test");
const assert = require("node:assert/strict");
const { createSolexServer } = require("../src/server");
const { TwilioProvider } = require("../src/providers/twilioProvider");
const { TelnyxProvider } = require("../src/providers/telnyxProvider");
const { TelecomStore } = require("../src/store/telecomStore");

function createAuthVerifier() {
  return async (header) => {
    if (header === "Bearer user_alice_token") {
      return { userId: "alice_uid", email: "alice@example.com", displayName: "Alice" };
    }
    if (header === "Bearer user_bob_token") {
      return { userId: "bob_uid", email: "bob@example.com", displayName: "Bob" };
    }
    return null;
  };
}

async function startTestServer(options = {}) {
  const { server, store, providers } = createSolexServer({
    store: new TelecomStore(null),
    tokenVerifier: createAuthVerifier(),
    ...options,
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  const baseUrl = `http://127.0.0.1:${address.port}`;
  return { server, store, providers, baseUrl };
}

test("Unconfigured backend strictly reports disconnected status and zero fake numbers", async () => {
  const unconfiguredTwilio = new TwilioProvider({ accountSid: "", authToken: "" });
  const unconfiguredTelnyx = new TelnyxProvider({ apiKey: "" });
  const { server, baseUrl } = await startTestServer({
    twilioProvider: unconfiguredTwilio,
    telnyxProvider: unconfiguredTelnyx,
  });

  try {
    const statusRes = await fetch(`${baseUrl}/api/v1/telecom/status`);
    assert.equal(statusRes.status, 200);
    const statusJson = await statusRes.json();
    assert.equal(statusJson.providerConnected, false);
    assert.equal(statusJson.message, "Real number service is not activated yet.");

    const availRes = await fetch(`${baseUrl}/api/v1/telecom/available-numbers?countryIso=GB`, {
      headers: { Authorization: "Bearer user_alice_token" },
    });
    assert.equal(availRes.status, 200);
    const availJson = await availRes.json();
    assert.equal(availJson.providerConnected, false);
    assert.equal(availJson.message, "Real number service is not activated yet.");
    assert.deepEqual(availJson.numbers, []);

    const buyRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/purchase`, {
      method: "POST",
      headers: {
        Authorization: "Bearer user_alice_token",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ e164Number: "+447400112233", countryIso: "GB" }),
    });
    assert.equal(buyRes.status, 503);
    const buyJson = await buyRes.json();
    assert.equal(buyJson.error, "Real number service is not activated yet.");
  } finally {
    server.close();
  }
});

test("Twilio integration handles live UK search, empty availability, purchase, signed webhooks, OTP portal, and release", async () => {
  const mockFetch = async (url, init = {}) => {
    if (url.includes("/AvailablePhoneNumbers/GB/Mobile.json")) {
      return new Response(
        JSON.stringify({
          available_phone_numbers: [
            {
              phone_number: "+447418350991",
              locality: "London",
              region: "Greater London",
              capabilities: { voice: true, SMS: true },
            },
          ],
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (url.includes("/AvailablePhoneNumbers/GB/Local.json") || url.includes("/AvailablePhoneNumbers/GB/TollFree.json")) {
      return new Response(JSON.stringify({ available_phone_numbers: [] }), { status: 200 });
    }
    if (url.includes("/AvailablePhoneNumbers/PK/")) {
      return new Response(JSON.stringify({ available_phone_numbers: [] }), { status: 200 });
    }
    if (url.endsWith("/IncomingPhoneNumbers.json") && init.method === "POST") {
      return new Response(
        JSON.stringify({
          sid: "PN_REAL_TWILIO_SID_001",
          phone_number: "+447418350991",
          status: "in-use",
          capabilities: { sms: true, voice: true },
        }),
        { status: 201, headers: { "Content-Type": "application/json" } }
      );
    }
    if (url.includes("/IncomingPhoneNumbers/PN_REAL_TWILIO_SID_001.json") && init.method === "GET") {
      return new Response(
        JSON.stringify({ sid: "PN_REAL_TWILIO_SID_001", status: "in-use" }),
        { status: 200 }
      );
    }
    if (url.includes("/IncomingPhoneNumbers/PN_REAL_TWILIO_SID_001.json") && init.method === "DELETE") {
      return new Response(null, { status: 204 });
    }
    if (url.endsWith("/Messages.json") && init.method === "POST") {
      return new Response(
        JSON.stringify({ sid: "SM_REAL_OUTBOUND_01", status: "queued" }),
        { status: 201 }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  const twilioProvider = new TwilioProvider({
    accountSid: "AC_TEST_REAL_ACCOUNT",
    authToken: "secret_twilio_auth_token",
    fetchImpl: mockFetch,
  });

  const { server, baseUrl } = await startTestServer({
    twilioProvider,
    telnyxProvider: new TelnyxProvider({ apiKey: "" }),
    publicWebhookBaseUrl: "https://api.solex.example",
  });

  try {
    // 1. Live UK search
    const ukRes = await fetch(`${baseUrl}/api/v1/telecom/available-numbers?countryIso=GB`, {
      headers: { Authorization: "Bearer user_alice_token" },
    });
    const ukJson = await ukRes.json();
    assert.equal(ukJson.providerConnected, true);
    assert.equal(ukJson.numbers.length, 1);
    assert.equal(ukJson.numbers[0].e164Number, "+447418350991");
    assert.equal(ukJson.numbers[0].countryFlag, "🇬🇧");
    assert.equal(ukJson.numbers[0].dialCode, "+44");

    // 2. Empty country returns exact empty message
    const pkRes = await fetch(`${baseUrl}/api/v1/telecom/available-numbers?countryIso=PK`, {
      headers: { Authorization: "Bearer user_alice_token" },
    });
    const pkJson = await pkRes.json();
    assert.equal(pkJson.numbers.length, 0);
    assert.equal(pkJson.message, "No working numbers currently available.");

    // 3. Purchase number and verify genuine provider SID
    const buyRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/purchase`, {
      method: "POST",
      headers: {
        Authorization: "Bearer user_alice_token",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        e164Number: "+447418350991",
        countryIso: "GB",
        numberType: "MOBILE",
        monthlyPriceCents: 499,
      }),
    });
    assert.equal(buyRes.status, 201);
    const { number } = await buyRes.json();
    assert.equal(number.providerNumberSid, "PN_REAL_TWILIO_SID_001");
    assert.equal(number.status, "ACTIVE");
    assert.equal(number.countryFlag, "🇬🇧");

    // 4. Bob cannot access Alice's individual number portal
    const forbiddenPortal = await fetch(`${baseUrl}/api/v1/telecom/numbers/${number.numberId}/portal`, {
      headers: { Authorization: "Bearer user_bob_token" },
    });
    assert.equal(forbiddenPortal.status, 403);

    // 5. Reject unauthenticated/forged webhook
    const smsParams = {
      MessageSid: "SM_INBOUND_OTP_1",
      From: "+447911123456",
      To: "+447418350991",
      Body: "Your SOLEX Bank verification OTP code is 482917. Valid for 5 minutes.",
    };
    const forgedHook = await fetch(`${baseUrl}/api/v1/webhooks/twilio/sms`, {
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded",
        "X-Twilio-Signature": "forged-signature",
      },
      body: new URLSearchParams(smsParams).toString(),
    });
    assert.equal(forgedHook.status, 403);

    // 6. Valid signed webhook stores message in the exact number portal & detects OTP
    const validSig = twilioProvider.computeSignature(
      "https://api.solex.example/api/v1/webhooks/twilio/sms",
      smsParams
    );
    const validHook = await fetch(`${baseUrl}/api/v1/webhooks/twilio/sms`, {
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded",
        "X-Twilio-Signature": validSig,
      },
      body: new URLSearchParams(smsParams).toString(),
    });
    assert.equal(validHook.status, 200);
    const hookJson = await validHook.json();
    assert.equal(hookJson.otpDetected, true);

    // 7. Individual Number Portal returns number metadata, OTP message, and unread count
    const portalRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/${number.numberId}/portal`, {
      headers: { Authorization: "Bearer user_alice_token" },
    });
    assert.equal(portalRes.status, 200);
    const portal = await portalRes.json();
    assert.equal(portal.unreadCount, 1);
    assert.equal(portal.otpMessages.length, 1);
    assert.equal(portal.otpMessages[0].otpCode, "482917");
    assert.equal(portal.messages[0].remoteNumber, "+447911123456");

    // 8. Mark portal read clears unread count
    const readRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/${number.numberId}/read`, {
      method: "POST",
      headers: { Authorization: "Bearer user_alice_token" },
    });
    assert.equal(readRes.status, 200);
    const portalAfterRead = await (
      await fetch(`${baseUrl}/api/v1/telecom/numbers/${number.numberId}/portal`, {
        headers: { Authorization: "Bearer user_alice_token" },
      })
    ).json();
    assert.equal(portalAfterRead.unreadCount, 0);

    // 9. Renew and release lifecycle
    const renewRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/${number.numberId}/renew`, {
      method: "POST",
      headers: { Authorization: "Bearer user_alice_token" },
    });
    assert.equal(renewRes.status, 200);

    const releaseRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/${number.numberId}/release`, {
      method: "POST",
      headers: { Authorization: "Bearer user_alice_token" },
    });
    assert.equal(releaseRes.status, 200);
    const releaseJson = await releaseRes.json();
    assert.equal(releaseJson.number.status, "RELEASED");
  } finally {
    server.close();
  }
});

test("Number Identity Lookup enforces consent privacy, distinguishes verified vs unverified CNAM, and returns exact unavailable fallback", async () => {
  const { detectCountryFromPhone } = require("../src/services/countryCatalog");
  assert.equal(detectCountryFromPhone("+44 7418 350991")?.isoCode, "GB");
  assert.equal(detectCountryFromPhone("+923001234567")?.isoCode, "PK");
  assert.equal(detectCountryFromPhone("+14155550199")?.isoCode, "US");
  assert.equal(detectCountryFromPhone("+14165550199")?.isoCode, "CA");

  const lookupMockFetch = async (url, init = {}) => {
    if (url.endsWith("/IncomingPhoneNumbers.json") && init.method === "POST") {
      return new Response(
        JSON.stringify({
          sid: "PN_LOOKUP_OWNED_01",
          phone_number: "+447418350992",
          status: "in-use",
          capabilities: { sms: true, voice: true },
        }),
        { status: 201 }
      );
    }
    if (url.includes("/v2/PhoneNumbers/%2B14155550100")) {
      return new Response(
        JSON.stringify({
          country_code: "US",
          caller_name: { caller_name: "JOHN DOE", caller_type: "CONSUMER" },
          line_type_intelligence: { carrier_name: "Sample Carrier", type: "mobile" },
        }),
        { status: 200 }
      );
    }
    if (url.includes("/v2/PhoneNumbers/%2B442079460999")) {
      return new Response(
        JSON.stringify({
          country_code: "GB",
          caller_name: { caller_name: "Solex Partner Ltd", caller_type: "BUSINESS" },
          line_type_intelligence: { carrier_name: "BT Openreach", type: "landline" },
        }),
        { status: 200 }
      );
    }
    return new Response("Not Found", { status: 404 });
  };

  const twilioProvider = new TwilioProvider({
    accountSid: "AC_LOOKUP_TEST",
    authToken: "secret_token",
    fetchImpl: lookupMockFetch,
  });

  const { server, baseUrl } = await startTestServer({
    twilioProvider,
    telnyxProvider: new TelnyxProvider({ apiKey: "" }),
  });

  try {
    // Alice provisions a real SOLEX number with default shareIdentityWithConsent=false
    const buyRes = await fetch(`${baseUrl}/api/v1/telecom/numbers/purchase`, {
      method: "POST",
      headers: {
        Authorization: "Bearer user_alice_token",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ e164Number: "+447418350992", countryIso: "GB" }),
    });
    assert.equal(buyRes.status, 201);

    // 1. Bob looks up Alice's non-consented SOLEX number -> MUST NOT reveal Alice's identity
    const bobPrivateLookup = await fetch(
      `${baseUrl}/api/v1/telecom/lookup?phoneNumber=${encodeURIComponent("+447418350992")}`,
      { headers: { Authorization: "Bearer user_bob_token" } }
    );
    assert.equal(bobPrivateLookup.status, 200);
    const bobPrivateJson = await bobPrivateLookup.json();
    assert.equal(bobPrivateJson.countryIso, "GB");
    assert.equal(bobPrivateJson.countryFlag, "🇬🇧");
    assert.equal(bobPrivateJson.solexDisplayName, "");
    assert.equal(bobPrivateJson.verificationStatus, "UNAVAILABLE");
    assert.equal(bobPrivateJson.displayMessage, "Owner identity unavailable.");

    // 2. Alice looks up her own number -> authorized to see her own SOLEX holder name
    const aliceOwnLookup = await fetch(
      `${baseUrl}/api/v1/telecom/lookup?phoneNumber=${encodeURIComponent("+447418350992")}`,
      { headers: { Authorization: "Bearer user_alice_token" } }
    );
    const aliceOwnJson = await aliceOwnLookup.json();
    assert.equal(aliceOwnJson.solexDisplayName, "Alice");
    assert.equal(aliceOwnJson.verificationStatus, "AUTHORIZED_SOLEX_HOLDER");

    // 3. Alice grants directory consent -> Bob can now see Alice's chosen consented display name
    const consentRes = await fetch(`${baseUrl}/api/v1/telecom/identity/consent`, {
      method: "POST",
      headers: {
        Authorization: "Bearer user_alice_token",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ shareIdentityWithConsent: true, displayName: "Alice — UK Support" }),
    });
    assert.equal(consentRes.status, 200);

    const bobConsentedLookup = await (
      await fetch(`${baseUrl}/api/v1/telecom/lookup?phoneNumber=${encodeURIComponent("+447418350992")}`, {
        headers: { Authorization: "Bearer user_bob_token" },
      })
    ).json();
    assert.equal(bobConsentedLookup.consentedProfileName, "Alice — UK Support");
    assert.equal(bobConsentedLookup.verificationStatus, "CONSENTED_SOLEX_PROFILE");
    assert.equal(bobConsentedLookup.isIdentityVerified, true);

    // 4. Public CNAM Consumer caller name is explicitly flagged UNVERIFIED
    const cnamLookup = await (
      await fetch(`${baseUrl}/api/v1/telecom/lookup?phoneNumber=${encodeURIComponent("+14155550100")}`, {
        headers: { Authorization: "Bearer user_bob_token" },
      })
    ).json();
    assert.equal(cnamLookup.countryIso, "US");
    assert.equal(cnamLookup.publicCallerIdentity, "JOHN DOE");
    assert.equal(cnamLookup.verifiedBusinessName, "");
    assert.equal(cnamLookup.verificationStatus, "UNVERIFIED_CALLER_NAME");
    assert.equal(cnamLookup.isIdentityVerified, false);

    // 5. Business caller listing shows Verified Business / Organization
    const bizLookup = await (
      await fetch(`${baseUrl}/api/v1/telecom/lookup?phoneNumber=${encodeURIComponent("+442079460999")}`, {
        headers: { Authorization: "Bearer user_bob_token" },
      })
    ).json();
    assert.equal(bizLookup.verifiedBusinessName, "Solex Partner Ltd");
    assert.equal(bizLookup.verificationStatus, "VERIFIED_ORGANIZATION");
    assert.equal(bizLookup.isIdentityVerified, true);
  } finally {
    server.close();
  }
});
