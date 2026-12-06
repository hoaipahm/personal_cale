import * as crypto from "crypto";
import * as fs from "fs";
import * as path from "path";
import * as admin from "firebase-admin";
import { onRequest } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import sgMail from "@sendgrid/mail";
import * as nodemailer from "nodemailer";
import { EmailLanguage, normalizeEmailLanguage, renderRetroSheetEmailHtml } from "./emailTemplate";
import { solarToLunar } from "./lunar";
import { createDataStore, EmailRecipientDoc, SyncedEventDoc } from "./store";

admin.initializeApp();
const { store, isLocalFileStore } = createDataStore();

const BADGE_COPY: Record<EmailLanguage, { today: string; d1: string; w1: string; m1: string; test: string; fallback: string; lunarPrefix: string }> = {
  en: { today: "TODAY", d1: "IN 1 DAY", w1: "IN 7 DAYS", m1: "IN 30 DAYS", test: "TEST SHEET", fallback: "FALLBACK", lunarPrefix: "LUNAR" },
  vi: { today: "HÔM NAY", d1: "CÒN 1 NGÀY", w1: "CÒN 1 TUẦN", m1: "CÒN 1 THÁNG", test: "THỬ NGHIỆM", fallback: "DỰ PHÒNG", lunarPrefix: "ÂM LỊCH" },
  fr: { today: "AUJOURD'HUI", d1: "J-1", w1: "J-7", m1: "J-30", test: "TEST", fallback: "SECOURS", lunarPrefix: "LUNAIRE" },
  "zh-Hans": { today: "今天", d1: "还有1天", w1: "还有1周", m1: "还有1个月", test: "测试页", fallback: "备用提醒", lunarPrefix: "农历" },
  "zh-Hant": { today: "今天", d1: "還有1天", w1: "還有1週", m1: "還有1個月", test: "測試頁", fallback: "備用提醒", lunarPrefix: "農曆" },
  ja: { today: "今日", d1: "あと1日", w1: "あと1週間", m1: "あと1ヶ月", test: "テスト", fallback: "再通知", lunarPrefix: "旧暦" },
  "nl-BE": { today: "VANDAAG", d1: "MORGEN", w1: "OVER 7D", m1: "OVER 30D", test: "TESTPAGINA", fallback: "NOODMAIL", lunarPrefix: "MAAN" },
  de: { today: "HEUTE", d1: "IN 1 TAG", w1: "IN 7 TAGEN", m1: "IN 30 TAGEN", test: "TESTBLATT", fallback: "ERSATZ", lunarPrefix: "MOND" }
};

