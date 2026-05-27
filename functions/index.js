const admin = require("firebase-admin");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const logger = require("firebase-functions/logger");
const nodemailer = require("nodemailer");
const crypto = require("crypto");

admin.initializeApp();

const db = admin.firestore();
const REGION = "asia-southeast1";
const NUNITO_HEAD = `
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Nunito:wght@700;800;900&display=swap" rel="stylesheet">
`;
const GUEST_FONT_FAMILY = "'Nunito', Arial, Helvetica, sans-serif";

const gmailUser = defineSecret("GMAIL_USER");
const gmailAppPassword = defineSecret("GMAIL_APP_PASSWORD");
const rsvpSecret = defineSecret("RSVP_SECRET");

function createTransport() {
  return nodemailer.createTransport({
    service: "gmail",
    auth: {
      user: gmailUser.value(),
      pass: gmailAppPassword.value(),
    },
  });
}

function buildFunctionsBaseUrl() {
  const projectId = process.env.GCLOUD_PROJECT || "evento-a370d";
  return `https://${REGION}-${projectId}.cloudfunctions.net`;
}

function createSignedToken(payload) {
  const encodedPayload = Buffer.from(JSON.stringify(payload)).toString("base64url");
  const signature = crypto.createHmac("sha256", rsvpSecret.value()).update(encodedPayload).digest("base64url");
  return `${encodedPayload}.${signature}`;
}

function verifySignedToken(token) {
  const [encodedPayload, signature] = String(token || "").split(".");
  if (!encodedPayload || !signature) {
    throw new Error("Invalid token.");
  }
  const expected = crypto.createHmac("sha256", rsvpSecret.value()).update(encodedPayload).digest("base64url");
  if (expected !== signature) {
    throw new Error("Invalid signature.");
  }
  return JSON.parse(Buffer.from(encodedPayload, "base64url").toString("utf8"));
}

function buildMapsUrl(lat, lng, fallbackUrl) {
  if (lat != null && lng != null) {
    return `https://www.google.com/maps?q=${lat},${lng}`;
  }
  return fallbackUrl || "";
}

function surveyQuestionsForEventType(eventType) {
  const normalized = String(eventType || "").toLowerCase();
  if (
    normalized.includes("academic") ||
    normalized.includes("education") ||
    normalized.includes("training") ||
    normalized.includes("curriculum") ||
    normalized.includes("orientation") ||
    normalized.includes("open day") ||
    normalized.includes("open class") ||
    normalized.includes("lecture") ||
    normalized.includes("seminar") ||
    normalized.includes("study tour") ||
    normalized.includes("graduation") ||
    normalized.includes("student showcase") ||
    normalized.includes("university fair") ||
    normalized.includes("admission")
  ) {
    return [
      { id: "overall", label: "Overall event" },
      { id: "venue", label: "Venue" },
      { id: "content", label: "Content quality" },
      { id: "speaker", label: "Speaker or facilitator" },
      { id: "materials", label: "Materials and resources" },
      { id: "punctuality", label: "On-time execution" },
      { id: "satisfaction", label: "Overall satisfaction" },
    ];
  }
  if (normalized.includes("conference") || normalized.includes("corporate")) {
    return [
      { id: "overall", label: "Overall event" },
      { id: "venue", label: "Venue" },
      { id: "service", label: "Service quality" },
      { id: "sound_light", label: "Sound and lighting" },
      { id: "punctuality", label: "On-time execution" },
      { id: "satisfaction", label: "Overall satisfaction" },
    ];
  }
  if (normalized.includes("wedding") || normalized.includes("birthday")) {
    return [
      { id: "overall", label: "Overall event" },
      { id: "venue", label: "Venue" },
      { id: "decor", label: "Decoration" },
      { id: "service", label: "Service quality" },
      { id: "food", label: "Food" },
      { id: "punctuality", label: "On-time execution" },
      { id: "satisfaction", label: "Overall satisfaction" },
    ];
  }
  return [
    { id: "overall", label: "Overall event" },
    { id: "venue", label: "Venue" },
    { id: "decor", label: "Decoration" },
    { id: "service", label: "Service quality" },
    { id: "sound_light", label: "Sound and lighting" },
    { id: "food", label: "Food" },
    { id: "punctuality", label: "On-time execution" },
    { id: "satisfaction", label: "Overall satisfaction" },
  ];
}

