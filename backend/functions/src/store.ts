import * as fs from "fs";
import * as path from "path";
import * as admin from "firebase-admin";

export interface EmailRecipientDoc {
  email: string;
  languageCode?: string;
}

export interface SyncedEventDoc {
  userId: string;
  recipientEmail: string;
  recipients?: EmailRecipientDoc[];
  localEventId: number;
  remoteId: string;
  title: string;
  note: string;
  calendarType: "SOLAR" | "LUNAR";
  day: number;
  month: number;
  year: number;
  isLeapMonth: boolean;
  repeatRule: "NONE" | "MONTHLY" | "YEARLY" | "CUSTOM";
  customRepeatDays?: number | null;
  tag: string;
  eventType?: string;
  remindOnDay: boolean;
  remind1DayBefore: boolean;
  remind1WeekBefore: boolean;
  remind1MonthBefore?: boolean;
  isCanceled: boolean;
  notifyHour: number;
  notifyMinute: number;
  timeZoneId: string;
  language: string;
}

export interface MocDataStore {
  upsertEvent(userId: string, remoteId: string, doc: SyncedEventDoc): Promise<void>;
  deleteEvent(userId: string, remoteId: string): Promise<void>;
  listActiveEvents(): Promise<SyncedEventDoc[]>;
  incrementRateLimit(docId: string, maxPerWindow: number): Promise<boolean>;
  isEmailUnsubscribed(emailHash: string): Promise<boolean>;
  saveUnsubscribeToken(token: string, emailHash: string, emailNormalized: string): Promise<void>;
  consumeUnsubscribeToken(token: string): Promise<string | null>;
  markEmailUnsubscribed(emailHash: string): Promise<void>;
  tryAcquireSentLog(logId: string, emailHash: string): Promise<boolean>;
  cleanupOldSentLogs(cutoffMillis: number): Promise<number>;
}

export class FirestoreDataStore implements MocDataStore {
  constructor(private readonly db: admin.firestore.Firestore) {}