function isValidEmail(email: string): boolean {
  return email.length <= 254 && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

function hashEmail(email: string): string {
  return crypto.createHash("sha256").update(email.trim().toLowerCase()).digest("hex");
}

async function enforceRateLimit(userId: string, action: string, maxPerWindow = 40): Promise<boolean> {
  const bucketMs = 10 * 60 * 1000;
  const bucket = Math.floor(Date.now() / bucketMs);
  const docId = `${userId.replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 64)}_${action}_${bucket}`;
  return store.incrementRateLimit(docId, maxPerWindow);
}

async function ensureUnsubscribeUrl(email: string): Promise<string | undefined> {
  const baseUrl = process.env.MOC_FUNCTIONS_BASE_URL;
  if (!baseUrl || !baseUrl.startsWith("https://")) return undefined;
  const emailHash = hashEmail(email);
  const token = crypto.randomBytes(24).toString("hex");
  await store.saveUnsubscribeToken(token, emailHash, email.trim().toLowerCase());
  return `${baseUrl.replace(/\/$/, "")}/unsubscribe?token=${token}`;
}

async function sendRetroEmail(to: string, subject: string, html: string): Promise<void> {
  const sendGridKey = process.env.SENDGRID_API_KEY;
  const fromEmail = process.env.MOC_FROM_EMAIL || "noreply@moc-calendar.app";

  if (sendGridKey) {
    sgMail.setApiKey(sendGridKey);
    await sgMail.send({ to, from: fromEmail, subject, html });
    return;
  }

  const gmailUser = process.env.GMAIL_SENDER_USER;
  const gmailPass = process.env.GMAIL_APP_PASSWORD;
  if (gmailUser && gmailPass && !gmailPass.includes("xxxx")) {
    const transporter = nodemailer.createTransport({
      service: "gmail",
      auth: { user: gmailUser, pass: gmailPass }
    });
    await transporter.sendMail({ from: gmailUser, to, subject, html });
    return;
  }

  if (process.env.FUNCTIONS_EMULATOR === "true") {
    const outDir = path.join(__dirname, "..", "local_outbox");
    fs.mkdirSync(outDir, { recursive: true });
    const fileName = `email_${Date.now()}.html`;
    fs.writeFileSync(path.join(outDir, fileName), `<!-- TO: ${to} | SUBJECT: ${subject} -->\n` + html, "utf8");
    throw new Error(`SMTP credentials not set in backend/functions/.env; HTML preview saved to local_outbox/${fileName}`);
  }

  throw new Error("No email provider configured (set SENDGRID_API_KEY or GMAIL_SENDER_USER/GMAIL_APP_PASSWORD).");
}

function collectValidRecipients(evt: {
  recipientEmail?: string;
  recipients?: EmailRecipientDoc[];
  language: string;
}): Array<{ email: string; language: EmailLanguage }> {
  const out = new Map<string, EmailLanguage>();
  const defaultLang = normalizeEmailLanguage(evt.language);

  if (evt.recipientEmail) {
    for (const part of evt.recipientEmail.split(",")) {
      const clean = part.trim();
      if (isValidEmail(clean)) out.set(clean.toLowerCase(), defaultLang);
    }
  }
  for (const r of evt.recipients || []) {
    const clean = (r.email || "").trim();
    if (isValidEmail(clean)) {
      out.set(clean.toLowerCase(), normalizeEmailLanguage(r.languageCode || evt.language));
    }
  }
  return Array.from(out.entries()).map(([email, language]) => ({ email, language }));
}

export const syncEvent = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ ok: false, error: "Method not allowed" });
    return;
  }
  const body = req.body as Partial<SyncedEventDoc>;
  if (
    !body.userId ||
    !body.recipientEmail ||
    !body.title ||
    !body.day ||
    !body.month ||
    !body.year ||
    body.day < 1 ||
    body.day > 31 ||
    body.month < 1 ||
    body.month > 12 ||
    body.year < 1900 ||
    body.year > 2100
  ) {
    res.status(400).json({ ok: false, error: "Invalid event payload" });
    return;
  }

  const validRecipients = collectValidRecipients({
    recipientEmail: body.recipientEmail,
    recipients: body.recipients,
    language: body.language || "en"
  });
  if (validRecipients.length === 0) {
    res.status(400).json({ ok: false, error: "No valid recipient email" });
    return;
  }

  if (!(await enforceRateLimit(body.userId, "syncEvent", 120))) {
    res.status(429).json({ ok: false, error: "Rate limit exceeded" });
    return;
  }

  const remoteId = (body.remoteId || `evt_${body.localEventId ?? Date.now()}`).replace(/[^a-zA-Z0-9_-]/g, "_");
  await store.upsertEvent(body.userId, remoteId, {
    userId: body.userId,
    recipientEmail: body.recipientEmail,
    recipients: body.recipients,
    localEventId: body.localEventId ?? 0,
    remoteId,
    title: body.title,
    note: body.note || "",
    calendarType: body.calendarType === "LUNAR" ? "LUNAR" : "SOLAR",
    day: body.day,
    month: body.month,
    year: body.year,
    isLeapMonth: Boolean(body.isLeapMonth),
    repeatRule: body.repeatRule || "YEARLY",
    customRepeatDays: body.customRepeatDays ?? null,
    tag: body.tag || "ANNIVERSARY",
    eventType: body.eventType || "CUSTOM",
    remindOnDay: Boolean(body.remindOnDay),
    remind1DayBefore: Boolean(body.remind1DayBefore),
    remind1WeekBefore: Boolean(body.remind1WeekBefore),
    remind1MonthBefore: Boolean(body.remind1MonthBefore),
    isCanceled: Boolean(body.isCanceled),
    notifyHour: body.notifyHour ?? 8,
    notifyMinute: body.notifyMinute ?? 0,
    timeZoneId: body.timeZoneId || "Asia/Ho_Chi_Minh",
    language: body.language || "en"
  });

  res.status(200).json({ ok: true, remoteId, storeMode: isLocalFileStore ? "local" : "firestore" });
});

