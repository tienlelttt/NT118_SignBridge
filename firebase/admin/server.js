"use strict";
// Website quản trị SignBridge. Chạy bằng quyền Admin SDK (bỏ qua firestore.rules) nên chỉ nghe 127.0.0.1.
const fs = require("node:fs");
const path = require("node:path");
const http = require("node:http");
const crypto = require("node:crypto");
const admin = require("firebase-admin");
const views = require("./views");
const { RANGES, dayKey } = require("./stats");
const { EXPORTS } = require("./export");

// Dùng lại font của app; thiếu file thì trình duyệt tự dùng font hệ thống.
const FONTS = Object.fromEntries(["regular", "medium", "semibold"].flatMap((weight) => {
  const file = path.join(__dirname, `../../SignBridge/app/src/main/res/font/be_vietnam_pro_${weight}.ttf`);
  return fs.existsSync(file) ? [[`/font/${weight}`, fs.readFileSync(file)]] : [];
}));

// Tên bài trong lộ trình đọc thẳng từ app; thiếu file thì trang hiện mã bài.
function lessonNames() {
  const file = path.join(__dirname, "../../SignBridge/app/src/main/java/com/signbridge/data/Course.java");
  if (!fs.existsSync(file)) return new Map();
  const found = fs.readFileSync(file, "utf8").matchAll(/new Lesson\("(\d+-\d+)", "([^"]+)"/g);
  return new Map([...found].flatMap(([, id, title]) => [[id, title], [`${id.split("-")[0]}-test`, `Kiểm tra cấp ${id.split("-")[0]}`]])
    .sort(([a], [b]) => a.localeCompare(b, "en", { numeric: true })));
}

/** versionCode đang có trong mã nguồn app: gợi ý khi báo bản cập nhật. */
function appVersion() {
  const file = path.join(__dirname, "../../SignBridge/app/build.gradle.kts");
  return fs.existsSync(file) ? fs.readFileSync(file, "utf8").match(/versionCode = (\d+)/)?.[1] || "" : "";
}

const SCRIPT_HASH = `sha256-${crypto.createHash("sha256").update(views.SHOW_PASSWORD).digest("base64")}`;
const NEWS_KINDS = { lecture: "Video mới", update: "Bản cập nhật" };

/** Kiểm tra thông báo nhập từ form. App đọc đúng các trường này (xem News.java). */
function readNews(input) {
  const news = {
    kind: input.get("kind") || "",
    title: (input.get("title") || "").trim(),
    body: (input.get("body") || "").trim(),
    version: input.get("kind") === "update" ? (input.get("version") || "").trim() : "",
  };
  let error = "";
  if (!Object.hasOwn(NEWS_KINDS, news.kind)) error = "Chọn loại thông báo";
  else if (!news.title || news.title.length > 65) error = "Tiêu đề cần từ 1 đến 65 ký tự";
  else if (!news.body || news.body.length > 240) error = "Nội dung cần từ 1 đến 240 ký tự";
  else if (news.kind === "update" && !/^[1-9]\d{0,8}$/.test(news.version)) error = "Mã phiên bản phải là số (versionCode của bản mới)";
  return { news, error };
}

/** Kiểm tra dữ liệu bài giảng nhập từ form. */
function readLecture(input, lessons) {
  const lecture = {
    title: (input.get("title") || "").trim(),
    videoUrl: (input.get("videoUrl") || "").trim(),
    lessonId: input.get("lessonId") || "",
    description: (input.get("description") || "").replaceAll("\r\n", "\n").trim(),
    published: input.get("published") === "1",
  };
  let error = "";
  if (!lecture.title || lecture.title.length > 120) error = "Tiêu đề cần từ 1 đến 120 ký tự";
  else if (lecture.videoUrl.length > 500 || URL.parse(lecture.videoUrl)?.protocol !== "https:") error = "Link video phải là địa chỉ https";
  else if (lecture.lessonId && !lessons.has(lecture.lessonId)) error = "Bài học không tồn tại";
  else if (lecture.description.length > 2000) error = "Mô tả tối đa 2000 ký tự";
  if (!error) lecture.videoUrl = URL.parse(lecture.videoUrl).href; // app chỉ mở link bắt đầu bằng "https://"
  return { lecture, error };
}

/** Kiểm tra tên và mật khẩu nhập từ form; email để Firebase kiểm tra. */
function accountError(name, password, required) {
  if (name.length > 100) return "Tên tối đa 100 ký tự";
  if ((required || password) && (password.length < 6 || password.length > 100)) return "Mật khẩu cần từ 6 đến 100 ký tự";
  return "";
}