  async upsertEvent(userId: string, remoteId: string, doc: SyncedEventDoc): Promise<void> {
    await this.db
      .collection("users")
      .doc(userId)
      .collection("events")
      .doc(remoteId)
      .set({ ...doc, updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
  }

  async deleteEvent(userId: string, remoteId: string): Promise<void> {
    await this.db.collection("users").doc(userId).collection("events").doc(remoteId).delete();
  }

  async listActiveEvents(): Promise<SyncedEventDoc[]> {
    const snap = await this.db.collectionGroup("events").where("isCanceled", "==", false).get();
    return snap.docs.map((d) => d.data() as SyncedEventDoc);
  }

  async incrementRateLimit(docId: string, maxPerWindow: number): Promise<boolean> {
    const ref = this.db.collection("rateLimits").doc(docId);
    return this.db.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      const count = snap.exists ? Number(snap.data()?.count || 0) : 0;
      if (count >= maxPerWindow) return false;
      tx.set(ref, { count: count + 1, updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
      return true;
    });
  }

  async isEmailUnsubscribed(emailHash: string): Promise<boolean> {
    const snap = await this.db.collection("unsubscribedEmails").doc(emailHash).get();
    return snap.exists && snap.data()?.active === true;
  }

  async saveUnsubscribeToken(token: string, emailHash: string, emailNormalized: string): Promise<void> {
    await this.db.collection("unsubscribeTokens").doc(token).set({
      emailHash,
      emailNormalized,
      createdAt: admin.firestore.FieldValue.serverTimestamp()
    });
  }

  async consumeUnsubscribeToken(token: string): Promise<string | null> {
    const ref = this.db.collection("unsubscribeTokens").doc(token);
    const snap = await ref.get();
    if (!snap.exists) return null;
    const hash = String(snap.data()?.emailHash || "");
    await ref.delete();
    return hash || null;
  }

  async markEmailUnsubscribed(emailHash: string): Promise<void> {
    await this.db.collection("unsubscribedEmails").doc(emailHash).set({
      active: true,
      unsubscribedAt: admin.firestore.FieldValue.serverTimestamp()
    });
  }

  async tryAcquireSentLog(logId: string, emailHash: string): Promise<boolean> {
    const ref = this.db.collection("sentLogs").doc(logId);
    return this.db.runTransaction(async (tx) => {
      const existing = await tx.get(ref);
      if (existing.exists) return false;
      tx.set(ref, { sentAt: admin.firestore.FieldValue.serverTimestamp(), emailHash });
      return true;
    });
  }

  async cleanupOldSentLogs(cutoffMillis: number): Promise<number> {
    const cutoff = admin.firestore.Timestamp.fromMillis(cutoffMillis);
    const old = await this.db.collection("sentLogs").where("sentAt", "<", cutoff).limit(400).get();
    if (old.empty) return 0;
    const batch = this.db.batch();
    old.docs.forEach((d) => batch.delete(d.ref));
    await batch.commit();
    return old.size;
  }
}

interface LocalDbSchema {
  events: Record<string, SyncedEventDoc>;
  rateLimits: Record<string, number>;
  unsubscribedEmails: Record<string, boolean>;
  unsubscribeTokens: Record<string, { emailHash: string; emailNormalized: string }>;
  sentLogs: Record<string, { sentAtMillis: number; emailHash: string }>;
}

/**
 * Local JSON persistence store used automatically when running Functions Emulator
 * without Java-21 Firestore Emulator (no cloud Blaze project calls).
 */
export class LocalJsonDataStore implements MocDataStore {
  private readonly filePath = path.join(__dirname, "..", "local_db.json");

  private readDb(): LocalDbSchema {
    try {
      if (fs.existsSync(this.filePath)) {
        const parsed = JSON.parse(fs.readFileSync(this.filePath, "utf8")) as Partial<LocalDbSchema>;
        return {
          events: parsed.events || {},
          rateLimits: parsed.rateLimits || {},
          unsubscribedEmails: parsed.unsubscribedEmails || {},
          unsubscribeTokens: parsed.unsubscribeTokens || {},
          sentLogs: parsed.sentLogs || {}
        };
      }
    } catch {
      // Fall back to fresh DB if file was partially written
    }
    return { events: {}, rateLimits: {}, unsubscribedEmails: {}, unsubscribeTokens: {}, sentLogs: {} };
  }

  private writeDb(data: LocalDbSchema): void {
    const tmp = `${this.filePath}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(data, null, 2), "utf8");
    fs.renameSync(tmp, this.filePath);
  }

  async upsertEvent(userId: string, remoteId: string, doc: SyncedEventDoc): Promise<void> {
    const db = this.readDb();
    db.events[`${userId}::${remoteId}`] = doc;
    this.writeDb(db);
  }

  async deleteEvent(userId: string, remoteId: string): Promise<void> {
    const db = this.readDb();
    delete db.events[`${userId}::${remoteId}`];
    this.writeDb(db);
  }

  async listActiveEvents(): Promise<SyncedEventDoc[]> {
    const db = this.readDb();
    return Object.values(db.events).filter((e) => !e.isCanceled);
  }

  async incrementRateLimit(docId: string, maxPerWindow: number): Promise<boolean> {
    const db = this.readDb();
    const cur = db.rateLimits[docId] || 0;
    if (cur >= maxPerWindow) return false;
    db.rateLimits[docId] = cur + 1;
    this.writeDb(db);
    return true;
  }

  async isEmailUnsubscribed(emailHash: string): Promise<boolean> {
    const db = this.readDb();
    return db.unsubscribedEmails[emailHash] === true;
  }

  async saveUnsubscribeToken(token: string, emailHash: string, emailNormalized: string): Promise<void> {
    const db = this.readDb();
    db.unsubscribeTokens[token] = { emailHash, emailNormalized };
    this.writeDb(db);
  }

  async consumeUnsubscribeToken(token: string): Promise<string | null> {
    const db = this.readDb();
    const entry = db.unsubscribeTokens[token];
    if (!entry) return null;
    delete db.unsubscribeTokens[token];
    this.writeDb(db);
    return entry.emailHash;
  }

  async markEmailUnsubscribed(emailHash: string): Promise<void> {
    const db = this.readDb();
    db.unsubscribedEmails[emailHash] = true;
    this.writeDb(db);
  }

  async tryAcquireSentLog(logId: string, emailHash: string): Promise<boolean> {
    const db = this.readDb();
    if (db.sentLogs[logId]) return false;
    db.sentLogs[logId] = { sentAtMillis: Date.now(), emailHash };
    this.writeDb(db);
    return true;
  }

  async cleanupOldSentLogs(cutoffMillis: number): Promise<number> {
    const db = this.readDb();
    let removed = 0;
    for (const [k, v] of Object.entries(db.sentLogs)) {
      if (v.sentAtMillis < cutoffMillis) {
        delete db.sentLogs[k];
        removed++;
      }
    }
    if (removed > 0) this.writeDb(db);
    return removed;
  }
}

export function createDataStore(): { store: MocDataStore; isLocalFileStore: boolean } {
  const isEmulator = process.env.FUNCTIONS_EMULATOR === "true";
  const hasFirestoreEmulator = Boolean(process.env.FIRESTORE_EMULATOR_HOST);
  if (isEmulator && !hasFirestoreEmulator) {
    return { store: new LocalJsonDataStore(), isLocalFileStore: true };
  }
  return { store: new FirestoreDataStore(admin.firestore()), isLocalFileStore: false };
}