export const deleteEvent = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ ok: false, error: "Method not allowed" });
    return;
  }
  const { userId, remoteId } = req.body as { userId?: string; remoteId?: string };
  if (!userId || !remoteId) {
    res.status(400).json({ ok: false, error: "Missing userId or remoteId" });
    return;
  }
  await store.deleteEvent(userId, remoteId);
  res.status(200).json({ ok: true });
});

export const sendTestEmail = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ ok: false, error: "Method not allowed" });
    return;
  }
  const { userId, recipientEmail, language } = req.body as { userId?: string; recipientEmail?: string; language?: string };
  if (!recipientEmail || !isValidEmail(recipientEmail)) {
    res.status(400).json({ ok: false, error: "Invalid Gmail address" });
    return;
  }
  if (!(await enforceRateLimit(userId || recipientEmail, "sendTestEmail", 10))) {
    res.status(429).json({ ok: false, error: "Too many test emails" });
    return;
  }
  if (await store.isEmailUnsubscribed(hashEmail(recipientEmail))) {
    res.status(200).json({ ok: true, skippedUnsubscribed: true });
    return;
  }

  const lang = normalizeEmailLanguage(language);
  const badgeCopy = BADGE_COPY[lang];
  const now = new Date();
  const lunar = solarToLunar(now.getUTCDate(), now.getUTCMonth() + 1, now.getUTCFullYear());
  const unsubscribeUrl = await ensureUnsubscribeUrl(recipientEmail);
  const html = renderRetroSheetEmailHtml({
    title: lang === "vi" ? "Kiểm tra kết nối Mốc" : "Mốc Email Reminder Test",
    note:
      lang === "vi"
        ? "Lịch xé Mốc đã sẵn sàng gửi nhắc nhở ngày kỷ niệm tới hộp thư của bạn."
        : "Your Mốc tear-off calendar is connected and ready to deliver anniversary reminders.",
    dayNumber: now.getUTCDate(),
    monthYearLabel: `${now.getUTCMonth() + 1} / ${now.getUTCFullYear()}`,
    lunarLabel: `${badgeCopy.lunarPrefix} ${lunar.day}/${lunar.month}`,
    badgeText: badgeCopy.test,
    language: lang,
    unsubscribeUrl
  });

  try {
    await sendRetroEmail(recipientEmail, `[Mốc · ${badgeCopy.test}] ${lang === "vi" ? "Thử nghiệm tờ lịch" : "Tear-Off Sheet Test"}`, html);
    res.status(200).json({ ok: true });
  } catch (err) {
    res.status(503).json({ ok: false, error: err instanceof Error ? err.message : String(err) });
  }
});