function escapeHtml(value) {
  return String(value || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function formatLocationLine(venueName, venueAddress) {
  return [venueName, venueAddress].filter(Boolean).join(" • ") || "To be confirmed";
}

function buildGuestPageShell({ eyebrow, title, body, content = "", accent = "#ef5d78" }) {
  return `
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1" />
        ${NUNITO_HEAD}
      </head>
      <body style="margin:0;font-family:${GUEST_FONT_FAMILY};background:linear-gradient(180deg,#fff9fb 0%,#f8eef2 100%);color:#2c2126">
        <div style="max-width:720px;margin:0 auto;padding:32px 20px 48px">
          <div style="background:#ffffff;border-radius:28px;padding:32px;box-shadow:0 20px 60px rgba(185,43,86,0.10)">
            <p style="margin:0 0 10px;color:${accent};font-size:12px;font-weight:800;letter-spacing:1.2px;text-transform:uppercase">${escapeHtml(eyebrow)}</p>
            <h1 style="margin:0 0 12px;font-size:34px;line-height:1.15;color:#23181d">${escapeHtml(title)}</h1>
            <p style="margin:0 0 24px;font-size:16px;line-height:1.7;color:#5f4a53">${escapeHtml(body)}</p>
            ${content}
          </div>
        </div>
      </body>
    </html>
  `.trim();
}

function parseFormBody(req) {
  if (req.body && typeof req.body === "object" && !Buffer.isBuffer(req.body)) {
    return req.body;
  }
  const raw = Buffer.isBuffer(req.body) ? req.body.toString("utf8") : String(req.body || "");
  return Object.fromEntries(new URLSearchParams(raw));
}

function buildInvitationHtml({
  eventTitle,
  guestName,
  invitationMessage,
  dateLabel,
  timeLabel,
  venueName,
  venueAddress,
  googleMapsUrl,
  acceptUrl,
  denyUrl,
}) {
  return `
    <div style="font-family:${GUEST_FONT_FAMILY};background:#faf7f8;padding:24px;color:#2c2126">
      <div style="max-width:620px;margin:0 auto;background:#ffffff;border-radius:28px;padding:32px;box-shadow:0 20px 60px rgba(185,43,86,0.08)">
        <p style="margin:0 0 8px;color:#b92b56;font-size:12px;font-weight:700;letter-spacing:1px;text-transform:uppercase">EVENTO INVITATION</p>
        <h1 style="margin:0 0 16px;font-size:28px;line-height:1.25">${escapeHtml(eventTitle)}</h1>
        <p style="margin:0 0 16px;font-size:16px">Hello ${escapeHtml(guestName || "Guest")},</p>
        <p style="margin:0 0 24px;font-size:15px;line-height:1.7">${escapeHtml(invitationMessage || "You are invited to join this event. Please review the details below and let us know if you can attend.")}</p>
        <div style="background:#fff5f7;border-radius:22px;padding:20px;margin-bottom:24px">
          <p style="margin:0 0 8px"><strong>Time:</strong> ${escapeHtml(dateLabel)} • ${escapeHtml(timeLabel)}</p>
          <p style="margin:0 0 10px"><strong>Venue:</strong> ${escapeHtml(formatLocationLine(venueName, venueAddress))}</p>
          ${googleMapsUrl ? `<p style="margin:0"><a href="${googleMapsUrl}" style="color:#b92b56;text-decoration:none;font-weight:700">Open in Google Maps</a></p>` : ""}
        </div>
        <div style="display:flex;gap:12px;flex-wrap:wrap">
          <a href="${acceptUrl}" style="display:inline-block;background:#ef5d78;color:#ffffff;padding:14px 22px;border-radius:999px;text-decoration:none;font-weight:700">Accept</a>
          <a href="${denyUrl}" style="display:inline-block;background:#f2e5e8;color:#7d4a5a;padding:14px 22px;border-radius:999px;text-decoration:none;font-weight:700">Deny</a>
        </div>
      </div>
    </div>
  `.trim();
}

function buildFeedbackEmailHtml({ eventTitle, guestName, surveyUrl }) {
  return `
    <div style="font-family:${GUEST_FONT_FAMILY};background:#faf7f8;padding:24px;color:#2c2126">
      <div style="max-width:620px;margin:0 auto;background:#ffffff;border-radius:24px;padding:28px;box-shadow:0 8px 24px rgba(185,43,86,0.08)">
        <p style="margin:0 0 8px;color:#b92b56;font-size:12px;font-weight:700;letter-spacing:1px;text-transform:uppercase">EVENTO FEEDBACK</p>
        <h1 style="margin:0 0 16px;font-size:28px;line-height:1.25">${escapeHtml(eventTitle)}</h1>
        <p style="margin:0 0 16px;font-size:16px">Hello ${escapeHtml(guestName || "Guest")},</p>
        <p style="margin:0 0 24px;font-size:15px;line-height:1.7">Thank you for attending. Please share your feedback anonymously so the organizer can improve future events.</p>
        <a href="${surveyUrl}" style="display:inline-block;background:#ef5d78;color:#ffffff;padding:14px 22px;border-radius:999px;text-decoration:none;font-weight:700">Open anonymous survey</a>
      </div>
    </div>
  `.trim();
}

function defaultRsvpFollowupMessage(decision, eventTitle) {
  if (decision === "accept") {
    return `Thank you for confirming your attendance for ${eventTitle}. We are excited to welcome you and look forward to sharing this event with you.`;
  }
  return `Thank you for letting us know about ${eventTitle}. We are sorry you cannot join us this time, and we hope to see you at another Evento gathering soon.`;
}

function buildRsvpFollowupHtml({ eventTitle, guestName, decision, customMessage }) {
  const accepted = decision === "accept";
  const message = customMessage || defaultRsvpFollowupMessage(decision, eventTitle);
  return `
    <div style="font-family:${GUEST_FONT_FAMILY};background:#faf7f8;padding:24px;color:#2c2126">
      <div style="max-width:620px;margin:0 auto;background:#ffffff;border-radius:24px;padding:28px;box-shadow:0 8px 24px rgba(185,43,86,0.08)">
        <p style="margin:0 0 8px;color:#b92b56;font-size:12px;font-weight:700;letter-spacing:1px;text-transform:uppercase">EVENTO RSVP</p>
        <h1 style="margin:0 0 16px;font-size:28px;line-height:1.25">${escapeHtml(eventTitle)}</h1>
        <p style="margin:0 0 16px;font-size:16px">Hello ${escapeHtml(guestName || "Guest")},</p>
        <p style="margin:0 0 18px;font-size:15px;line-height:1.7">${escapeHtml(message)}</p>
        <div style="display:inline-flex;align-items:center;gap:8px;padding:12px 16px;border-radius:999px;background:${accepted ? "#fff1f5" : "#f6eef2"};color:${accepted ? "#b92b56" : "#7d4a5a"};font-weight:800">
          ${accepted ? "Accepted" : "Denied"}
        </div>
      </div>
    </div>
  `.trim();
}

function buildRsvpResultHtml({ eventTitle, decision, message, isError = false }) {
  const accepted = decision === "accept";
  const accent = isError ? "#b42318" : accepted ? "#ef5d78" : "#8a5a6d";
  const title = isError
    ? "Unable to update RSVP"
    : accepted
      ? "RSVP recorded"
      : "Response recorded";
  const body = isError
    ? message
    : accepted
      ? `Thanks for confirming your attendance for ${eventTitle}. We have emailed your confirmation and updated the organizer right away.`
      : `We recorded that you can't attend ${eventTitle}. We have emailed your confirmation and updated the organizer right away.`;
  return buildGuestPageShell({
    eyebrow: isError ? "EVENTO STATUS" : accepted ? "RSVP ACCEPTED" : "RSVP DECLINED",
    title,
    body: isError ? `Event: ${eventTitle}` : `You can close this tab now.`,
    content: `
      <div style="background:${isError ? "#fff3f2" : "#fff5f7"};border-radius:22px;padding:20px;margin-bottom:16px">
        <p style="margin:0 0 12px;font-size:14px;font-weight:800;letter-spacing:0.4px;color:${accent};text-transform:uppercase">Event</p>
        <p style="margin:0 0 14px;font-size:20px;line-height:1.35;color:#24181d;font-weight:800">${escapeHtml(eventTitle)}</p>
        <p style="margin:0;font-size:15px;line-height:1.7;color:#4b3941">${escapeHtml(body)}</p>
      </div>
      ${isError ? "" : `<div style="display:inline-flex;align-items:center;gap:8px;padding:12px 16px;border-radius:999px;background:${accepted ? "#fff1f5" : "#f6eef2"};color:${accepted ? "#b92b56" : "#7d4a5a"};font-weight:800">${accepted ? "Accepted" : "Denied"}</div>`}
    `,
    accent,
  });
}

function buildFeedbackSubmittedHtml({ eventTitle, message, isError = false }) {
  return buildGuestPageShell({
    eyebrow: isError ? "EVENTO ERROR" : "EVENTO FEEDBACK",
    title: isError ? "Unable to submit feedback" : "Thank you for your feedback",
    body: isError
      ? message
      : `Your anonymous response for ${eventTitle} has been saved successfully.`,
    content: isError
      ? ""
      : `<div style="background:#fff5f7;border-radius:22px;padding:20px"><p style="margin:0;font-size:15px;line-height:1.7;color:#4b3941">Your answers stay anonymous and will be shown to the organizer only as aggregated results.</p></div>`,
    accent: isError ? "#b42318" : "#ef5d78",
  });
}

function buildFeedbackFormHtml({ eventTitle, token, questions, errorMessage }) {
  const questionHtml = questions
    .map(
      (question) => `
        <div style="padding:18px;background:#fff7f9;border:1px solid #f3d6df;border-radius:22px;margin-bottom:14px">
          <p style="margin:0 0 12px;font-weight:800;font-size:18px;color:#2a1e24">${escapeHtml(question.label)}</p>
          <div style="display:flex;gap:10px;flex-wrap:wrap">
            ${[1, 2, 3, 4, 5]
              .map(
                (value) => `
                  <label style="display:flex;align-items:center;gap:6px;padding:10px 14px;border-radius:999px;background:#ffffff;border:1px solid #f1d4de;font-weight:700;color:#694b58">
                    <input type="radio" name="q_${escapeHtml(question.id)}" value="${value}" required />
                    <span>${value}★</span>
                  </label>
                `,
              )
              .join("")}
          </div>
        </div>
      `,
    )
    .join("");

  return `
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1" />
        ${NUNITO_HEAD}
      </head>
      <body style="font-family:${GUEST_FONT_FAMILY};background:#faf7f8;padding:24px;color:#2c2126">
        <div style="max-width:700px;margin:0 auto;background:#ffffff;border-radius:28px;padding:32px;box-shadow:0 20px 60px rgba(185,43,86,0.08)">
          <p style="margin:0 0 10px;color:#b92b56;font-size:12px;font-weight:800;letter-spacing:1.2px;text-transform:uppercase">EVENTO FEEDBACK</p>
          <h2 style="margin:0 0 12px;font-size:34px;line-height:1.15">${escapeHtml(eventTitle)}</h2>
          <p style="margin:0 0 22px;font-size:16px;line-height:1.7;color:#5f4a53">Please rate the event anonymously. Each category uses a 1 to 5 star scale.</p>
          ${errorMessage ? `<p style="color:#b42318;font-weight:700;margin:0 0 18px">${escapeHtml(errorMessage)}</p>` : ""}
          <form method="POST">
            <input type="hidden" name="token" value="${escapeHtml(token)}" />
            ${questionHtml}
            <button type="submit" style="background:#ef5d78;color:#fff;border:none;border-radius:999px;padding:15px 24px;font-weight:800;cursor:pointer;box-shadow:0 12px 24px rgba(239,93,120,0.25)">Submit anonymous feedback</button>
          </form>
        </div>
      </body>
    </html>
  `.trim();
}

exports.processInvitationDispatch = onDocumentCreated(
  {
    document: "users/{userId}/invitationDispatches/{dispatchId}",
    region: REGION,
    secrets: [gmailUser, gmailAppPassword, rsvpSecret],
  },
  async (event) => {
    const snapshot = event.data;
    if (!snapshot) return;

    const dispatch = snapshot.data();
    if (!dispatch || dispatch.status !== "queued") return;

    const { userId, dispatchId } = event.params;
    const dispatchRef = snapshot.ref;
    const channels = Array.isArray(dispatch.channels) ? dispatch.channels.map((item) => String(item).toLowerCase()) : [];
    const sendGmail = channels.includes("gmail") || channels.includes("email");
    const isReminder = Boolean(dispatch.isReminder) || channels.includes("reminder");

    try {
      const eventRef = db.doc(`users/${userId}/events/${dispatch.eventId}`);
      const eventSnapshot = await eventRef.get();
      if (!eventSnapshot.exists) {
        await dispatchRef.set({ status: "failed", error: "Event not found.", updatedAt: Date.now() }, { merge: true });
        return;
      }

      const eventData = eventSnapshot.data() || {};
      const guests = Array.isArray(eventData.guests) ? eventData.guests : [];
      const selectedGuests = guests.filter((guest) => Array.isArray(dispatch.guestIds) && dispatch.guestIds.includes(guest.id));
      const transport = sendGmail ? createTransport() : null;
      const googleMapsUrl = buildMapsUrl(
        eventData.location?.latitude,
        eventData.location?.longitude,
        dispatch.googleMapsUrl || eventData.location?.googleMapsUrl,
      );
      const baseUrl = buildFunctionsBaseUrl();
      const deliveries = [];

      for (const guest of selectedGuests) {
        if (!guest?.email || !sendGmail) {
          deliveries.push({
            guestId: guest?.id || "",
            guestName: guest?.name || "",
            delivered: false,
            reason: sendGmail ? "missing_email" : "channel_not_supported",
          });
          continue;
        }

        const token = createSignedToken({ type: "rsvp", userId, eventId: dispatch.eventId, guestId: guest.id, dispatchId });
        const acceptUrl = `${baseUrl}/rsvpResponse?token=${encodeURIComponent(token)}&decision=accept`;
        const denyUrl = `${baseUrl}/rsvpResponse?token=${encodeURIComponent(token)}&decision=deny`;
        const invitationMessage = dispatch.invitationMessage || eventData.invitation?.message || "";
        const reminderLead = dispatch.timeRemainingLabel
          ? `Reminder: ${dispatch.timeRemainingLabel}.`
          : "Reminder: the event is coming up soon.";

        await transport.sendMail({
          from: `Evento <${gmailUser.value()}>`,
          to: guest.email,
          subject: isReminder
            ? `[Evento] Reminder for ${dispatch.eventTitle || eventData.title || "your event"}`
            : `[Evento] ${dispatch.eventTitle || eventData.title || "Event invitation"}`,
          html: buildInvitationHtml({
            eventTitle: dispatch.eventTitle || eventData.title || "Evento Event",
            guestName: guest.name,
            invitationMessage: isReminder && invitationMessage
              ? `${reminderLead}\n\n${invitationMessage}`
              : (isReminder ? reminderLead : invitationMessage),
            dateLabel: dispatch.dateLabel || eventData.dateLabel || "TBD",
            timeLabel: dispatch.timeLabel || eventData.timeLabel || "TBD",
            venueName: dispatch.venueName || eventData.location?.name,
            venueAddress: dispatch.venueAddress || eventData.location?.address,
            googleMapsUrl,
            acceptUrl,
            denyUrl,
          }),
          text: [
            dispatch.invitationMessage || eventData.invitation?.message || "You are invited to join this event.",
            `Event: ${dispatch.eventTitle || eventData.title || "Evento Event"}`,
            `Date: ${dispatch.dateLabel || eventData.dateLabel || "TBD"}`,
            `Time: ${dispatch.dateLabel || eventData.dateLabel || "TBD"} • ${dispatch.timeLabel || eventData.timeLabel || "TBD"}`,
            `Venue: ${formatLocationLine(dispatch.venueName || eventData.location?.name, dispatch.venueAddress || eventData.location?.address)}`,
            googleMapsUrl ? `Google Maps: ${googleMapsUrl}` : "",
            `Accept: ${acceptUrl}`,
            `Deny: ${denyUrl}`,
          ].filter(Boolean).join("\n"),
        });

        deliveries.push({ guestId: guest.id, guestName: guest.name || "", email: guest.email, delivered: true });
      }

      await dispatchRef.set(
        {
          status: deliveries.some((item) => item.delivered) ? "sent" : "failed",
          deliveries,
          googleMapsUrl,
          updatedAt: Date.now(),
        },
        { merge: true },
      );

      await db.doc(`users/${userId}/notifications/invite-${dispatchId}`).set({
        id: `invite-${dispatchId}`,
        title: "Invitation dispatch completed",
        body: `Processed ${deliveries.length} invitation(s) for ${dispatch.eventTitle || eventData.title || "your event"}.`,
        timeLabel: "Just now",
        read: false,
        updatedAt: Date.now(),
      });
    } catch (error) {
      logger.error("Failed to process invitation dispatch", error);
      await db.doc(`users/${userId}/notifications/invite-failed-${dispatchId}`).set({
        id: `invite-failed-${dispatchId}`,
        title: "Invitation dispatch failed",
        body: error instanceof Error ? error.message : "Unknown invitation delivery error.",
        timeLabel: "Just now",
        read: false,
        updatedAt: Date.now(),
      });
      await dispatchRef.set(
        {
          status: "failed",
          error: error instanceof Error ? error.message : "Unknown error",
          updatedAt: Date.now(),
        },
        { merge: true },
      );
    }
  },
);

exports.processFeedbackDispatch = onDocumentCreated(
  {
    document: "users/{userId}/feedbackDispatches/{dispatchId}",
    region: REGION,
    secrets: [gmailUser, gmailAppPassword, rsvpSecret],
  },
  async (event) => {
    const snapshot = event.data;
    if (!snapshot) return;

    const dispatch = snapshot.data();
    if (!dispatch || dispatch.status !== "queued") return;

    const { userId, dispatchId } = event.params;
    const dispatchRef = snapshot.ref;

    try {
      const eventRef = db.doc(`users/${userId}/events/${dispatch.eventId}`);
      const eventSnapshot = await eventRef.get();
      if (!eventSnapshot.exists) {
        await dispatchRef.set({ status: "failed", error: "Event not found.", updatedAt: Date.now() }, { merge: true });
        return;
      }

      const eventData = eventSnapshot.data() || {};
      const guests = Array.isArray(eventData.guests) ? eventData.guests : [];
      const selectedGuests = guests.filter((guest) => Array.isArray(dispatch.guestIds) && dispatch.guestIds.includes(guest.id));
      const transport = createTransport();
      const baseUrl = buildFunctionsBaseUrl();
      const deliveries = [];

      for (const guest of selectedGuests) {
        if (!guest?.email) {
          deliveries.push({ guestId: guest?.id || "", delivered: false, reason: "missing_email" });
          continue;
        }

        const token = createSignedToken({ type: "feedback", userId, eventId: dispatch.eventId, guestId: guest.id, dispatchId });
        const surveyUrl = `${baseUrl}/feedbackResponse?token=${encodeURIComponent(token)}`;

        await transport.sendMail({
          from: `Evento <${gmailUser.value()}>`,
          to: guest.email,
          subject: `[Evento] Anonymous feedback for ${dispatch.eventTitle || eventData.title || "your event"}`,
          html: buildFeedbackEmailHtml({
            eventTitle: dispatch.eventTitle || eventData.title || "Evento Event",
            guestName: guest.name,
            surveyUrl,
          }),
          text: [
            `Please share anonymous feedback for ${dispatch.eventTitle || eventData.title || "your event"}.`,
            `Survey link: ${surveyUrl}`,
          ].join("\n"),
        });

        deliveries.push({ guestId: guest.id, guestName: guest.name || "", email: guest.email, delivered: true });
      }

      await dispatchRef.set(
        {
          status: deliveries.some((item) => item.delivered) ? "sent" : "failed",
          deliveries,
          updatedAt: Date.now(),
        },
        { merge: true },
      );
      await db.doc(`users/${userId}/notifications/feedback-${dispatchId}`).set({
        id: `feedback-${dispatchId}`,
        title: "Feedback survey dispatch completed",
        body: `Processed ${deliveries.length} feedback invitation(s) for ${dispatch.eventTitle || eventData.title || "your event"}.`,
        timeLabel: "Just now",
        read: false,
        updatedAt: Date.now(),
      });
    } catch (error) {
      logger.error("Failed to process feedback dispatch", error);
      await db.doc(`users/${userId}/notifications/feedback-failed-${dispatchId}`).set({
        id: `feedback-failed-${dispatchId}`,
        title: "Feedback survey dispatch failed",
        body: error instanceof Error ? error.message : "Unknown feedback delivery error.",
        timeLabel: "Just now",
        read: false,
        updatedAt: Date.now(),
      });
      await dispatchRef.set(
        {
          status: "failed",
          error: error instanceof Error ? error.message : "Unknown error",
          updatedAt: Date.now(),
        },
        { merge: true },
      );
    }
  },
);

exports.rsvpResponse = onRequest(
  {
    region: REGION,
    secrets: [rsvpSecret, gmailUser, gmailAppPassword],
  },
  async (req, res) => {
    try {
      const token = String(req.query.token || "");
      const decision = String(req.query.decision || "").toLowerCase();
      if (!["accept", "deny"].includes(decision)) {
        res.status(400).send("Invalid decision.");
        return;
      }

      const payload = verifySignedToken(token);
      if (payload.type !== "rsvp") {
        throw new Error("Invalid RSVP token.");
      }

      const { userId, eventId, guestId } = payload;
      const eventRef = db.doc(`users/${userId}/events/${eventId}`);
      let eventData = {};
      let targetGuest = null;

      await db.runTransaction(async (transaction) => {
        const eventSnapshot = await transaction.get(eventRef);
        if (!eventSnapshot.exists) throw new Error("Event not found.");
        eventData = eventSnapshot.data() || {};
        const guests = Array.isArray(eventData.guests) ? eventData.guests : [];
        const updatedGuests = guests.map((guest) =>
          guest.id === guestId
            ? { ...guest, status: decision === "accept" ? "Accepted" : "Denied" }
            : guest,
        );
        transaction.set(eventRef, { guests: updatedGuests, updatedAt: Date.now() }, { merge: true });

        targetGuest = guests.find((guest) => guest.id === guestId) || null;
        const notificationRef = db.doc(`users/${userId}/notifications/rsvp-${guestId}-${Date.now()}`);
        transaction.set(notificationRef, {
          id: notificationRef.id,
          title: decision === "accept" ? "Guest accepted" : "Guest declined",
          body: `${targetGuest?.name || "A guest"} ${decision === "accept" ? "accepted" : "declined"} ${eventData.title || "your event"}.`,
          timeLabel: "Just now",
          read: false,
          updatedAt: Date.now(),
        });
      });

      if (targetGuest?.email) {
        const invitationSettings = eventData.invitation || {};
        const customMessage = decision === "accept"
          ? invitationSettings.acceptMessage || invitationSettings.acceptReplyMessage || ""
          : invitationSettings.denyMessage || invitationSettings.declineReplyMessage || "";
        const transport = createTransport();
        await transport.sendMail({
          from: `Evento <${gmailUser.value()}>`,
          to: targetGuest.email,
          subject: decision === "accept"
            ? `[Evento] RSVP confirmed for ${eventData.title || "your event"}`
            : `[Evento] RSVP updated for ${eventData.title || "your event"}`,
          html: buildRsvpFollowupHtml({
            eventTitle: eventData.title || "your event",
            guestName: targetGuest.name,
            decision,
            customMessage,
          }),
          text: [
            `Event: ${eventData.title || "your event"}`,
            customMessage || defaultRsvpFollowupMessage(decision, eventData.title || "your event"),
            `Status: ${decision === "accept" ? "Accepted" : "Denied"}`,
          ].join("\n"),
        });
      }

      res.status(200).send(
        buildRsvpResultHtml({
          eventTitle: eventData.title || "your event",
          decision,
        }),
      );
    } catch (error) {
      logger.error("Failed to process RSVP response", error);
      res.status(400).send(
        buildRsvpResultHtml({
          eventTitle: "your event",
          decision: "error",
          message: error instanceof Error ? error.message : "Unknown error",
          isError: true,
        }),
      );
    }
  },
);

exports.feedbackResponse = onRequest(
  {
    region: REGION,
    secrets: [rsvpSecret],
  },
  async (req, res) => {
    try {
      const token = String(req.method === "POST" ? parseFormBody(req).token || "" : req.query.token || "");
      const payload = verifySignedToken(token);
      if (payload.type !== "feedback") {
        throw new Error("Invalid feedback token.");
      }

      const { userId, eventId, guestId } = payload;
      const eventRef = db.doc(`users/${userId}/events/${eventId}`);
      const eventSnapshot = await eventRef.get();
      if (!eventSnapshot.exists) {
        res.status(404).send("Event not found.");
        return;
      }

      const eventData = eventSnapshot.data() || {};
      const questions = surveyQuestionsForEventType(eventData.type);

      if (req.method === "GET") {
        res.status(200).send(buildFeedbackFormHtml({ eventTitle: eventData.title || "Evento Event", token, questions }));
        return;
      }

      const form = parseFormBody(req);
      const scores = questions.map((question) => ({
        questionId: question.id,
        label: question.label,
        average: Number(form[`q_${question.id}`] || 0),
      }));

      if (scores.some((item) => !item.average || item.average < 1 || item.average > 5)) {
        res.status(400).send(buildFeedbackFormHtml({
          eventTitle: eventData.title || "Evento Event",
          token,
          questions,
          errorMessage: "Please rate every criterion from 1 to 5.",
        }));
        return;
      }

      const receiptId = crypto
        .createHash("sha256")
        .update(`${userId}:${eventId}:${guestId}:${rsvpSecret.value()}`)
        .digest("hex");
      const receiptRef = db.doc(`users/${userId}/events/${eventId}/feedbackReceipts/${receiptId}`);

      await db.runTransaction(async (transaction) => {
        const receiptSnapshot = await transaction.get(receiptRef);
        if (receiptSnapshot.exists) {
          throw new Error("Feedback already submitted.");
        }

        const latestEventSnapshot = await transaction.get(eventRef);
        if (!latestEventSnapshot.exists) throw new Error("Event not found.");
        const latestEventData = latestEventSnapshot.data() || {};
        const existingResponses = Array.isArray(latestEventData.feedbackResponses) ? latestEventData.feedbackResponses : [];
        const anonymousIndex = existingResponses.length + 1;
        const overallAverage = scores.reduce((sum, item) => sum + item.average, 0) / scores.length;
        const anonymousResponse = {
          id: `anonymous-${anonymousIndex}`,
          submittedAtLabel: new Date().toLocaleString("en-GB", { timeZone: "Asia/Saigon" }),
          overallAverage: Number(overallAverage.toFixed(2)),
          answers: scores,
        };
        const nextResponses = [...existingResponses, anonymousResponse];

        const metricMap = new Map();
        nextResponses.forEach((response) => {
          const answers = Array.isArray(response.answers) ? response.answers : [];
          answers.forEach((answer) => {
            const current = metricMap.get(answer.questionId) || { label: answer.label, total: 0, count: 0 };
            metricMap.set(answer.questionId, {
              label: answer.label,
              total: current.total + Number(answer.average || 0),
              count: current.count + 1,
            });
          });
        });

        const aggregatedMetrics = Array.from(metricMap.entries()).map(([questionId, value]) => ({
          questionId,
          label: value.label,
          average: Number((value.total / value.count).toFixed(2)),
        }));

        transaction.set(
          eventRef,
          {
            feedbackResponses: nextResponses,
            feedbackMetrics: aggregatedMetrics,
            updatedAt: Date.now(),
          },
          { merge: true },
        );
        transaction.set(receiptRef, { submittedAt: Date.now() });
      });

      await db.doc(`users/${userId}/notifications/feedback-response-${Date.now()}`).set({
        id: `feedback-response-${Date.now()}`,
        title: "Anonymous feedback received",
        body: `New anonymous feedback was submitted for ${eventData.title || "your event"}.`,
        timeLabel: "Just now",
        read: false,
        updatedAt: Date.now(),
      });

      res.status(200).send(
        buildFeedbackSubmittedHtml({
          eventTitle: eventData.title || "your event",
        }),
      );
    } catch (error) {
      logger.error("Failed to submit feedback response", error);
      res.status(400).send(
        buildFeedbackSubmittedHtml({
          eventTitle: "your event",
          message: error instanceof Error ? error.message : "Unknown error",
          isError: true,
        }),
      );
    }
  },
);
