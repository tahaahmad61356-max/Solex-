const OTP_CONTEXT_REGEX = /\b(otp|code|passcode|pin|verif(?:y|ication)|auth(?:entication)?|security|2fa|login|token|confirm)\b/i;
const DIGIT_CODE_REGEX = /\b(\d{4,8})\b/g;

/**
 * Extracts genuine OTP/verification codes from real inbound SMS messages received via carrier webhooks.
 * Never fabricates or modifies message content.
 */
function extractOtpCode(body) {
  if (!body || typeof body !== "string") return "";
  const trimmed = body.trim();
  if (!trimmed) return "";

  const matches = [...trimmed.matchAll(DIGIT_CODE_REGEX)].map((m) => m[1]);
  if (matches.length === 0) return "";

  if (OTP_CONTEXT_REGEX.test(trimmed)) {
    // Prefer 6-digit codes when multiple numeric sequences appear, else first valid 4-8 digit token.
    const sixDigit = matches.find((code) => code.length === 6);
    return sixDigit || matches[0];
  }

  return "";
}

module.exports = {
  extractOtpCode,
};
