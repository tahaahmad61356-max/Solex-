const fs = require("node:fs");
const path = require("node:path");
const crypto = require("node:crypto");

class TelecomStore {
  constructor(filePath = null) {
    this.filePath = filePath;
    this.state = {
      numbers: [], // Genuine provider-issued number profiles mapped to userId
      messages: [], // Genuine webhook/API SMS messages mapped to numberId & userId
      calls: [], // Genuine webhook/API call logs mapped to numberId & userId
    };
    if (this.filePath) {
      this._load();
    }
  }

  _load() {
    try {
      if (fs.existsSync(this.filePath)) {
        const parsed = JSON.parse(fs.readFileSync(this.filePath, "utf8"));
        this.state.numbers = Array.isArray(parsed.numbers) ? parsed.numbers : [];
        this.state.messages = Array.isArray(parsed.messages) ? parsed.messages : [];
        this.state.calls = Array.isArray(parsed.calls) ? parsed.calls : [];
      }
    } catch {
      // Keep clean empty store if unreadable
    }
  }

  _save() {
    if (!this.filePath) return;
    fs.mkdirSync(path.dirname(this.filePath), { recursive: true });
    fs.writeFileSync(this.filePath, JSON.stringify(this.state, null, 2), "utf8");
  }

  saveProvisionedNumber(record) {
    if (!record?.providerNumberSid || !record?.e164Number || !record?.userId) {
      throw new Error("Cannot store number without confirmed providerNumberSid, e164Number, and userId.");
    }
    const numberProfile = {
      numberId: record.numberId || `num_${crypto.randomUUID().slice(0, 12)}`,
      userId: record.userId,
      userEmail: record.userEmail || "",
      userDisplayName: record.userDisplayName || "",
      shareIdentityWithConsent: Boolean(record.shareIdentityWithConsent),
      organizationName: record.organizationName || "",
      e164Number: record.e164Number,
      countryIso: record.countryIso,
      countryName: record.countryName,
      dialCode: record.dialCode,
      countryFlag: record.countryFlag,
      numberType: record.numberType || "MOBILE",
      monthlyPriceCents: Number(record.monthlyPriceCents || 499),
      status: record.status || "ACTIVE",
      providerId: record.providerId,
      providerNumberSid: record.providerNumberSid,
      smsEnabled: Boolean(record.smsEnabled),
      voiceEnabled: Boolean(record.voiceEnabled),
      activatedAtIso: record.activatedAtIso || new Date().toISOString(),
      expiresAtIso: record.expiresAtIso || new Date(Date.now() + 30 * 86400000).toISOString(),
      renewalDateLabel: record.renewalDateLabel || new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10),
    };
    this.state.numbers.push(numberProfile);
    this._save();
    return numberProfile;
  }

  listNumbersForUser(userId) {
    return this.state.numbers
      .filter((n) => n.userId === userId)
      .map((n) => ({
        ...n,
        unreadCount: this.state.messages.filter((m) => m.numberId === n.numberId && m.unread).length,
      }));
  }

  getOwnedNumber(numberId, userId) {
    const found = this.state.numbers.find((n) => n.numberId === numberId);
    if (!found) return null;
    if (found.userId !== userId) {
      const err = new Error("Forbidden: number does not belong to authenticated SOLEX user.");
      err.statusCode = 403;
      throw err;
    }
    return found;
  }

  findActiveByE164(e164Number) {
    return (
      this.state.numbers.find(
        (n) => n.e164Number === e164Number && (n.status === "ACTIVE" || n.status === "INACTIVE")
      ) || null
    );
  }

  updateUserIdentityConsent(userId, shareIdentityWithConsent, displayName) {
    let updatedCount = 0;
    for (const num of this.state.numbers) {
      if (num.userId === userId) {
        num.shareIdentityWithConsent = Boolean(shareIdentityWithConsent);
        if (displayName) {
          num.userDisplayName = String(displayName);
        }
        updatedCount += 1;
      }
    }
    if (updatedCount > 0) this._save();
    return { updatedCount, shareIdentityWithConsent: Boolean(shareIdentityWithConsent) };
  }

  updateNumberRenewal(numberId, userId, { expiresAtIso, renewalDateLabel, status }) {
    const owned = this.getOwnedNumber(numberId, userId);
    if (!owned) return null;
    owned.expiresAtIso = expiresAtIso;
    owned.renewalDateLabel = renewalDateLabel;
    owned.status = status || "ACTIVE";
    this._save();
    return owned;
  }

  markNumberReleased(numberId, userId) {
    const owned = this.getOwnedNumber(numberId, userId);
    if (!owned) return null;
    owned.status = "RELEASED";
    this._save();
    return owned;
  }

  addSmsMessage(msg) {
    const entry = {
      messageId: msg.messageId || `sms_${crypto.randomUUID().slice(0, 12)}`,
      numberId: msg.numberId,
      userId: msg.userId,
      virtualNumber: msg.virtualNumber,
      remoteNumber: msg.remoteNumber,
      senderName: msg.senderName || msg.remoteNumber,
      direction: msg.direction, // INBOUND | OUTBOUND
      body: msg.body,
      otpCode: msg.otpCode || "",
      deliveryStatus: msg.deliveryStatus || (msg.direction === "INBOUND" ? "RECEIVED" : "QUEUED"),
      providerMessageSid: msg.providerMessageSid || "",
      unread: Boolean(msg.unread),
      receivedAtIso: msg.receivedAtIso || new Date().toISOString(),
    };
    this.state.messages.push(entry);
    this._save();
    return entry;
  }

  updateSmsDeliveryStatus(providerMessageSid, status) {
    const target = this.state.messages.find((m) => m.providerMessageSid === providerMessageSid);
    if (!target) return null;
    target.deliveryStatus = String(status || target.deliveryStatus).toUpperCase();
    this._save();
    return target;
  }

  markNumberMessagesRead(numberId, userId) {
    this.getOwnedNumber(numberId, userId);
    let updated = 0;
    for (const msg of this.state.messages) {
      if (msg.numberId === numberId && msg.userId === userId && msg.unread) {
        msg.unread = false;
        updated += 1;
      }
    }
    if (updated > 0) this._save();
    return updated;
  }

  addCallRecord(call) {
    const entry = {
      callId: call.callId || `call_${crypto.randomUUID().slice(0, 12)}`,
      numberId: call.numberId,
      userId: call.userId,
      virtualNumber: call.virtualNumber,
      remoteNumber: call.remoteNumber,
      contactName: call.contactName || call.remoteNumber,
      direction: call.direction,
      status: call.status || "RINGING",
      durationSeconds: Number(call.durationSeconds || 0),
      providerId: call.providerId,
      providerCallSid: call.providerCallSid || "",
      createdAtIso: call.createdAtIso || new Date().toISOString(),
    };
    this.state.calls.push(entry);
    this._save();
    return entry;
  }

  updateCallStatus(providerCallSid, status, durationSeconds) {
    const target = this.state.calls.find((c) => c.providerCallSid === providerCallSid);
    if (!target) return null;
    if (status) target.status = String(status).toUpperCase();
    if (durationSeconds !== undefined) target.durationSeconds = Number(durationSeconds || 0);
    this._save();
    return target;
  }

  getNumberPortal(numberId, userId) {
    const numberProfile = this.getOwnedNumber(numberId, userId);
    if (!numberProfile) return null;

    const messages = this.state.messages
      .filter((m) => m.numberId === numberId && m.userId === userId)
      .sort((a, b) => Date.parse(b.receivedAtIso) - Date.parse(a.receivedAtIso));

    const otpMessages = messages.filter((m) => Boolean(m.otpCode));
    const calls = this.state.calls
      .filter((c) => c.numberId === numberId && c.userId === userId)
      .sort((a, b) => Date.parse(b.createdAtIso) - Date.parse(a.createdAtIso));

    return {
      number: numberProfile,
      unreadCount: messages.filter((m) => m.unread).length,
      messages,
      otpMessages,
      calls,
    };
  }
}

module.exports = { TelecomStore };
