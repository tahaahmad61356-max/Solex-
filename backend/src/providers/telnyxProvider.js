const crypto = require("node:crypto");
const { TelecomProvider, MESSAGE_NOT_ACTIVATED } = require("./telecomProvider");
const { getCountryMeta } = require("../services/countryCatalog");

class TelnyxProvider extends TelecomProvider {
  constructor(options = {}) {
    super("TELNYX", "Telnyx Global Voice & Messaging");
    this.apiKey = options.apiKey || process.env.TELNYX_API_KEY || "";
    this.webhookSecret = options.webhookSecret || process.env.TELNYX_WEBHOOK_SECRET || "";
    this.apiBase = options.apiBase || "https://api.telnyx.com/v2";
    this.fetchImpl = options.fetchImpl || global.fetch;
  }

  isConfigured() {
    return Boolean(this.apiKey);
  }

  _headers(extra = {}) {
    return {
      Authorization: `Bearer ${this.apiKey}`,
      "Content-Type": "application/json",
      ...extra,
    };
  }

  _assertConfigured() {
    if (!this.isConfigured()) {
      const err = new Error(MESSAGE_NOT_ACTIVATED);
      err.statusCode = 503;
      throw err;
    }
  }

  async searchAvailableNumbers({ countryIso = "GB", numberType = "ALL" }) {
    this._assertConfigured();
    const iso = String(countryIso || "GB").toUpperCase();
    const meta = getCountryMeta(iso);

    const qs = new URLSearchParams({
      "filter[country_code]": iso,
      "filter[limit]": "20",
    });
    if (numberType !== "ALL") {
      const telnyxType =
        numberType === "MOBILE" ? "mobile" : numberType === "TOLL_FREE" ? "toll_free" : "local";
      qs.set("filter[phone_number_type]", telnyxType);
    }

    const res = await this.fetchImpl(`${this.apiBase}/available_phone_numbers?${qs.toString()}`, {
      method: "GET",
      headers: this._headers(),
    });
    if (!res.ok) {
      const txt = await res.text();
      throw new Error(`Telnyx number search failed (${res.status}): ${txt}`);
    }
    const json = await res.json();
    const rows = Array.isArray(json.data) ? json.data : [];

    return rows.map((row) => {
      const features = Array.isArray(row.features) ? row.features.map((f) => f.name || f) : [];
      const smsSupported = features.length === 0 || features.includes("sms");
      const voiceSupported = features.length === 0 || features.includes("voice");
      const regionInfo = Array.isArray(row.region_information) ? row.region_information[0] : null;
      const resolvedType =
        String(row.phone_number_type || "local").toUpperCase() === "TOLL_FREE"
          ? "TOLL_FREE"
          : String(row.phone_number_type || "local").toUpperCase();
      return {
        id: `telnyx_${iso}_${String(row.phone_number || "").replace(/[^0-9]/g, "")}`,
        e164Number: row.phone_number,
        countryIso: iso,
        countryName: meta.name,
        dialCode: meta.dialCode,
        countryFlag: meta.flagEmoji,
        cityRegion: regionInfo?.region_name || meta.name,
        numberType: resolvedType === "MOBILE" || resolvedType === "TOLL_FREE" ? resolvedType : "LOCAL",
        setupPriceCents: Math.round(Number(row.cost_information?.upfront_cost || 1.99) * 100),
        monthlyPriceCents: Math.round(
          Number(row.cost_information?.monthly_cost || meta.monthlyBasePriceCents / 100) * 100
        ),
        voiceSupported,
        smsSupported,
        available: true,
        providerId: this.providerId,
        providerNumberSid: "",
      };
    });
  }

  async purchaseNumber({ e164Number, countryIso }) {
    this._assertConfigured();
    const res = await this.fetchImpl(`${this.apiBase}/number_orders`, {
      method: "POST",
      headers: this._headers(),
      body: JSON.stringify({
        phone_numbers: [{ phone_number: e164Number }],
      }),
    });
    const json = await res.json();
    const order = json.data;
    if (!res.ok || !order?.id) {
      throw new Error(json.errors?.[0]?.detail || `Telnyx purchase failed (${res.status})`);
    }
    const orderStatus = String(order.status || "").toLowerCase();
    if (orderStatus === "failed") {
      throw new Error(`Telnyx rejected provisioning order for ${e164Number}`);
    }

    const meta = getCountryMeta(countryIso || "GB");
    const activatedAt = new Date();
    const expiresAt = new Date(activatedAt.getTime() + 30 * 24 * 60 * 60 * 1000);
    return {
      providerId: this.providerId,
      providerNumberSid: order.id,
      e164Number,
      countryIso: meta.isoCode,
      countryName: meta.name,
      dialCode: meta.dialCode,
      countryFlag: meta.flagEmoji,
      status: "ACTIVE",
      smsEnabled: true,
      voiceEnabled: true,
      activatedAtIso: activatedAt.toISOString(),
      expiresAtIso: expiresAt.toISOString(),
      renewalDateLabel: expiresAt.toISOString().slice(0, 10),
    };
  }

