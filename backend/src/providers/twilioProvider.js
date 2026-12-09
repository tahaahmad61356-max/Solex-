const crypto = require("node:crypto");
const { TelecomProvider, MESSAGE_NOT_ACTIVATED } = require("./telecomProvider");
const { getCountryMeta } = require("../services/countryCatalog");

class TwilioProvider extends TelecomProvider {
  constructor(options = {}) {
    super("TWILIO", "Twilio Programmable Voice & SMS");
    this.accountSid = options.accountSid || process.env.TWILIO_ACCOUNT_SID || "";
    this.authToken = options.authToken || process.env.TWILIO_AUTH_TOKEN || "";
    this.apiBase = options.apiBase || "https://api.twilio.com/2010-04-01";
    this.lookupApiBase = options.lookupApiBase || "https://lookups.twilio.com/v2";
    this.fetchImpl = options.fetchImpl || global.fetch;
  }

  isConfigured() {
    return Boolean(this.accountSid && this.authToken);
  }

  _authHeader() {
    const token = Buffer.from(`${this.accountSid}:${this.authToken}`).toString("base64");
    return `Basic ${token}`;
  }

  _assertConfigured() {
    if (!this.isConfigured()) {
      const err = new Error(MESSAGE_NOT_ACTIVATED);
      err.statusCode = 503;
      throw err;
    }
  }

  async searchAvailableNumbers({ countryIso = "GB", numberType = "ALL", areaCode = "" }) {
    this._assertConfigured();
    const iso = String(countryIso || "GB").toUpperCase();
    const meta = getCountryMeta(iso);

    const segments =
      numberType === "MOBILE"
        ? ["Mobile"]
        : numberType === "LOCAL"
          ? ["Local"]
          : numberType === "TOLL_FREE"
            ? ["TollFree"]
            : ["Mobile", "Local", "TollFree"];

    const results = [];
    for (const seg of segments) {
      const qs = new URLSearchParams({ PageSize: "15" });
      if (areaCode) qs.set("AreaCode", String(areaCode));

      const url = `${this.apiBase}/Accounts/${encodeURIComponent(this.accountSid)}/AvailablePhoneNumbers/${encodeURIComponent(iso)}/${seg}.json?${qs.toString()}`;
      const res = await this.fetchImpl(url, {
        method: "GET",
        headers: { Authorization: this._authHeader() },
      });

      if (res.status === 404) {
        // Not all number sub-types exist in every country (e.g. UK Mobile vs Local)
        continue;
      }
      if (!res.ok) {
        const text = await res.text();
        throw new Error(`Twilio inventory query failed (${res.status}): ${text}`);
      }

      const json = await res.json();
      const list = Array.isArray(json.available_phone_numbers) ? json.available_phone_numbers : [];
      for (const item of list) {
        const caps = item.capabilities || {};
        const smsCapable = Boolean(caps.SMS ?? caps.sms ?? true);
        const voiceCapable = Boolean(caps.voice ?? caps.Voice ?? true);
        if (!smsCapable && !voiceCapable) continue;

        const resolvedType = seg === "TollFree" ? "TOLL_FREE" : seg.toUpperCase();
        results.push({
          id: `twilio_${iso}_${String(item.phone_number || "").replace(/[^0-9]/g, "")}`,
          e164Number: item.phone_number,
          countryIso: iso,
          countryName: meta.name,
          dialCode: meta.dialCode,
          countryFlag: meta.flagEmoji,
          cityRegion: item.locality || item.region || meta.name,
          numberType: resolvedType,
          setupPriceCents: resolvedType === "TOLL_FREE" ? 499 : 199,
          monthlyPriceCents: meta.monthlyBasePriceCents,
          voiceSupported: voiceCapable,
          smsSupported: smsCapable,
          available: true,
          providerId: this.providerId,
          providerNumberSid: "",
        });
      }
    }

    return results;
  }

