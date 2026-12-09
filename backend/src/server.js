const http = require("node:http");
const { URL } = require("node:url");
const { TwilioProvider } = require("./providers/twilioProvider");
const { TelnyxProvider } = require("./providers/telnyxProvider");
const { TelecomStore } = require("./store/telecomStore");
const { COUNTRY_CATALOG, normalizePhoneInput, detectCountryFromPhone } = require("./services/countryCatalog");
const { extractOtpCode } = require("./services/otpDetector");
const {
  MESSAGE_NOT_ACTIVATED,
  MESSAGE_NONE_AVAILABLE,
  MESSAGE_IDENTITY_UNAVAILABLE,
} = require("./providers/telecomProvider");

function readBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on("data", (chunk) => chunks.push(chunk));
    req.on("end", () => resolve(Buffer.concat(chunks).toString("utf8")));
    req.on("error", reject);
  });
}

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, {
    "Content-Type": "application/json; charset=utf-8",
    "Content-Length": Buffer.byteLength(body),
  });
  res.end(body);
}

/**
 * Verifies Firebase Auth Bearer ID tokens via Google Identity Toolkit when configured,
 * or accepts an injected verifier for automated backend unit/integration testing.
 */
function createDefaultTokenVerifier(options = {}) {
  const apiKey = options.firebaseWebApiKey || process.env.FIREBASE_WEB_API_KEY || "";
  const fetchImpl = options.fetchImpl || global.fetch;

  return async (authHeader) => {
    if (!authHeader || !authHeader.startsWith("Bearer ")) {
      return null;
    }
    const idToken = authHeader.slice(7).trim();
    if (!idToken) return null;

    if (!apiKey) {
      // If FIREBASE_WEB_API_KEY isn't set on server, reject unverified tokens rather than faking auth.
      return null;
    }

    const res = await fetchImpl(
      `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ idToken }),
      }
    );
    if (!res.ok) return null;
    const data = await res.json();
    const user = data.users?.[0];
    if (!user?.localId) return null;
    return {
      userId: user.localId,
      email: user.email || "",
      displayName: user.displayName || "",
    };
  };
}

function createSolexServer(options = {}) {
  const store = options.store || new TelecomStore(process.env.SOLEX_DATA_FILE || null);
  const providers = {
    TWILIO: options.twilioProvider || new TwilioProvider(),
    TELNYX: options.telnyxProvider || new TelnyxProvider(),
  };
  const publicBaseUrl = options.publicWebhookBaseUrl || process.env.PUBLIC_WEBHOOK_BASE_URL || "";
  const tokenVerifier = options.tokenVerifier || createDefaultTokenVerifier(options);

  function resolveProvider(preferredId) {
    const requested = String(preferredId || process.env.SOLEX_ACTIVE_PROVIDER || "TWILIO").toUpperCase();
    const exact = providers[requested];
    if (exact && exact.isConfigured()) return exact;
    const firstConnected = Object.values(providers).find((p) => p.isConfigured());
    return firstConnected || exact || providers.TWILIO;
  }

  function isAnyProviderConnected() {
    return Object.values(providers).some((p) => p.isConfigured());
  }

  async function requireAuth(req, res) {
    const user = await tokenVerifier(req.headers.authorization || "");
    if (!user) {
      sendJson(res, 401, { error: "Unauthorized. Valid Firebase Bearer ID token required." });
      return null;
    }
    return user;
  }

  const server = http.createServer(async (req, res) => {
    try {
      const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);
      const pathname = url.pathname;
      const method = req.method || "GET";

      if (method === "GET" && pathname === "/api/v1/health") {
        const connected = isAnyProviderConnected();
        return sendJson(res, 200, {
          status: "ok",
          service: "solex-telecom-api",
          version: "2.0.0",
          providerConnected: connected,
        });
      }

      if (method === "GET" && pathname === "/api/v1/telecom/status") {
        const connected = isAnyProviderConnected();
        const active = resolveProvider();
        return sendJson(res, 200, {
          providerConnected: connected,
          activeProviderId: connected ? active.providerId : "",
          activeProviderName: connected ? active.displayName : "",
          message: connected ? `${active.displayName} active and verified.` : MESSAGE_NOT_ACTIVATED,
          providers: Object.values(providers).map((p) => p.getStatus()),
        });
      }

      if (method === "GET" && pathname === "/api/v1/telecom/countries") {
        return sendJson(res, 200, {
          countries: COUNTRY_CATALOG,
          providerConnected: isAnyProviderConnected(),
        });
      }

      // Twilio Authenticated Inbound SMS Webhook
      if (method === "POST" && pathname === "/api/v1/webhooks/twilio/sms") {
        const rawBody = await readBody(req);
        const params = Object.fromEntries(new URLSearchParams(rawBody).entries());
        const fullUrl = publicBaseUrl
          ? `${publicBaseUrl.replace(/\/$/, "")}${pathname}`
          : `http://${req.headers.host || "localhost"}${pathname}`;

        const valid = providers.TWILIO.verifyWebhookSignature({
          fullUrl,
          params,
          headerSignature: req.headers["x-twilio-signature"],
        });
        if (!valid) {
          return sendJson(res, 403, { error: "Invalid X-Twilio-Signature webhook signature." });
        }

        const toNumber = params.To || "";
        const fromNumber = params.From || "";
        const body = params.Body || "";
        const sid = params.MessageSid || "";

        const assigned = store.findActiveByE164(toNumber);
        if (!assigned) {
          return sendJson(res, 404, { error: `No active SOLEX number assigned for ${toNumber}` });
        }

        const otpCode = extractOtpCode(body);
        const saved = store.addSmsMessage({
          numberId: assigned.numberId,
          userId: assigned.userId,
          virtualNumber: assigned.e164Number,
          remoteNumber: fromNumber,
          senderName: params.FromCity ? `${fromNumber} (${params.FromCity})` : fromNumber,
          direction: "INBOUND",
          body,
          otpCode,
          deliveryStatus: "RECEIVED",
          providerMessageSid: sid,
          unread: true,
        });

        return sendJson(res, 200, { accepted: true, messageId: saved.messageId, otpDetected: Boolean(otpCode) });
      }

      // Twilio Authenticated Inbound Voice / Call Status Webhook
      if (
        method === "POST" &&
        (pathname === "/api/v1/webhooks/twilio/voice" || pathname === "/api/v1/webhooks/twilio/status")
      ) {
        const rawBody = await readBody(req);
        const params = Object.fromEntries(new URLSearchParams(rawBody).entries());
        const fullUrl = publicBaseUrl
          ? `${publicBaseUrl.replace(/\/$/, "")}${pathname}`
          : `http://${req.headers.host || "localhost"}${pathname}`;

        const valid = providers.TWILIO.verifyWebhookSignature({
          fullUrl,
          params,
          headerSignature: req.headers["x-twilio-signature"],
        });
        if (!valid) {
          return sendJson(res, 403, { error: "Invalid X-Twilio-Signature webhook signature." });
        }

        if (params.MessageSid && params.MessageStatus) {
          store.updateSmsDeliveryStatus(params.MessageSid, params.MessageStatus);
          return sendJson(res, 200, { accepted: true });
        }

        const callSid = params.CallSid || "";
        const callStatus = String(params.CallStatus || "RINGING").toUpperCase();
        const existing = callSid ? store.updateCallStatus(callSid, callStatus, params.CallDuration) : null;

        if (!existing && params.To) {
          const assigned = store.findActiveByE164(params.To);
          if (assigned) {
            store.addCallRecord({
              numberId: assigned.numberId,
              userId: assigned.userId,
              virtualNumber: assigned.e164Number,
              remoteNumber: params.From || "Unknown",
              direction: "INCOMING",
              status: callStatus,
              durationSeconds: Number(params.CallDuration || 0),
              providerId: "TWILIO",
              providerCallSid: callSid,
            });
          }
        }
        return sendJson(res, 200, { accepted: true });
      }

      // Telnyx Authenticated Webhook
      if (method === "POST" && pathname === "/api/v1/webhooks/telnyx") {
        const rawBody = await readBody(req);
        const valid = providers.TELNYX.verifyWebhookSignature({
          rawBody,
          headerSignature: req.headers["telnyx-signature-hmac"],
          timestampHeader: req.headers["telnyx-timestamp"],
        });
        if (!valid) {
          return sendJson(res, 403, { error: "Invalid Telnyx webhook signature." });
        }

        const event = JSON.parse(rawBody || "{}");
        const eventType = event.data?.event_type || "";
        const payload = event.data?.payload || {};

        if (eventType === "message.received") {
          const toNumber = payload.to?.[0]?.phone_number || "";
          const fromNumber = payload.from?.phone_number || "";
          const text = payload.text || "";
          const assigned = store.findActiveByE164(toNumber);
          if (assigned) {
            const otpCode = extractOtpCode(text);
            store.addSmsMessage({
              numberId: assigned.numberId,
              userId: assigned.userId,
              virtualNumber: assigned.e164Number,
              remoteNumber: fromNumber,
              direction: "INBOUND",
              body: text,
              otpCode,
              deliveryStatus: "RECEIVED",
              providerMessageSid: payload.id || "",
              unread: true,
            });
          }
        } else if (eventType === "message.finalized") {
          const deliveryState = payload.to?.[0]?.status || "DELIVERED";
          if (payload.id) store.updateSmsDeliveryStatus(payload.id, deliveryState);
        }

        return sendJson(res, 200, { accepted: true });
      }

      // --- Authenticated User Endpoints ---
      const authUser = await requireAuth(req, res);
      if (!authUser) return;

      // Dynamic Live Number Search
      if (method === "GET" && pathname === "/api/v1/telecom/available-numbers") {
        const provider = resolveProvider(url.searchParams.get("providerId"));
        if (!provider.isConfigured()) {
          return sendJson(res, 200, {
            providerConnected: false,
            message: MESSAGE_NOT_ACTIVATED,
            numbers: [],
          });
        }
        const countryIso = url.searchParams.get("countryIso") || "GB";
        const numberType = url.searchParams.get("numberType") || "ALL";
        const areaCode = url.searchParams.get("areaCode") || "";
        const numbers = await provider.searchAvailableNumbers({ countryIso, numberType, areaCode });
        return sendJson(res, 200, {
          providerConnected: true,
          providerId: provider.providerId,
          message: numbers.length === 0 ? MESSAGE_NONE_AVAILABLE : `${numbers.length} working number(s) available.`,
          numbers,
        });
      }

      // List User's Real Provisioned Numbers
      if (method === "GET" && pathname === "/api/v1/telecom/numbers/mine") {
        const numbers = store.listNumbersForUser(authUser.userId);
        return sendJson(res, 200, { numbers });
      }

      // Purchase / Provision a Genuine Virtual Number
      if (method === "POST" && pathname === "/api/v1/telecom/numbers/purchase") {
        const body = JSON.parse((await readBody(req)) || "{}");
        const provider = resolveProvider(body.providerId);
        if (!provider.isConfigured()) {
          return sendJson(res, 503, { error: MESSAGE_NOT_ACTIVATED });
        }

        const webhookPrefix = publicBaseUrl ? publicBaseUrl.replace(/\/$/, "") : "";
        const confirmed = await provider.purchaseNumber({
          e164Number: body.e164Number,
          countryIso: body.countryIso || "GB",
          smsWebhookUrl: webhookPrefix ? `${webhookPrefix}/api/v1/webhooks/${provider.providerId.toLowerCase()}/sms` : "",
          voiceWebhookUrl: webhookPrefix ? `${webhookPrefix}/api/v1/webhooks/${provider.providerId.toLowerCase()}/voice` : "",
          statusCallbackUrl: webhookPrefix ? `${webhookPrefix}/api/v1/webhooks/${provider.providerId.toLowerCase()}/status` : "",
        });

        const stored = store.saveProvisionedNumber({
          ...confirmed,
          userId: authUser.userId,
          userEmail: authUser.email,
          userDisplayName: authUser.displayName,
          shareIdentityWithConsent: Boolean(body.shareIdentityWithConsent),
          numberType: body.numberType || "MOBILE",
          monthlyPriceCents: body.monthlyPriceCents,
        });

        return sendJson(res, 201, { number: stored });
      }

      // Opt in / opt out SOLEX Number Directory identity consent
      if (method === "POST" && pathname === "/api/v1/telecom/identity/consent") {
        const body = JSON.parse((await readBody(req)) || "{}");
        const updated = store.updateUserIdentityConsent(
          authUser.userId,
          Boolean(body.shareIdentityWithConsent),
          body.displayName || authUser.displayName
        );
        return sendJson(res, 200, updated);
      }

      // Lawful Privacy-First Number Identity Lookup
      if (method === "GET" && pathname === "/api/v1/telecom/lookup") {
        const rawPhone = url.searchParams.get("phoneNumber") || "";
        const normalized = normalizePhoneInput(rawPhone);
        if (!/^\+\d{6,15}$/.test(normalized)) {
          return sendJson(res, 400, {
            error: "Enter a valid international phone number with country code (e.g. +447418350991).",
          });
        }

        const detectedCountry = detectCountryFromPhone(normalized);
        const solexRecord = store.findActiveByE164(normalized);
        const isAdminRequester =
          String(authUser.email || "").toLowerCase() === "tahaahmad61357@gmail.com";
        const isOwnerRequester = Boolean(solexRecord && solexRecord.userId === authUser.userId);
        const isConsented = Boolean(solexRecord && solexRecord.shareIdentityWithConsent);
        const canViewSolexIdentity = Boolean(
          solexRecord && (isConsented || isOwnerRequester || isAdminRequester)
        );

        let carrierLookup = null;
        for (const candidate of Object.values(providers)) {
          if (candidate.isConfigured() && typeof candidate.lookupPhoneIdentity === "function") {
            try {
              const resLookup = await candidate.lookupPhoneIdentity(normalized);
              if (resLookup) {
                carrierLookup = resLookup;
                break;
              }
            } catch {
              // Fail softly if carrier lookup add-on isn't enabled; never fabricate data
            }
          }
        }

        const verifiedBusinessName = carrierLookup?.verifiedBusinessName || "";
        const publicCallerIdentity = carrierLookup?.publicCallerIdentity || "";
        const solexDisplayName = canViewSolexIdentity ? solexRecord.userDisplayName || "" : "";
        const consentedProfileName =
          canViewSolexIdentity && isConsented ? solexRecord.userDisplayName || "" : "";

        const resolvedIso = solexRecord?.countryIso || carrierLookup?.countryCode || detectedCountry?.isoCode || "";
        const resolvedName = solexRecord?.countryName || detectedCountry?.name || (resolvedIso || "International");
        const resolvedDialCode = solexRecord?.dialCode || detectedCountry?.dialCode || "";
        const resolvedFlag = solexRecord?.countryFlag || detectedCountry?.flagEmoji || "🌐";

        const sources = [];
        if (canViewSolexIdentity && solexDisplayName) {
          sources.push(
            isConsented
              ? "SOLEX Consented Account Directory"
              : "SOLEX Account Holder Authorization"
          );
        }
        if (carrierLookup?.source) {
          sources.push(carrierLookup.source);
        }

        let verificationStatus = "UNAVAILABLE";
        let verificationLabel = "Unavailable";
        let isIdentityVerified = false;

        if (verifiedBusinessName) {
          verificationStatus = "VERIFIED_ORGANIZATION";
          verificationLabel = "Verified Business / Organization";
          isIdentityVerified = true;
        } else if (canViewSolexIdentity && isConsented && consentedProfileName) {
          verificationStatus = "CONSENTED_SOLEX_PROFILE";
          verificationLabel = "Verified SOLEX Consent Profile";
          isIdentityVerified = true;
        } else if (canViewSolexIdentity && solexDisplayName) {
          verificationStatus = "AUTHORIZED_SOLEX_HOLDER";
          verificationLabel = "Authorized SOLEX Account Access";
          isIdentityVerified = true;
        } else if (publicCallerIdentity) {
          verificationStatus = "UNVERIFIED_CALLER_NAME";
          verificationLabel = "Unverified Caller-Name (CNAM)";
          isIdentityVerified = false;
        }

        const hasIdentity = Boolean(
          verifiedBusinessName || publicCallerIdentity || consentedProfileName || solexDisplayName
        );

        return sendJson(res, 200, {
          phoneNumber: normalized,
          countryIso: resolvedIso,
          countryName: resolvedName,
          dialCode: resolvedDialCode,
          countryFlag: resolvedFlag,
          isSolexNumber: canViewSolexIdentity,
          verifiedBusinessName,
          publicCallerIdentity,
          consentedProfileName,
          solexDisplayName,
          carrierName: carrierLookup?.carrierName || "",
          lineType: carrierLookup?.lineType || "",
          verificationStatus,
          verificationLabel,
          isIdentityVerified,
          identitySource: sources.length > 0 ? sources.join(" · ") : "None available",
          displayMessage: hasIdentity ? "" : MESSAGE_IDENTITY_UNAVAILABLE,
          privacyNotice:
            "SOLEX queries only authorized consented profiles and lawful public carrier CNAM directories. Private SIM registration and government ID records are never accessed.",
        });
      }

      // Individual Number Profile & OTP Portal
      const portalMatch = pathname.match(/^\/api\/v1\/telecom\/numbers\/([^/]+)\/portal$/);
      if (method === "GET" && portalMatch) {
        const numberId = decodeURIComponent(portalMatch[1]);
        const portal = store.getNumberPortal(numberId, authUser.userId);
        if (!portal) {
          return sendJson(res, 404, { error: "Number profile not found." });
        }
        return sendJson(res, 200, portal);
      }

      const readMatch = pathname.match(/^\/api\/v1\/telecom\/numbers\/([^/]+)\/read$/);
      if (method === "POST" && readMatch) {
        const numberId = decodeURIComponent(readMatch[1]);
        const count = store.markNumberMessagesRead(numberId, authUser.userId);
        return sendJson(res, 200, { markedRead: count });
      }

      const renewMatch = pathname.match(/^\/api\/v1\/telecom\/numbers\/([^/]+)\/renew$/);
      if (method === "POST" && renewMatch) {
        const numberId = decodeURIComponent(renewMatch[1]);
        const owned = store.getOwnedNumber(numberId, authUser.userId);
        if (!owned) return sendJson(res, 404, { error: "Number profile not found." });
        const provider = providers[owned.providerId] || resolveProvider(owned.providerId);
        const renewed = await provider.renewNumber({ providerNumberSid: owned.providerNumberSid });
        const updated = store.updateNumberRenewal(numberId, authUser.userId, renewed);
        return sendJson(res, 200, { number: updated });
      }

      const releaseMatch = pathname.match(/^\/api\/v1\/telecom\/numbers\/([^/]+)\/release$/);
      if (method === "POST" && releaseMatch) {
        const numberId = decodeURIComponent(releaseMatch[1]);
        const owned = store.getOwnedNumber(numberId, authUser.userId);
        if (!owned) return sendJson(res, 404, { error: "Number profile not found." });
        const provider = providers[owned.providerId] || resolveProvider(owned.providerId);
        await provider.releaseNumber({ providerNumberSid: owned.providerNumberSid });
        const updated = store.markNumberReleased(numberId, authUser.userId);
        return sendJson(res, 200, { number: updated });
      }

      // Send Real Outbound SMS
      if (method === "POST" && pathname === "/api/v1/telecom/sms/send") {
        const body = JSON.parse((await readBody(req)) || "{}");
        const owned = store.getOwnedNumber(body.numberId, authUser.userId);
        if (!owned || owned.status !== "ACTIVE") {
          return sendJson(res, 400, { error: "Active provider-issued number is required to send SMS." });
        }
        if (!owned.smsEnabled) {
          return sendJson(res, 400, { error: "SMS is disabled or unsupported on this number." });
        }
        const provider = providers[owned.providerId] || resolveProvider(owned.providerId);
        if (!provider.isConfigured()) {
          return sendJson(res, 503, { error: MESSAGE_NOT_ACTIVATED });
        }

        const dispatched = await provider.sendSms({
          fromNumber: owned.e164Number,
          toNumber: body.toNumber,
          body: body.body,
        });

        const storedMsg = store.addSmsMessage({
          numberId: owned.numberId,
          userId: authUser.userId,
          virtualNumber: owned.e164Number,
          remoteNumber: body.toNumber,
          direction: "OUTBOUND",
          body: body.body,
          deliveryStatus: dispatched.status,
          providerMessageSid: dispatched.providerMessageSid,
          unread: false,
        });

        return sendJson(res, 201, { message: storedMsg });
      }

      // Initiate Real Outbound Call
      if (method === "POST" && pathname === "/api/v1/telecom/calls/initiate") {
        const body = JSON.parse((await readBody(req)) || "{}");
        const owned = store.getOwnedNumber(body.numberId, authUser.userId);
        if (!owned || owned.status !== "ACTIVE") {
          return sendJson(res, 400, { error: "Active provider-issued number is required to place calls." });
        }
        if (!owned.voiceEnabled) {
          return sendJson(res, 400, { error: "Voice calling is unsupported or disabled on this number." });
        }
        const provider = providers[owned.providerId] || resolveProvider(owned.providerId);
        if (!provider.isConfigured()) {
          return sendJson(res, 503, { error: MESSAGE_NOT_ACTIVATED });
        }

        const callRes = await provider.initiateCall({
          fromNumber: owned.e164Number,
          toNumber: body.toNumber,
        });

        const record = store.addCallRecord({
          numberId: owned.numberId,
          userId: authUser.userId,
          virtualNumber: owned.e164Number,
          remoteNumber: body.toNumber,
          contactName: body.contactName || body.toNumber,
          direction: "OUTGOING",
          status: callRes.status,
          providerId: owned.providerId,
          providerCallSid: callRes.providerCallSid,
        });

        return sendJson(res, 201, { call: record });
      }

      return sendJson(res, 404, { error: `Route not found: ${method} ${pathname}` });
    } catch (err) {
      const code = err.statusCode || 500;
      return sendJson(res, code, { error: err.message || "Internal telecom backend error." });
    }
  });

  return { server, store, providers };
}

module.exports = { createSolexServer };