  async renewNumber({ providerNumberSid }) {
    this._assertConfigured();
    const res = await this.fetchImpl(`${this.apiBase}/phone_numbers/${encodeURIComponent(providerNumberSid)}`, {
      method: "GET",
      headers: this._headers(),
    });
    if (!res.ok) {
      throw new Error(`Telnyx could not verify number ${providerNumberSid} for renewal.`);
    }
    const nextExpiry = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
    return {
      confirmed: true,
      providerNumberSid,
      status: "ACTIVE",
      expiresAtIso: nextExpiry.toISOString(),
      renewalDateLabel: nextExpiry.toISOString().slice(0, 10),
    };
  }

  async releaseNumber({ providerNumberSid }) {
    this._assertConfigured();
    const res = await this.fetchImpl(`${this.apiBase}/phone_numbers/${encodeURIComponent(providerNumberSid)}`, {
      method: "DELETE",
      headers: this._headers(),
    });
    if (!res.ok) {
      throw new Error(`Telnyx release failed (${res.status})`);
    }
    return { released: true, providerNumberSid };
  }

  async sendSms({ fromNumber, toNumber, body }) {
    this._assertConfigured();
    const res = await this.fetchImpl(`${this.apiBase}/messages`, {
      method: "POST",
      headers: this._headers(),
      body: JSON.stringify({
        from: fromNumber,
        to: toNumber,
        text: body,
      }),
    });
    const json = await res.json();
    if (!res.ok || !json.data?.id) {
      throw new Error(json.errors?.[0]?.detail || `Telnyx SMS failed (${res.status})`);
    }
    return {
      providerMessageSid: json.data.id,
      providerId: this.providerId,
      status: "QUEUED",
    };
  }

  async initiateCall({ fromNumber, toNumber }) {
    this._assertConfigured();
    const res = await this.fetchImpl(`${this.apiBase}/calls`, {
      method: "POST",
      headers: this._headers(),
      body: JSON.stringify({
        from: fromNumber,
        to: toNumber,
        connection_id: process.env.TELNYX_CONNECTION_ID || "",
      }),
    });
    const json = await res.json();
    if (!res.ok || !json.data?.call_control_id) {
      throw new Error(json.errors?.[0]?.detail || `Telnyx call failed (${res.status})`);
    }
    return {
      providerCallSid: json.data.call_control_id,
      providerId: this.providerId,
      status: "RINGING",
    };
  }

  async lookupPhoneIdentity(e164Number) {
    if (!this.isConfigured() || !e164Number) return null;
    const res = await this.fetchImpl(
      `${this.apiBase}/number_lookup/${encodeURIComponent(e164Number)}?type=caller-name&type=carrier`,
      {
        method: "GET",
        headers: this._headers(),
      }
    );
    if (!res.ok) return null;
    const json = await res.json();
    const data = json.data || {};
    const callerName = String(data.caller_name?.caller_name || "").trim();
    const carrierName = String(data.carrier?.name || "").trim();
    const lineType = String(data.portability?.line_type || data.carrier?.type || "").trim();
    if (!callerName && !carrierName) return null;

    return {
      countryCode: data.country_code ? String(data.country_code).toUpperCase() : "",
      verifiedBusinessName: "",
      publicCallerIdentity: callerName,
      carrierName,
      lineType,
      isVerifiedBusiness: false,
      source: callerName
        ? "Telnyx Number Lookup v2 (Public CNAM Listing — Unverified)"
        : "Telnyx Number Lookup v2 (Carrier Portability Info)",
    };
  }

  verifyWebhookSignature({ rawBody, headerSignature, timestampHeader }) {
    if (!this.webhookSecret || !headerSignature) return false;
    const signedPayload = `${timestampHeader || ""}|${rawBody}`;
    const expected = crypto.createHmac("sha256", this.webhookSecret).update(signedPayload, "utf8").digest("hex");
    const a = Buffer.from(expected, "utf8");
    const b = Buffer.from(String(headerSignature), "utf8");
    if (a.length !== b.length) return false;
    return crypto.timingSafeEqual(a, b);
  }
}

module.exports = { TelnyxProvider };