  async purchaseNumber({ e164Number, countryIso, smsWebhookUrl, voiceWebhookUrl, statusCallbackUrl }) {
    this._assertConfigured();
    if (!e164Number) throw new Error("e164Number is required to provision a real Twilio number.");

    const body = new URLSearchParams({
      PhoneNumber: e164Number,
      SmsMethod: "POST",
      VoiceMethod: "POST",
    });
    if (smsWebhookUrl) body.set("SmsUrl", smsWebhookUrl);
    if (voiceWebhookUrl) body.set("VoiceUrl", voiceWebhookUrl);
    if (statusCallbackUrl) body.set("StatusCallback", statusCallbackUrl);

    const url = `${this.apiBase}/Accounts/${encodeURIComponent(this.accountSid)}/IncomingPhoneNumbers.json`;
    const res = await this.fetchImpl(url, {
      method: "POST",
      headers: {
        Authorization: this._authHeader(),
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: body.toString(),
    });

    const json = await res.json();
    if (!res.ok || !json.sid) {
      throw new Error(json.message || `Twilio failed to provision ${e164Number} (HTTP ${res.status})`);
    }

    // Confirm number is active on provider side before returning
    const statusValue = String(json.status || "in-use").toLowerCase();
    if (statusValue === "closed" || statusValue === "suspended") {
      throw new Error(`Twilio reported non-active status (${json.status}) for ${e164Number}`);
    }

    const meta = getCountryMeta(countryIso || "GB");
    const activatedAt = new Date();
    const expiresAt = new Date(activatedAt.getTime() + 30 * 24 * 60 * 60 * 1000);

    return {
      providerId: this.providerId,
      providerNumberSid: json.sid,
      e164Number: json.phone_number || e164Number,
      countryIso: meta.isoCode,
      countryName: meta.name,
      dialCode: meta.dialCode,
      countryFlag: meta.flagEmoji,
      status: "ACTIVE",
      smsEnabled: Boolean(json.capabilities?.sms ?? true),
      voiceEnabled: Boolean(json.capabilities?.voice ?? true),
      activatedAtIso: activatedAt.toISOString(),
      expiresAtIso: expiresAt.toISOString(),
      renewalDateLabel: expiresAt.toISOString().slice(0, 10),
    };
  }

  async renewNumber({ providerNumberSid }) {
    this._assertConfigured();
    if (!providerNumberSid) throw new Error("providerNumberSid is required for renewal check.");

    const url = `${this.apiBase}/Accounts/${encodeURIComponent(this.accountSid)}/IncomingPhoneNumbers/${encodeURIComponent(providerNumberSid)}.json`;
    const res = await this.fetchImpl(url, {
      method: "GET",
      headers: { Authorization: this._authHeader() },
    });
    const json = await res.json();
    if (!res.ok || !json.sid) {
      throw new Error(json.message || `Provider number ${providerNumberSid} could not be verified for renewal.`);
    }
    const nextExpiry = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
    return {
      confirmed: true,
      providerNumberSid: json.sid,
      status: "ACTIVE",
      expiresAtIso: nextExpiry.toISOString(),
      renewalDateLabel: nextExpiry.toISOString().slice(0, 10),
    };
  }

  async releaseNumber({ providerNumberSid }) {
    this._assertConfigured();
    if (!providerNumberSid) throw new Error("providerNumberSid is required to release number.");

    const url = `${this.apiBase}/Accounts/${encodeURIComponent(this.accountSid)}/IncomingPhoneNumbers/${encodeURIComponent(providerNumberSid)}.json`;
    const res = await this.fetchImpl(url, {
      method: "DELETE",
      headers: { Authorization: this._authHeader() },
    });
    if (!res.ok && res.status !== 204) {
      const txt = await res.text();
      throw new Error(`Twilio release failed (${res.status}): ${txt}`);
    }
    return { released: true, providerNumberSid };
  }

  async sendSms({ fromNumber, toNumber, body, statusCallbackUrl }) {
    this._assertConfigured();
    const form = new URLSearchParams({
      From: fromNumber,
      To: toNumber,
      Body: body,
    });
    if (statusCallbackUrl) form.set("StatusCallback", statusCallbackUrl);

    const url = `${this.apiBase}/Accounts/${encodeURIComponent(this.accountSid)}/Messages.json`;
    const res = await this.fetchImpl(url, {
      method: "POST",
      headers: {
        Authorization: this._authHeader(),
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: form.toString(),
    });

    const json = await res.json();
    if (!res.ok || !json.sid) {
      throw new Error(json.message || `Twilio SMS dispatch failed (${res.status})`);
    }
    return {
      providerMessageSid: json.sid,
      providerId: this.providerId,
      status: String(json.status || "QUEUED").toUpperCase(),
    };
  }

  async initiateCall({ fromNumber, toNumber, twimlUrl, statusCallbackUrl }) {
    this._assertConfigured();
    const form = new URLSearchParams({
      From: fromNumber,
      To: toNumber,
      Url: twimlUrl || "https://handler.twilio.com/twiml/EH00000000000000000000000000000000",
    });
    if (statusCallbackUrl) {
      form.set("StatusCallback", statusCallbackUrl);
      form.set("StatusCallbackMethod", "POST");
    }

    const url = `${this.apiBase}/Accounts/${encodeURIComponent(this.accountSid)}/Calls.json`;
    const res = await this.fetchImpl(url, {
      method: "POST",
      headers: {
        Authorization: this._authHeader(),
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: form.toString(),
    });
    const json = await res.json();
    if (!res.ok || !json.sid) {
      throw new Error(json.message || `Twilio Call initiation failed (${res.status})`);
    }
    return {
      providerCallSid: json.sid,
      providerId: this.providerId,
      status: String(json.status || "RINGING").toUpperCase(),
    };
  }

  /**
   * Queries legitimate public carrier CNAM / business caller-name & line-type metadata via Twilio Lookup v2.
   * Explicitly separates BUSINESS caller listings from unverified CONSUMER CNAM strings.
   */
  async lookupPhoneIdentity(e164Number) {
    if (!this.isConfigured() || !e164Number) return null;
    const url = `${this.lookupApiBase}/PhoneNumbers/${encodeURIComponent(e164Number)}?Fields=caller_name,line_type_intelligence`;
    const res = await this.fetchImpl(url, {
      method: "GET",
      headers: { Authorization: this._authHeader() },
    });
    if (!res.ok) {
      return null;
    }
    const json = await res.json();
    const callerInfo = json.caller_name || {};
    const rawCallerName = String(callerInfo.caller_name || "").trim();
    const callerType = String(callerInfo.caller_type || "").toUpperCase();
    const lineInfo = json.line_type_intelligence || {};
    const carrierName = String(lineInfo.carrier_name || "").trim();
    const lineType = String(lineInfo.type || "").trim();

    if (!rawCallerName && !carrierName) {
      return null;
    }

    const isBusinessCaller = callerType === "BUSINESS" && Boolean(rawCallerName);
    return {
      countryCode: json.country_code ? String(json.country_code).toUpperCase() : "",
      verifiedBusinessName: isBusinessCaller ? rawCallerName : "",
      publicCallerIdentity: !isBusinessCaller && rawCallerName ? rawCallerName : "",
      carrierName,
      lineType,
      isVerifiedBusiness: isBusinessCaller,
      source: isBusinessCaller
        ? "Twilio Lookup v2 (Verified Business Caller ID)"
        : rawCallerName
          ? "Twilio Lookup v2 (Public CNAM Listing — Unverified)"
          : "Twilio Lookup v2 (Line-Type Carrier Intelligence)",
    };
  }

  /**
   * Computes standard Twilio X-Twilio-Signature (HMAC-SHA1 Base64 over URL + sorted POST params).
   */
  computeSignature(fullUrl, params = {}) {
    const keys = Object.keys(params).sort();
    let payload = fullUrl;
    for (const key of keys) {
      payload += key + String(params[key] ?? "");
    }
    return crypto.createHmac("sha1", this.authToken).update(payload, "utf8").digest("base64");
  }

  verifyWebhookSignature({ fullUrl, params, headerSignature }) {
    if (!this.isConfigured() || !headerSignature) return false;
    const expected = this.computeSignature(fullUrl, params);
    const a = Buffer.from(expected, "utf8");
    const b = Buffer.from(String(headerSignature), "utf8");
    if (a.length !== b.length) return false;
    return crypto.timingSafeEqual(a, b);
  }
}

module.exports = { TwilioProvider };
