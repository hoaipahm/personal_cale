export type EmailLanguage =
  | "vi"
  | "en"
  | "fr"
  | "zh-Hans"
  | "zh-Hant"
  | "ja"
  | "nl-BE"
  | "de";

export interface EmailSheetParams {
  title: string;
  note: string;
  dayNumber: number;
  monthYearLabel: string;
  lunarLabel: string;
  badgeText: string;
  language: string;
  isFallback?: boolean;
  unsubscribeUrl?: string;
}

export function normalizeEmailLanguage(raw?: string): EmailLanguage {
  const s = (raw || "en").trim();
  if (s === "vi") return "vi";
  if (s === "fr") return "fr";
  if (s === "ja") return "ja";
  if (s === "de") return "de";
  if (s.startsWith("nl")) return "nl-BE";
  if (s === "zh-Hant" || s === "zh-TW" || s === "zh-HK") return "zh-Hant";
  if (s.startsWith("zh")) return "zh-Hans";
  return "en";
}

interface EmailLocaleStrings {
  header: string;
  footer: string;
  fallbackNotice: string;
  unsubscribeLabel: string;
  htmlLang: string;
}

const LOCALE_TABLE: Record<EmailLanguage, EmailLocaleStrings> = {
  en: {
    header: "MỐC · CALENDAR REMINDER",
    footer: "Sent automatically by Mốc Tear-Off Calendar · Your personal milestone.",
    fallbackNotice: "Fallback reminder: your device notification was not dismissed.",
    unsubscribeLabel: "Unsubscribe from email reminders",
    htmlLang: "en"
  },
  vi: {
    header: "MỐC · NHẮC NHỞ TỜ LỊCH",
    footer: "Gửi tự động từ lịch xé Mốc · Tờ lịch kỷ niệm của bạn.",
    fallbackNotice: "Email dự phòng: thông báo trên điện thoại chưa được xác nhận.",
    unsubscribeLabel: "Hủy đăng ký nhận email nhắc nhở",
    htmlLang: "vi"
  },
  fr: {
    header: "MỐC · RAPPEL CALENDRIER",
    footer: "Envoyé automatiquement par le calendrier éphéméride Mốc.",
    fallbackNotice: "Rappel de secours : la notification n'a pas été acquittée sur l'appareil.",
    unsubscribeLabel: "Se désabonner des rappels par e-mail",
    htmlLang: "fr"
  },
  "zh-Hans": {
    header: "MỐC · 撕页日历提醒",
    footer: "由 Mốc 怀旧日历自动发送 · 记录您的重要纪念日。",
    fallbackNotice: "备用邮件提醒：手机端推送通知尚未被确认。",
    unsubscribeLabel: "退订邮件提醒",
    htmlLang: "zh-CN"
  },
  "zh-Hant": {
    header: "MỐC · 撕頁日曆提醒",
    footer: "由 Mốc 懷舊日曆自動發送 · 記錄您的重要紀念日。",
    fallbackNotice: "備用郵件提醒：手機端推播通知尚未被確認。",
    unsubscribeLabel: "退訂郵件提醒",
    htmlLang: "zh-TW"
  },
  ja: {
    header: "MỐC · 日めくりリマインダー",
    footer: "Mốc 日めくりカレンダーから自動送信されました。",
    fallbackNotice: "代替メール通知：端末側のプッシュ通知が未確認でした。",
    unsubscribeLabel: "メール通知を解除する",
    htmlLang: "ja"
  },
  "nl-BE": {
    header: "MỐC · KALENDERHERINNERING",
    footer: "Automatisch verzonden door de Mốc scheurkalender.",
    fallbackNotice: "Noodherinnering: je telefoonmelding werd nog niet bevestigd.",
    unsubscribeLabel: "Uitschrijven voor e-mailherinneringen",
    htmlLang: "nl-BE"
  },
  de: {
    header: "MỐC · KALENDER-ERINNERUNG",
    footer: "Automatisch gesendet vom Mốc Abreißkalender.",
    fallbackNotice: "Ersatz-Erinnerung: Die Push-Mitteilung wurde noch nicht bestätigt.",
    unsubscribeLabel: "E-Mail-Erinnerungen abbestellen",
    htmlLang: "de"
  }
};

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function sanitizeHttpsUrl(raw?: string): string | null {
  if (!raw) return null;
  const trimmed = raw.trim();
  if (!trimmed.startsWith("https://")) return null;
  return escapeHtml(trimmed);
}

