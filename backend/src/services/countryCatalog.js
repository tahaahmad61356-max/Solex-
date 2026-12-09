const COUNTRY_CATALOG = [
  {
    isoCode: "GB",
    name: "United Kingdom",
    dialCode: "+44",
    flagEmoji: "🇬🇧",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "LAUNCH_MARKET_APPROVED",
    complianceSummary:
      "Primary SOLEX launch market. Real UK (+44) provisioning requires verified Ofcom carrier regulatory bundle & CLI compliance.",
    callRatePerMinCents: 4,
    smsRateCents: 2,
    monthlyBasePriceCents: 499,
  },
  {
    isoCode: "US",
    name: "United States",
    dialCode: "+1",
    flagEmoji: "🇺🇸",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "CARRIER_COMPLIANCE_REQUIRED",
    complianceSummary:
      "A2P 10DLC campaign registration & STIR/SHAKEN attestation required by licensed US carriers.",
    callRatePerMinCents: 3,
    smsRateCents: 2,
    monthlyBasePriceCents: 399,
  },
  {
    isoCode: "PK",
    name: "Pakistan",
    dialCode: "+92",
    flagEmoji: "🇵🇰",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "CARRIER_COMPLIANCE_REQUIRED",
    complianceSummary:
      "PTA international virtual telecom compliance and licensed interconnect documentation required.",
    callRatePerMinCents: 9,
    smsRateCents: 5,
    monthlyBasePriceCents: 899,
  },
  {
    isoCode: "CA",
    name: "Canada",
    dialCode: "+1",
    flagEmoji: "🇨🇦",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "CARRIER_COMPLIANCE_REQUIRED",
    complianceSummary:
      "CRTC caller identification & emergency calling disclosures required.",
    callRatePerMinCents: 4,
    smsRateCents: 2,
    monthlyBasePriceCents: 449,
  },
  {
    isoCode: "DE",
    name: "Germany",
    dialCode: "+49",
    flagEmoji: "🇩🇪",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "KYC_ADDRESS_REQUIRED",
    complianceSummary:
      "Bundesnetzagentur regulations require verified local German street address before provisioning.",
    callRatePerMinCents: 6,
    smsRateCents: 4,
    monthlyBasePriceCents: 699,
  },
  {
    isoCode: "FR",
    name: "France",
    dialCode: "+33",
    flagEmoji: "🇫🇷",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "KYC_ID_REQUIRED",
    complianceSummary:
      "ARCEP identity verification required prior to live French number assignment.",
    callRatePerMinCents: 6,
    smsRateCents: 4,
    monthlyBasePriceCents: 649,
  },
  {
    isoCode: "AU",
    name: "Australia",
    dialCode: "+61",
    flagEmoji: "🇦🇺",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "CARRIER_KYC_REQUIRED",
    complianceSummary:
      "ACMA KYC identity validation required for Australian mobile & geographic lines.",
    callRatePerMinCents: 5,
    smsRateCents: 3,
    monthlyBasePriceCents: 599,
  },
  {
    isoCode: "SG",
    name: "Singapore",
    dialCode: "+65",
    flagEmoji: "🇸🇬",
    enabled: true,
    voiceSupported: true,
    smsSupported: true,
    regulatoryStatus: "CARRIER_KYC_REQUIRED",
    complianceSummary:
      "IMDA sender-ID registration & KYC required for Singapore messaging routes.",
    callRatePerMinCents: 5,
    smsRateCents: 3,
    monthlyBasePriceCents: 799,
  },
];

