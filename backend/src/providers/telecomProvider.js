const MESSAGE_NOT_ACTIVATED = "Real number service is not activated yet.";
const MESSAGE_NONE_AVAILABLE = "No working numbers currently available.";
const MESSAGE_IDENTITY_UNAVAILABLE = "Owner identity unavailable.";

/**
 * Provider-independent base contract for licensed virtual telecom carriers.
 */
class TelecomProvider {
  constructor(providerId, displayName) {
    this.providerId = providerId;
    this.displayName = displayName;
  }

  isConfigured() {
    return false;
  }

  getStatus() {
    const configured = this.isConfigured();
    return {
      providerId: this.providerId,
      displayName: this.displayName,
      configured,
      message: configured ? `${this.displayName} connected.` : MESSAGE_NOT_ACTIVATED,
    };
  }

  async searchAvailableNumbers() {
    throw new Error("searchAvailableNumbers() must be implemented by provider.");
  }

  async purchaseNumber() {
    throw new Error("purchaseNumber() must be implemented by provider.");
  }

  async renewNumber() {
    throw new Error("renewNumber() must be implemented by provider.");
  }

  async releaseNumber() {
    throw new Error("releaseNumber() must be implemented by provider.");
  }

  async sendSms() {
    throw new Error("sendSms() must be implemented by provider.");
  }

  async initiateCall() {
    throw new Error("initiateCall() must be implemented by provider.");
  }

  async lookupPhoneIdentity() {
    return null;
  }

  verifyWebhookSignature() {
    return false;
  }
}

module.exports = {
  TelecomProvider,
  MESSAGE_NOT_ACTIVATED,
  MESSAGE_NONE_AVAILABLE,
  MESSAGE_IDENTITY_UNAVAILABLE,
};