/**
 * Generates a retro tear-off calendar printed sheet HTML email using
 * Paper Cream (#E8D5A3), Paper Stain (#CDB57A), Red-Orange Ink (#D8452B),
 * Dark Ink (#1E2A2B), and Teal Hanging Bar (#3E6B6C).
 */
export function renderRetroSheetEmailHtml(params: EmailSheetParams): string {
  const lang = normalizeEmailLanguage(params.language);
  const copy = LOCALE_TABLE[lang];
  const safeTitle = escapeHtml(params.title);
  const safeNote = escapeHtml(params.note);
  const safeMonthYear = escapeHtml(params.monthYearLabel);
  const safeLunar = escapeHtml(params.lunarLabel);
  const safeBadge = escapeHtml(params.badgeText);
  const safeUnsub = sanitizeHttpsUrl(params.unsubscribeUrl);

  return `<!DOCTYPE html>
<html lang="${copy.htmlLang}">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>${safeTitle}</title>
</head>
<body style="margin:0;padding:24px;background-color:#EFE2C6;font-family:'Courier New',Courier,monospace;color:#1E2A2B;">
  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:440px;margin:0 auto;">
    <tr>
      <td>
        <!-- Teal Metal Hanging Bar -->
        <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background-color:#3E6B6C;border:3px solid #1E2A2B;border-bottom:0;">
          <tr>
            <td style="padding:10px 24px;text-align:left;">
              <span style="display:inline-block;width:12px;height:12px;border-radius:50%;background-color:#EFE2C6;border:2px solid #1E2A2B;"></span>
            </td>
            <td style="padding:10px 0;text-align:center;font-weight:900;font-size:13px;letter-spacing:2px;color:#F7EEDA;">
              ${escapeHtml(copy.header)}
            </td>
            <td style="padding:10px 24px;text-align:right;">
              <span style="display:inline-block;width:12px;height:12px;border-radius:50%;background-color:#EFE2C6;border:2px solid #1E2A2B;"></span>
            </td>
          </tr>
        </table>

        <!-- Cream Paper Tear-Off Sheet -->
        <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background-color:#E8D5A3;border:3px solid #1E2A2B;box-shadow:6px 6px 0 #1E2A2B;">
          <tr>
            <td style="padding:18px 20px;border-bottom:2px dashed #1E2A2B;background-color:#D8452B;color:#F7EEDA;">
              <div style="display:inline-block;border:2px solid #F7EEDA;padding:3px 8px;font-size:11px;font-weight:900;letter-spacing:1.5px;margin-bottom:10px;">
                ${safeBadge}
              </div>
              <div style="font-family:Arial,Helvetica,sans-serif;font-size:22px;font-weight:900;line-height:1.25;">
                ${safeTitle}
              </div>
            </td>
          </tr>
          ${
            params.isFallback
              ? `<tr>
            <td style="padding:10px 20px;background-color:#D4A03A;border-bottom:2px solid #1E2A2B;font-family:Arial,Helvetica,sans-serif;font-size:12px;font-weight:800;color:#1E2A2B;">
              ${escapeHtml(copy.fallbackNotice)}
            </td>
          </tr>`
              : ""
          }
          <tr>
            <td style="padding:22px 20px;text-align:center;background-color:#E8D5A3;">
              <div style="font-size:12px;font-weight:700;letter-spacing:2px;color:#1E2A2B;margin-bottom:6px;">
                ${safeMonthYear}
              </div>
              <div style="font-family:Impact,'Arial Black',sans-serif;font-size:84px;line-height:1;font-weight:900;color:#1E2A2B;letter-spacing:-2px;margin:8px 0;">
                ${params.dayNumber}
              </div>
              <div style="display:inline-block;background-color:#CDB57A;border:2px solid #1E2A2B;padding:4px 10px;font-size:12px;font-weight:800;letter-spacing:1px;color:#1E2A2B;">
                ${safeLunar}
              </div>
            </td>
          </tr>
          ${
            safeNote
              ? `<tr>
            <td style="padding:14px 20px;border-top:2px dashed #1E2A2B;background-color:#F7EEDA;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:1.5;color:#1E2A2B;">
              ${safeNote}
            </td>
          </tr>`
              : ""
          }
          <tr>
            <td style="padding:12px 20px;border-top:2px solid #1E2A2B;background-color:#EFE2C6;font-size:11px;color:#465252;text-align:center;">
              <div>${escapeHtml(copy.footer)}</div>
              ${
                safeUnsub
                  ? `<div style="margin-top:8px;"><a href="${safeUnsub}" style="color:#3E6B6C;font-weight:700;text-decoration:underline;">${escapeHtml(copy.unsubscribeLabel)}</a></div>`
                  : ""
              }
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`;
}