const GLOBAL_DIALING_PREFIXES = [
  { isoCode: "GB", name: "United Kingdom", dialCode: "+44", flagEmoji: "🇬🇧" },
  { isoCode: "US", name: "United States / North America", dialCode: "+1", flagEmoji: "🇺🇸" },
  { isoCode: "PK", name: "Pakistan", dialCode: "+92", flagEmoji: "🇵🇰" },
  { isoCode: "AE", name: "United Arab Emirates", dialCode: "+971", flagEmoji: "🇦🇪" },
  { isoCode: "SA", name: "Saudi Arabia", dialCode: "+966", flagEmoji: "🇸🇦" },
  { isoCode: "QA", name: "Qatar", dialCode: "+974", flagEmoji: "🇶🇦" },
  { isoCode: "KW", name: "Kuwait", dialCode: "+965", flagEmoji: "🇰🇼" },
  { isoCode: "BH", name: "Bahrain", dialCode: "+973", flagEmoji: "🇧🇭" },
  { isoCode: "IN", name: "India", dialCode: "+91", flagEmoji: "🇮🇳" },
  { isoCode: "DE", name: "Germany", dialCode: "+49", flagEmoji: "🇩🇪" },
  { isoCode: "FR", name: "France", dialCode: "+33", flagEmoji: "🇫🇷" },
  { isoCode: "AU", name: "Australia", dialCode: "+61", flagEmoji: "🇦🇺" },
  { isoCode: "SG", name: "Singapore", dialCode: "+65", flagEmoji: "🇸🇬" },
  { isoCode: "ES", name: "Spain", dialCode: "+34", flagEmoji: "🇪🇸" },
  { isoCode: "IT", name: "Italy", dialCode: "+39", flagEmoji: "🇮🇹" },
  { isoCode: "NL", name: "Netherlands", dialCode: "+31", flagEmoji: "🇳🇱" },
  { isoCode: "SE", name: "Sweden", dialCode: "+46", flagEmoji: "🇸🇪" },
  { isoCode: "CH", name: "Switzerland", dialCode: "+41", flagEmoji: "🇨🇭" },
  { isoCode: "IE", name: "Ireland", dialCode: "+353", flagEmoji: "🇮🇪" },
  { isoCode: "JP", name: "Japan", dialCode: "+81", flagEmoji: "🇯🇵" },
  { isoCode: "CN", name: "China", dialCode: "+86", flagEmoji: "🇨🇳" },
  { isoCode: "TR", name: "Turkey", dialCode: "+90", flagEmoji: "🇹🇷" },
  { isoCode: "EG", name: "Egypt", dialCode: "+20", flagEmoji: "🇪🇬" },
  { isoCode: "NG", name: "Nigeria", dialCode: "+234", flagEmoji: "🇳🇬" },
  { isoCode: "ZA", name: "South Africa", dialCode: "+27", flagEmoji: "🇿🇦" },
  { isoCode: "BR", name: "Brazil", dialCode: "+55", flagEmoji: "🇧🇷" },
  { isoCode: "MX", name: "Mexico", dialCode: "+52", flagEmoji: "🇲🇽" },
  { isoCode: "MY", name: "Malaysia", dialCode: "+60", flagEmoji: "🇲🇾" },
  { isoCode: "ID", name: "Indonesia", dialCode: "+62", flagEmoji: "🇮🇩" },
  { isoCode: "PH", name: "Philippines", dialCode: "+63", flagEmoji: "🇵🇭" },
  { isoCode: "BD", name: "Bangladesh", dialCode: "+880", flagEmoji: "🇧🇩" },
  { isoCode: "LK", name: "Sri Lanka", dialCode: "+94", flagEmoji: "🇱🇰" },
  { isoCode: "NZ", name: "New Zealand", dialCode: "+64", flagEmoji: "🇳🇿" },
  { isoCode: "PL", name: "Poland", dialCode: "+48", flagEmoji: "🇵🇱" },
  { isoCode: "PT", name: "Portugal", dialCode: "+351", flagEmoji: "🇵🇹" },
  { isoCode: "BE", name: "Belgium", dialCode: "+32", flagEmoji: "🇧🇪" },
  { isoCode: "AT", name: "Austria", dialCode: "+43", flagEmoji: "🇦🇹" },
];

const SORTED_DIALING_PREFIXES = [...GLOBAL_DIALING_PREFIXES].sort(
  (a, b) => b.dialCode.length - a.dialCode.length
);

function getCountryMeta(isoCode) {
  const normalized = String(isoCode || "").toUpperCase();
  return (
    COUNTRY_CATALOG.find((c) => c.isoCode === normalized) || {
      isoCode: normalized || "GB",
      name: normalized || "United Kingdom",
      dialCode: "+44",
      flagEmoji: "🇬🇧",
      enabled: true,
      voiceSupported: true,
      smsSupported: true,
      regulatoryStatus: "CARRIER_COMPLIANCE_REQUIRED",
      complianceSummary: "Licensed carrier verification required.",
      callRatePerMinCents: 5,
      smsRateCents: 3,
      monthlyBasePriceCents: 499,
    }
  );
}

function normalizePhoneInput(rawPhone) {
  let cleaned = String(rawPhone || "").trim().replace(/[\s\-().]/g, "");
  if (!cleaned) return "";
  if (cleaned.startsWith("00")) {
    cleaned = `+${cleaned.slice(2)}`;
  } else if (!cleaned.startsWith("+") && /^\d+$/.test(cleaned)) {
    cleaned = `+${cleaned}`;
  }
  const digits = cleaned.replace(/[^0-9+]/g, "");
  return digits.startsWith("+") ? digits : `+${digits}`;
}

function detectCountryFromPhone(rawPhone) {
  const normalized = normalizePhoneInput(rawPhone);
  if (!normalized || normalized.length < 2) return null;
  // Canadian NANPA NPA refinement (+1 416, 647, 437, 514, 604, etc.) when full code entered
  const match = SORTED_DIALING_PREFIXES.find((entry) => normalized.startsWith(entry.dialCode));
  if (!match) return null;
  if (match.dialCode === "+1" && normalized.length >= 5) {
    const npa = normalized.slice(2, 5);
    const canadianNpas = new Set([
      "204", "226", "236", "249", "250", "289", "306", "343", "365", "403",
      "416", "418", "431", "437", "438", "450", "506", "514", "519", "548",
      "579", "581", "587", "604", "613", "639", "647", "672", "705", "709",
      "778", "780", "782", "807", "819", "825", "867", "873", "902", "905",
    ]);
    if (canadianNpas.has(npa)) {
      return { isoCode: "CA", name: "Canada", dialCode: "+1", flagEmoji: "🇨🇦" };
    }
  }
  return match;
}

module.exports = {
  COUNTRY_CATALOG,
  GLOBAL_DIALING_PREFIXES,
  getCountryMeta,
  normalizePhoneInput,
  detectCountryFromPhone,
};
