"use strict";
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { setGlobalOptions, logger } = require("firebase-functions/v2");
const admin = require("firebase-admin");
const { build, requestBody, parse, InvalidInput } = require("./prompts");

admin.initializeApp();
setGlobalOptions({ region: "asia-southeast1", maxInstances: 10 });

// Đặt bằng: firebase functions:secrets:set GEMINI_API_KEY  (key không bao giờ nằm trong app)
const GEMINI_API_KEY = defineSecret("GEMINI_API_KEY");
const MODELS = ["gemini-flash-lite-latest", "gemini-flash-latest"];
const RETRY = new Set([404, 429, 500, 503]);
const EMULATOR = process.env.FUNCTIONS_EMULATOR === "true";
const RATE = { windowMs: 10 * 60 * 1000, max: 60 };

/** Giới hạn tần suất theo người dùng (đã đăng nhập) hoặc theo IP. */
async function rateLimit(key) {
  const ref = admin.firestore().collection("rateLimits").doc(key.replace(/[^A-Za-z0-9_.:-]/g, "_").slice(0, 120));
  const now = Date.now();
  return admin.firestore().runTransaction(async (tx) => {
    const d = (await tx.get(ref)).data();
    const fresh = !d || now - d.start > RATE.windowMs;
    const count = fresh ? 1 : d.count + 1;
    tx.set(ref, { start: fresh ? now : d.start, count, expireAt: new Date(now + RATE.windowMs) });
    return count <= RATE.max;
  });
}

async function callGemini(body, key) {
  if (EMULATOR && !key) { // emulator không có key thật: trả lời giả cố định để test luồng app
    return { candidates: [{ content: { parts: [{ text: body.generationConfig.responseSchema
      ? JSON.stringify(body.generationConfig.responseSchema.items.enum.slice(0, 2)) : "Câu thử nghiệm từ emulator." }] } }] };
  }
  let last;
  for (const model of MODELS) {
    const res = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`, {
      method: "POST",
      headers: { "content-type": "application/json", "x-goog-api-key": key },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(12000),
    });
    if (res.ok) return res.json();
    last = res.status;
    if (!RETRY.has(res.status)) break;
  }
  throw new HttpsError("unavailable", `AI tạm thời không phản hồi (${last})`);
}

exports.aiTask = onCall(
  { secrets: [GEMINI_API_KEY], enforceAppCheck: !EMULATOR, timeoutSeconds: 30, memory: "256MiB" },
  async (req) => {
    const { task, ...data } = req.data || {};
    let built;
    try {
      built = build(task, data);
    } catch (e) {
      if (e instanceof InvalidInput) throw new HttpsError("invalid-argument", e.message);
      throw e;
    }
    const who = req.auth?.uid ? `u:${req.auth.uid}` : `ip:${req.rawRequest?.ip || "unknown"}`;
    if (!(await rateLimit(who))) throw new HttpsError("resource-exhausted", "Bạn dùng AI quá nhiều, thử lại sau ít phút");
    const raw = await callGemini(requestBody(built), EMULATOR ? process.env.GEMINI_API_KEY || "" : GEMINI_API_KEY.value());
    try {
      return parse(built, raw, data.vocabulary || []);
    } catch (e) {
      logger.warn("AI parse", e.message);
      throw new HttpsError("internal", "Phản hồi AI không hợp lệ");
    }
  },
);

/** Xóa toàn bộ dữ liệu người dùng rồi xóa tài khoản (Google Play bắt buộc với app có tạo tài khoản). */
exports.deleteAccount = onCall({ enforceAppCheck: !EMULATOR }, async (req) => {
  const uid = req.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Cần đăng nhập");
  await admin.firestore().recursiveDelete(admin.firestore().collection("users").doc(uid));
  await admin.auth().deleteUser(uid);
  logger.info("Đã xóa tài khoản", { uid });
  return { ok: true };
});