export const triggerFallbackEmail = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ ok: false, error: "Method not allowed" });
    return;
  }
  const body = req.body as {
    userId?: string;
    recipientEmail?: string;
    language?: string;
    title?: string;
    note?: string;
    day?: number;
    month?: number;
    year?: number;
  };
  if (!body.userId || !body.recipientEmail || !isValidEmail(body.recipientEmail) || !body.title) {
    res.status(400).json({ ok: false, error: "Invalid fallback payload" });
    return;
  }
  if (!(await enforceRateLimit(body.userId, "fallbackEmail", 20))) {
    res.status(429).json({ ok: false, error: "Rate limit exceeded" });
    return;
  }
  if (await store.isEmailUnsubscribed(hashEmail(body.recipientEmail))) {
    res.status(200).json({ ok: true, skippedUnsubscribed: true });
    return;
  }

  const lang = normalizeEmailLanguage(body.language);
  const badgeCopy = BADGE_COPY[lang];
  const now = new Date();
  const td = body.day ?? now.getUTCDate();
  const tm = body.month ?? now.getUTCMonth() + 1;
  const ty = body.year ?? now.getUTCFullYear();
  const lunar = solarToLunar(td, tm, ty);
  const unsubscribeUrl = await ensureUnsubscribeUrl(body.recipientEmail);

  const html = renderRetroSheetEmailHtml({
    title: body.title,
    note: body.note || "",
    dayNumber: td,
    monthYearLabel: `${String(tm).padStart(2, "0")} / ${ty}`,
    lunarLabel: `${badgeCopy.lunarPrefix} ${lunar.day}/${lunar.month}`,
    badgeText: badgeCopy.fallback,
    language: lang,
    isFallback: true,
    unsubscribeUrl
  });

  try {
    await sendRetroEmail(body.recipientEmail, `[Mốc · ${badgeCopy.fallback}] ${body.title}`, html);
    res.status(200).json({ ok: true });
  } catch (err) {
    res.status(503).json({ ok: false, error: err instanceof Error ? err.message : String(err) });
  }
});

export const unsubscribe = onRequest(async (req, res) => {
  const token = String(req.query.token || req.body?.token || "").trim();
  if (!token || token.length < 16) {
    res.status(400).send("Invalid unsubscribe token.");
    return;
  }
  const emailHash = await store.consumeUnsubscribeToken(token);
  if (!emailHash) {
    res.status(404).send("Unsubscribe link expired or not found.");
    return;
  }
  await store.markEmailUnsubscribed(emailHash);
  res.status(200).send("<html><body style='background:#EFE2C6;font-family:monospace;padding:32px;color:#1E2A2B'><h2>Mốc</h2><p>You have been unsubscribed from future Mốc email reminders.</p></body></html>");
});

function occursOnSolarYmd(evt: SyncedEventDoc, y: number, m: number, d: number): boolean {
  if (evt.calendarType === "SOLAR") {
    if (evt.repeatRule === "NONE") return evt.year === y && evt.month === m && evt.day === d;
    if (evt.repeatRule === "MONTHLY") {
      const daysInMonth = new Date(Date.UTC(y, m, 0)).getUTCDate();
      return d === Math.min(evt.day, daysInMonth);
    }
    if (evt.repeatRule === "CUSTOM") {
      const step = Math.max(1, Number(evt.customRepeatDays || 1));
      const originMs = Date.UTC(evt.year, evt.month - 1, evt.day);
      const targetMs = Date.UTC(y, m - 1, d);
      if (targetMs < originMs) return false;
      const diffDays = Math.round((targetMs - originMs) / 86_400_000);
      return diffDays % step === 0;
    }
    const daysInMonth = new Date(Date.UTC(y, m, 0)).getUTCDate();
    return y >= evt.year && m === evt.month && d === Math.min(evt.day, daysInMonth);
  }
  const lunar = solarToLunar(d, m, y);
  if (evt.repeatRule === "NONE") {
    return lunar.year === evt.year && lunar.month === evt.month && lunar.day === evt.day && lunar.isLeapMonth === evt.isLeapMonth;
  }
  if (evt.repeatRule === "MONTHLY") {
    return lunar.day === evt.day;
  }
  return lunar.year >= evt.year && lunar.month === evt.month && lunar.day === evt.day;
}