const AUTH_ERRORS = { "auth/email-already-exists": "Email này đã có tài khoản", "auth/invalid-email": "Email không hợp lệ" };

/** Không có service account thì luôn là Emulator; không bao giờ trộn Emulator với project thật. */
function firebaseOptions(env) {
  const key = env.GOOGLE_APPLICATION_CREDENTIALS;
  if (!key) {
    env.FIRESTORE_EMULATOR_HOST ||= "127.0.0.1:8080";
    env.FIREBASE_AUTH_EMULATOR_HOST ||= "127.0.0.1:9099";
    return { projectId: "demo-signbridge" };
  }
  if (env.FIRESTORE_EMULATOR_HOST || env.FIREBASE_AUTH_EMULATOR_HOST) {
    throw new Error("Đang đặt cả GOOGLE_APPLICATION_CREDENTIALS lẫn biến *_EMULATOR_HOST: bỏ một trong hai.");
  }
  let account;
  try {
    account = JSON.parse(fs.readFileSync(path.resolve(key), "utf8"));
  } catch (e) {
    throw new Error(`Không đọc được file khóa service account "${key}": ${e.code === "ENOENT" ? "không có file này" : "file không đúng định dạng JSON"}.`);
  }
  return { projectId: account.project_id, credential: admin.credential.cert(account) };
}

/** Web API key để kiểm tra mật khẩu qua Firebase Auth. Chỉ nhận google-services.json của đúng project. */
function webApiKey(env, project) {
  if (env.FIREBASE_AUTH_EMULATOR_HOST) return "emulator";
  if (env.FIREBASE_API_KEY) return env.FIREBASE_API_KEY;
  const file = path.join(__dirname, "../../SignBridge/app/google-services.json");
  const config = fs.existsSync(file) ? JSON.parse(fs.readFileSync(file, "utf8")) : null;
  if (config?.project_info.project_id === project) return config.client[0].api_key[0].current_key;
  throw new Error(`Thiếu Web API key để đăng nhập: đặt google-services.json của ${project} vào SignBridge/app, hoặc đặt biến FIREBASE_API_KEY.`);
}

/** Trả về hàm (email, mật khẩu) -> uid, hoặc null nếu sai. */
function passwordSignIn(env, project) {
  const key = webApiKey(env, project);
  const host = env.FIREBASE_AUTH_EMULATOR_HOST ? `http://${env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com` : "https://identitytoolkit.googleapis.com";
  return async (email, password) => {
    const res = await fetch(`${host}/v1/accounts:signInWithPassword?key=${key}`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ email, password, returnSecureToken: true }),
      signal: AbortSignal.timeout(15_000),
    });
    const result = await res.json();
    if (res.ok) return result.localId;
    const reason = result.error?.message || "";
    if (/^(INVALID_LOGIN_CREDENTIALS|INVALID_PASSWORD|EMAIL_NOT_FOUND|INVALID_EMAIL|USER_DISABLED|MISSING_)/.test(reason)) return null;
    if (reason.startsWith("TOO_MANY_ATTEMPTS")) throw Object.assign(new Error(reason), { code: TOO_MANY });
    throw new Error(`Đăng nhập: ${reason || res.status}`);
  };
}

const TIMEOUT = "admin/timeout";
const TOO_MANY = "admin/too-many-attempts";

/** Lỗi từ Firebase (mã số là của Firestore/gRPC, mã chữ là của Auth) -> mã HTTP và câu báo dễ hiểu. */
function describeError(e) {
  const text = `${e.code} ${e.message}`;
  if (e.code === TOO_MANY) return [429, "Nhập sai quá nhiều lần. Đợi vài phút rồi thử lại."];
  if (e.code === 8 || /quota|RESOURCE_EXHAUSTED/i.test(text)) {
    return [503, "Đã hết hạn mức miễn phí của Firebase trong ngày. Hạn mức tự mở lại khoảng 14–15 giờ chiều (giờ Việt Nam)."];
  }
  if ([7, 16].includes(e.code) || /invalid_grant|invalid-credential|insufficient-permission|messaging\/(mismatched-credential|authentication-error)/.test(text)) {
    return [500, "Firebase từ chối quyền truy cập. File khóa service account có thể đã bị thu hồi, sai project, hoặc đồng hồ máy bị lệch."];
  }
  if ([4, 14, TIMEOUT].includes(e.code) || /network|ECONN|ENOTFOUND|EAI_AGAIN|ETIMEDOUT|fetch failed|TimeoutError/.test(text)) {
    return [503, "Không kết nối được máy chủ Firebase. Kiểm tra mạng (hoặc Emulator đã bật chưa) rồi thử lại."];
  }
  return [500, "Có lỗi ngoài dự kiến. Chi tiết nằm ở cửa sổ đang chạy server."];
}