async function runScheduledDispatch(): Promise<number> {
  const events = await store.listActiveEvents();
  let dispatched = 0;

  for (const evt of events) {
    const recipients = collectValidRecipients(evt);
    if (recipients.length === 0) continue;

    const tz = evt.timeZoneId || "Asia/Ho_Chi_Minh";
    const now = new Date();
    const parts = new Intl.DateTimeFormat("en-CA", {
      timeZone: tz,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      hour12: false
    }).formatToParts(now);

    const getNum = (t: string) => Number(parts.find((p) => p.type === t)?.value || "0");
    const curHour = getNum("hour");
    const curMinute = getNum("minute");
    const curMinutesTotal = curHour * 60 + curMinute;
    const targetMinutesTotal = (evt.notifyHour ?? 8) * 60 + (evt.notifyMinute ?? 0);

    if (curMinutesTotal < targetMinutesTotal || curMinutesTotal >= targetMinutesTotal + 15) {
      continue;
    }

    const baseDate = new Date(Date.UTC(getNum("year"), getNum("month") - 1, getNum("day")));
    const checks: Array<{ offset: number; enabled: boolean; badgeKey: "today" | "d1" | "w1" | "m1" }> = [
      { offset: 0, enabled: Boolean(evt.remindOnDay), badgeKey: "today" },
      { offset: 1, enabled: Boolean(evt.remind1DayBefore), badgeKey: "d1" },
      { offset: 7, enabled: Boolean(evt.remind1WeekBefore), badgeKey: "w1" },
      { offset: 30, enabled: Boolean(evt.remind1MonthBefore), badgeKey: "m1" }
    ];

    for (const check of checks) {
      if (!check.enabled) continue;
      const target = new Date(baseDate.getTime() + check.offset * 86_400_000);
      const ty = target.getUTCFullYear();
      const tm = target.getUTCMonth() + 1;
      const td = target.getUTCDate();

      if (!occursOnSolarYmd(evt, ty, tm, td)) continue;

      const targetIso = `${ty}-${String(tm).padStart(2, "0")}-${String(td).padStart(2, "0")}`;
      const lunar = solarToLunar(td, tm, ty);

      for (const rec of recipients) {
        if (await store.isEmailUnsubscribed(hashEmail(rec.email))) continue;
        const recHash = hashEmail(rec.email).slice(0, 12);
        const logId = `${evt.userId}_${evt.remoteId}_${targetIso}_${check.offset}_${recHash}`;
        if (!(await store.tryAcquireSentLog(logId, recHash))) continue;

        const badgeCopy = BADGE_COPY[rec.language];
        const badge = badgeCopy[check.badgeKey];
        const unsubscribeUrl = await ensureUnsubscribeUrl(rec.email);
        const html = renderRetroSheetEmailHtml({
          title: evt.title,
          note: evt.note || "",
          dayNumber: td,
          monthYearLabel: `${String(tm).padStart(2, "0")} / ${ty}`,
          lunarLabel: `${badgeCopy.lunarPrefix} ${lunar.day}/${lunar.month}`,
          badgeText: badge,
          language: rec.language,
          unsubscribeUrl
        });

        try {
          await sendRetroEmail(rec.email, `[Mốc · ${badge}] ${evt.title}`, html);
          dispatched++;
        } catch (err) {
          console.error("Scheduled email send failed:", err);
        }
      }
    }
  }
  return dispatched;
}

export const dispatchScheduledReminders = onSchedule("every 15 minutes", async () => {
  await runScheduledDispatch();
});

export const cleanupOldSentLogs = onSchedule("every 24 hours", async () => {
  await store.cleanupOldSentLogs(Date.now() - 30 * 86_400_000);
});

if (process.env.FUNCTIONS_EMULATOR === "true") {
  setInterval(() => {
    void runScheduledDispatch().catch((e) => console.error("Local dispatch tick error:", e));
  }, 60_000);
}