const CACHE_MS = 10 * 60_000;
const SESSION_MS = 8 * 3_600_000;
const isAdmin = (user) => Boolean(user) && !user.disabled && user.customClaims?.admin === true;

/** messaging = null (Emulator): đi hết luồng gửi thông báo nhưng không gửi thật. */
function createServer({ auth, db, messaging = null, signIn, project, real, timeout = 20_000 }) {
  const token = crypto.randomBytes(32).toString("hex");
  const sessions = new Map(); // mã phiên trong cookie -> { uid, until }; tắt server là đăng xuất hết

  const findUser = (uid) => auth.getUser(uid).catch((e) => {
    if (e.code === "auth/user-not-found") return null;
    throw e;
  });

  /** Kiểm tra lại quyền ở mỗi yêu cầu: bị gỡ quyền hoặc bị khóa là mất phiên ngay. */
  async function currentAdmin(req) {
    const sid = /(?:^|;\s*)sid=(\w+)/.exec(req.headers.cookie || "")?.[1];
    const session = sessions.get(sid);
    if (!session) return null;
    const user = session.until > Date.now() ? await findUser(session.uid) : null;
    if (isAdmin(user)) return { sid, uid: user.uid, email: user.email || user.uid };
    sessions.delete(sid);
    return null;
  }

  /** Ghi nhật ký trước rồi mới làm: không ghi được nhật ký thì thao tác không chạy.
   *  target chỉ lưu UID/mã, không lưu email, để xóa tài khoản không còn sót thông tin cá nhân. */
  async function audited(who, action, target, detail, work) {
    const entry = await db.collection("adminLogs").add({ at: Date.now(), admin: who.email, action, target, detail, ok: null });
    let created;
    try {
      created = await work();
    } catch (e) {
      await entry.update({ ok: false }).catch(console.error);
      throw e;
    }
    await entry.update({ ok: true, ...(created && { target: created }) }).catch(console.error);
    return created;
  }
  const lessons = lessonNames();

  async function allUsers() {
    // shortcut: tải toàn bộ user mỗi lần mở trang; phân trang khi có vài nghìn user.
    const users = [];
    let next;
    do {
      const batch = await auth.listUsers(1000, next);
      users.push(...batch.users);
      next = batch.pageToken;
    } while (next);
    return users;
  }

  // Chỉ lấy các trường dùng để thống kê: không tải nội dung hội thoại.
  const FIELDS = { daily: ["points"], conversations: ["createdAt"], lessons: ["best"], signs: ["best"] };

  /** Nhớ tạm số liệu của mọi người: mỗi lần đọc lại tốn hàng nghìn lượt đọc trong hạn mức mà app cũng dùng chung. */
  let cache = null;
  function cachedData() {
    if (!cache || Date.now() - cache.at > CACHE_MS) {
      const entry = { at: Date.now() };
      entry.data = loadData().then((data) => ({ ...data, at: entry.at }));
      entry.data.catch(() => { if (cache === entry) cache = null; });
      cache = entry;
    }
    return cache.data;
  }

  /** Đọc dữ liệu học của mọi người (hoặc một người nếu có uid).
   *  shortcut: đọc hết mỗi lần hết hạn nhớ tạm; cần tổng hợp sẵn khi có hàng chục nghìn tài liệu. */
  async function loadData(uid) {
    const names = Object.keys(FIELDS);
    const lists = await Promise.all(names.map(async (name) => {
      const source = uid ? db.collection("users").doc(uid).collection(name) : db.collectionGroup(name);
      const snapshot = await source.select(...FIELDS[name]).get();
      return snapshot.docs.map((d) => ({ ...d.data(), id: d.id, uid: d.ref.parent.parent.id }));
    }));
    const users = uid ? [] : await allUsers();
    const known = new Set(uid ? [uid] : users.map((u) => u.uid));
    return { users, ...Object.fromEntries(names.map((name, i) => [name, lists[i].filter((d) => known.has(d.uid))])) };
  }

  const allLectures = async () => (await db.collection("lectures").orderBy("createdAt", "desc").get())
    .docs.map((d) => ({ ...d.data(), id: d.id }));

  /** Cùng cách với app (Account.deleteAccount) và Cloud Function deleteAccount. */
  async function deleteAccount(uid) {
    // Giữ cổng chặn để máy còn token cũ không tạo lại dữ liệu (xem firestore.rules).
    await db.collection("accountDeletions").doc(uid).set({ requested: true });
    await db.recursiveDelete(db.collection("users").doc(uid));
    await auth.deleteUser(uid);
  }

  function reply(res, status, html, headers = {}) {
    res.writeHead(status, {
      "content-type": "text/html; charset=utf-8",
      "cache-control": "no-store",
      "content-security-policy": `default-src 'none'; script-src '${SCRIPT_HASH}'; style-src 'unsafe-inline'; font-src 'self'; form-action 'self'; frame-ancestors 'none'`,
      "referrer-policy": "same-origin",
      "x-content-type-options": "nosniff",
      ...headers,
    });
    res.end(html);
  }

  async function handle(req, res) {
    const send = (...args) => reply(res, ...args);
    const fail = (status, message) => send(status, views.errorPage(message));

    // Chặn DNS rebinding: trang web lạ trỏ tên miền của nó về 127.0.0.1 để đọc danh sách user và token.
    const { port } = req.socket.address();
    if (![`127.0.0.1:${port}`, `localhost:${port}`].includes(req.headers.host)) return fail(403, "Host không hợp lệ");

    const url = new URL(req.url, `http://${req.headers.host}`);
    let input = url.searchParams;
    if (req.method === "POST") {
      let body = "";
      for await (const chunk of req) {
        body += chunk;
        if (body.length > 32_768) return fail(413, "Yêu cầu quá lớn");
      }
      input = new URLSearchParams(body);
      const given = Buffer.from(input.get("token") || "");
      if (req.headers.origin !== url.origin || given.length !== token.length
        || !crypto.timingSafeEqual(given, Buffer.from(token))) {
        return fail(403, "Phiên đã cũ hoặc yêu cầu không hợp lệ. Tải lại trang rồi thử lại.");
      }
      if (/^\/(users|lock|delete)/.test(url.pathname)) cache = null; // số liệu đang nhớ bị cũ
    }

    const route = `${req.method} ${url.pathname}`;
    const redirect = (location) => send(303, "", { location });

    if (req.method === "GET" && Object.hasOwn(FONTS, url.pathname)) {
      res.writeHead(200, { "content-type": "font/ttf", "cache-control": "max-age=86400", "x-content-type-options": "nosniff" });
      return res.end(FONTS[url.pathname]);
    }

    if (route === "GET /login") return send(200, views.loginPage({ project, real, token }));
    if (route === "POST /login") {
      const email = (input.get("email") || "").trim();
      const uid = email && input.get("password") ? await signIn(email, input.get("password")) : null;
      const user = uid ? await findUser(uid) : null;
      if (!isAdmin(user)) return send(401, views.loginPage({ project, real, token }, email, "Sai email, mật khẩu, hoặc tài khoản không có quyền quản trị."));
      const sid = crypto.randomBytes(32).toString("hex");
      await audited({ email: user.email || uid }, "Đăng nhập", "", "", async () => { sessions.set(sid, { uid, until: Date.now() + SESSION_MS }); });
      return send(303, "", { location: "/", "set-cookie": `sid=${sid}; HttpOnly; SameSite=Strict; Path=/; Max-Age=${SESSION_MS / 1000}` });
    }
    const who = await currentAdmin(req);
    if (!who) return redirect("/login");
    const ctx = { project, real, token, admin: who.email };
    if (route === "POST /logout") {
      sessions.delete(who.sid);
      return send(303, "", { location: "/login", "set-cookie": "sid=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0" });
    }

    if (req.method === "GET" && input.has("fresh")) {
      cache = null;
      input.delete("fresh");
      return redirect(url.pathname + url.search);
    }
    if (route === "GET /") return send(200, views.overviewPage(ctx, await cachedData()));
    if (route === "GET /stats") {
      const range = Object.hasOwn(RANGES, input.get("range")) ? input.get("range") : "7";
      return send(200, views.statsPage(ctx, await cachedData(), range));
    }
    if (route === "GET /learning") return send(200, views.learningPage(ctx, await cachedData(), lessons));
    if (route === "GET /export") {
      const kind = input.get("kind") || "";
      if (!Object.hasOwn(EXPORTS, kind)) return fail(404, "Không có loại dữ liệu này");
      const data = await cachedData();
      await audited(who, "Xuất dữ liệu", "", EXPORTS[kind].label, async () => {});
      return send(200, EXPORTS[kind].build(data, lessons), {
        "content-type": "text/csv; charset=utf-8",
        "content-disposition": `attachment; filename="signbridge-${kind}-${dayKey(data.at)}.csv"`,
      });
    }
    if (route === "GET /logs") {
      const [snapshot, users] = await Promise.all([db.collection("adminLogs").orderBy("at", "desc").limit(100).get(), allUsers()]);
      return send(200, views.logsPage(ctx, snapshot.docs.map((d) => d.data()), new Map(users.map((u) => [u.uid, u.email || u.uid]))));
    }

    if (route === "GET /notify") {
      const id = input.get("lecture") || "";
      const lecture = /^[A-Za-z0-9]{1,40}$/.test(id) ? (await db.collection("lectures").doc(id).get()).data() : null;
      return send(200, views.notifyPage(ctx, NEWS_KINDS, lecture
        ? { kind: "lecture", title: `Video mới: ${lecture.title}`.slice(0, 65), body: (lecture.description || "Mở app để xem bài giảng mới.").slice(0, 240), version: appVersion() }
        : { kind: "lecture", version: appVersion() }));
    }
    if (route === "POST /notify" || route === "POST /notify/send") {
      const { news, error } = readNews(input);
      if (error) return send(400, views.notifyPage(ctx, NEWS_KINDS, { ...news, version: news.version || appVersion() }, error));
      if (route === "POST /notify") return send(200, views.confirmNotifyPage(ctx, NEWS_KINDS, news));
      await audited(who, "Gửi thông báo", "", `${NEWS_KINDS[news.kind]}: ${news.title}${messaging ? "" : " (chạy thử, không gửi)"}`, async () => {
        await messaging?.send({ topic: "news", data: news, android: { priority: "high", ttl: 7 * 86_400_000 } });
      });
      return redirect("/logs");
    }

    if (route === "GET /users") {
      const filter = { q: input.get("q") || "", status: input.get("status") || "", add: input.has("add") };
      return send(200, views.usersPage(ctx, await allUsers(), filter));
    }

    if (route === "POST /users/create") {
      const draft = { email: (input.get("email") || "").trim(), name: (input.get("name") || "").trim() };
      const password = input.get("password") || "";
      let error = draft.email ? accountError(draft.name, password, true) : "Email không hợp lệ";
      if (!error) {
        try {
          const uid = await audited(who, "Thêm tài khoản", "", "", async () =>
            (await auth.createUser({ email: draft.email, password, displayName: draft.name || undefined })).uid);
          return redirect(`/user?uid=${encodeURIComponent(uid)}`);
        } catch (e) {
          if (!AUTH_ERRORS[e.code]) throw e;
          error = AUTH_ERRORS[e.code];
        }
      }
      return send(400, views.usersPage(ctx, await allUsers(), { q: "", status: "", add: true }, draft, error));
    }

    if (url.pathname.startsWith("/lectures")) {
      const id = input.get("id") || "";
      if (id && !/^[A-Za-z0-9]{1,40}$/.test(id)) return fail(400, "Mã bài giảng không hợp lệ");
      const ref = id ? db.collection("lectures").doc(id) : null;
      const current = ref ? (await ref.get()).data() : null;
      if (ref && !current) return fail(404, "Không còn bài giảng này");

      if (route === "GET /lectures") {
        return send(200, views.lecturesPage(ctx, await allLectures(), lessons, current ? { ...current, id } : {}));
      }
      if (route === "POST /lectures/save") {
        const { lecture, error } = readLecture(input, lessons);
        if (error) return send(400, views.lecturesPage(ctx, await allLectures(), lessons, { ...lecture, id }, error));
        const state = `${lecture.title} (${lecture.published ? "đăng" : "bản nháp"})`;
        if (ref) await audited(who, "Sửa bài giảng", id, state, async () => { await ref.update({ ...lecture, updatedAt: Date.now() }); });
        else await audited(who, "Thêm bài giảng", "", state, async () =>
          (await db.collection("lectures").add({ ...lecture, createdAt: Date.now(), updatedAt: Date.now() })).id);
      } else if (!ref) return fail(404, "Không có trang này");
      else if (route === "GET /lectures/delete") return send(200, views.confirmLecturePage(ctx, { ...current, id }));
      else if (route === "POST /lectures/delete") await audited(who, "Xóa bài giảng", id, current.title, async () => { await ref.delete(); });
      else if (route === "POST /lectures/publish") {
        const published = input.get("published") === "1";
        await audited(who, published ? "Đăng bài giảng" : "Ẩn bài giảng", id, current.title, async () => { await ref.update({ published, updatedAt: Date.now() }); });
      } else return fail(404, "Không có trang này");
      return redirect("/lectures");
    }

    if (!["GET /user", "GET /delete", "POST /delete", "POST /lock", "POST /users/update"].includes(route)) return fail(404, "Không có trang này");

    const uid = input.get("uid") || "";
    if (!uid || uid.length > 128 || uid.includes("/")) return fail(400, "UID không hợp lệ");
    const user = await findUser(uid); // chỉ thao tác trên tài khoản có thật
    if (!user) return fail(404, "Không còn tài khoản này");

    if (route === "GET /user") {
      const [data, profile] = await Promise.all([loadData(uid), db.collection("users").doc(uid).get()]);
      return send(200, views.userPage(ctx, user, data, profile.data() || {}, lessons));
    }
    if (route === "GET /delete") return send(200, views.confirmUserPage(ctx, user));
    if (uid === who.uid && ["POST /delete", "POST /lock"].includes(route)) return fail(400, "Không thể khóa hoặc xóa chính tài khoản bạn đang dùng.");
    if (route === "POST /delete") {
      await audited(who, "Xóa tài khoản", uid, "", () => deleteAccount(uid));
      return redirect("/users");
    }
    if (route === "POST /users/update") {
      const name = (input.get("name") || "").trim();
      const password = input.get("password") || "";
      const error = accountError(name, password, false);
      if (error) return fail(400, error);
      await audited(who, "Sửa tài khoản", uid, password ? "đổi mật khẩu" : "đổi tên",
        async () => { await auth.updateUser(uid, { displayName: name || null, ...(password && { password }) }); });
      return redirect(`/user?uid=${encodeURIComponent(uid)}`);
    }
    const disabled = input.get("disabled") === "1";
    await audited(who, disabled ? "Khóa tài khoản" : "Mở khóa tài khoản", uid, "", async () => {
      await auth.updateUser(uid, { disabled });
      if (disabled) await auth.revokeRefreshTokens(uid);
    });
    redirect(input.get("back") === "user" ? `/user?uid=${encodeURIComponent(uid)}` : "/users");
  }

  return http.createServer(async (req, res) => {
    const writing = req.method === "POST";
    let timer;
    // Firebase tự thử lại rất lâu khi mất mạng; xóa tài khoản nhiều dữ liệu cần lâu hơn mở trang.
    const expired = new Promise((_, reject) => {
      timer = setTimeout(() => reject(Object.assign(new Error("Quá thời gian chờ Firebase"), { code: TIMEOUT })), writing ? timeout * 3 : timeout);
    });
    try {
      await Promise.race([handle(req, res), expired]);
    } catch (e) {
      console.error(e);
      if (e.code === TIMEOUT) cache = null;
      if (res.headersSent) return res.end();
      const [status, message] = describeError(e);
      reply(res, status, views.errorPage(message + (writing
        ? " Thao tác vừa rồi có thể đã xong một phần: xem lại danh sách trước khi làm lại. Nếu đang xóa dở, bấm xóa lại." : "")));
    } finally {
      clearTimeout(timer);
    }
  });
}

module.exports = { createServer, firebaseOptions, describeError, passwordSignIn };

if (require.main === module) {
  const real = Boolean(process.env.GOOGLE_APPLICATION_CREDENTIALS);
  const stop = (message) => {
    console.error(message);
    process.exit(1);
  };
  let options, signIn;
  try {
    options = firebaseOptions(process.env);
    admin.initializeApp(options);
    signIn = passwordSignIn(process.env, options.projectId);
  } catch (e) {
    stop(e.message);
  }
  const port = Number(process.env.PORT) || 5055;
  createServer({ auth: admin.auth(), db: admin.firestore(), messaging: real ? admin.messaging() : null, signIn, project: options.projectId, real })
    .on("error", (e) => stop(e.code === "EADDRINUSE" ? `Cổng ${port} đang được dùng: web admin có thể đã chạy sẵn, hoặc đặt biến PORT sang cổng khác.` : e.message))
    .listen(port, "127.0.0.1", () => console.log(`Admin ${options.projectId}: http://127.0.0.1:${port}`));
}
