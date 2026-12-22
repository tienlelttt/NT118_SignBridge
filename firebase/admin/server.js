"use strict";
// Website quản trị SignBridge. Chạy bằng quyền Admin SDK (bỏ qua firestore.rules) nên chỉ nghe 127.0.0.1.
const fs = require("node:fs");
const path = require("node:path");
const http = require("node:http");
const crypto = require("node:crypto");
const admin = require("firebase-admin");
const views = require("./views");
const { RANGES } = require("./stats");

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
  const account = require(path.resolve(key));
  return { projectId: account.project_id, credential: admin.credential.cert(account) };
}

function createServer({ auth, db, project, real }) {
  const token = crypto.randomBytes(32).toString("hex");
  const ctx = { project, real, token };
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

  /** Đọc dữ liệu học của mọi người (hoặc một người nếu có uid).
   *  shortcut: đọc hết mỗi lần mở trang (tốn lượt đọc Spark); cần tổng hợp sẵn khi có hàng chục nghìn tài liệu. */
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

  async function handle(req, res) {
    const send = (status, html, headers = {}) => {
      res.writeHead(status, {
        "content-type": "text/html; charset=utf-8",
        "cache-control": "no-store",
        "content-security-policy": "default-src 'none'; style-src 'unsafe-inline'; font-src 'self'; form-action 'self'; frame-ancestors 'none'",
        "referrer-policy": "same-origin",
        "x-content-type-options": "nosniff",
        ...headers,
      });
      res.end(html);
    };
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
    }

    const route = `${req.method} ${url.pathname}`;
    const redirect = (location) => send(303, "", { location });
    const log = (detail) => console.log(new Date().toISOString(), route, detail);

    if (req.method === "GET" && Object.hasOwn(FONTS, url.pathname)) {
      res.writeHead(200, { "content-type": "font/ttf", "cache-control": "max-age=86400", "x-content-type-options": "nosniff" });
      return res.end(FONTS[url.pathname]);
    }
    if (route === "GET /") return send(200, views.overviewPage(ctx, await loadData()));
    if (route === "GET /stats") {
      const range = Object.hasOwn(RANGES, input.get("range")) ? Number(input.get("range")) : 7;
      return send(200, views.statsPage(ctx, await loadData(), range));
    }
    if (route === "GET /learning") return send(200, views.learningPage(ctx, await loadData(), lessons));
    if (route === "GET /users") {
      const filter = { q: input.get("q") || "", status: input.get("status") || "" };
      return send(200, views.usersPage(ctx, await allUsers(), filter));
    }

    if (route === "POST /users/create") {
      const draft = { email: (input.get("email") || "").trim(), name: (input.get("name") || "").trim() };
      const password = input.get("password") || "";
      let error = draft.email ? accountError(draft.name, password, true) : "Email không hợp lệ";
      if (!error) {
        try {
          const created = await auth.createUser({ email: draft.email, password, displayName: draft.name || undefined });
          log(created.uid);
          return redirect(`/user?uid=${encodeURIComponent(created.uid)}`);
        } catch (e) {
          if (!AUTH_ERRORS[e.code]) throw e;
          error = AUTH_ERRORS[e.code];
        }
      }
      return send(400, views.usersPage(ctx, await allUsers(), { q: "", status: "" }, draft, error));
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
        if (ref) await ref.update({ ...lecture, updatedAt: Date.now() });
        else await db.collection("lectures").add({ ...lecture, createdAt: Date.now(), updatedAt: Date.now() });
      } else if (!ref) return fail(404, "Không có trang này");
      else if (route === "GET /lectures/delete") return send(200, views.confirmLecturePage(ctx, { ...current, id }));
      else if (route === "POST /lectures/delete") await ref.delete();
      else if (route === "POST /lectures/publish") await ref.update({ published: input.get("published") === "1", updatedAt: Date.now() });
      else return fail(404, "Không có trang này");
      log(id || "(mới)");
      return redirect("/lectures");
    }

    if (!["GET /user", "GET /delete", "POST /delete", "POST /lock", "POST /users/update"].includes(route)) return fail(404, "Không có trang này");

    const uid = input.get("uid") || "";
    if (!uid || uid.length > 128 || uid.includes("/")) return fail(400, "UID không hợp lệ");
    let user;
    try {
      user = await auth.getUser(uid); // chỉ thao tác trên tài khoản có thật
    } catch (e) {
      if (e.code === "auth/user-not-found") return fail(404, "Không còn tài khoản này");
      throw e;
    }

    if (route === "GET /user") {
      const [data, profile] = await Promise.all([loadData(uid), db.collection("users").doc(uid).get()]);
      return send(200, views.userPage(ctx, user, data, profile.data() || {}, lessons));
    }
    if (route === "GET /delete") return send(200, views.confirmUserPage(ctx, user));
    if (route === "POST /delete") {
      await deleteAccount(uid);
      log(uid);
      return redirect("/users");
    }
    if (route === "POST /users/update") {
      const name = (input.get("name") || "").trim();
      const password = input.get("password") || "";
      const error = accountError(name, password, false);
      if (error) return fail(400, error);
      await auth.updateUser(uid, { displayName: name || null, ...(password && { password }) });
      log(`${uid}${password ? " (đổi mật khẩu)" : ""}`);
      return redirect(`/user?uid=${encodeURIComponent(uid)}`);
    }
    const disabled = input.get("disabled") === "1";
    await auth.updateUser(uid, { disabled });
    if (disabled) await auth.revokeRefreshTokens(uid);
    log(`${uid} disabled=${disabled}`);
    redirect(input.get("back") === "user" ? `/user?uid=${encodeURIComponent(uid)}` : "/users");
  }

  return http.createServer((req, res) => handle(req, res).catch((e) => {
    console.error(e);
    if (!res.headersSent) res.writeHead(500, { "content-type": "text/plain; charset=utf-8" });
    res.end("Có lỗi, xem cửa sổ đang chạy server. Nếu đang xóa dở, bấm xóa lại.");
  }));
}

module.exports = { createServer, firebaseOptions };

if (require.main === module) {
  const real = Boolean(process.env.GOOGLE_APPLICATION_CREDENTIALS);
  const options = firebaseOptions(process.env);
  admin.initializeApp(options);
  const port = Number(process.env.PORT) || 5055;
  createServer({ auth: admin.auth(), db: admin.firestore(), project: options.projectId, real })
    .listen(port, "127.0.0.1", () => console.log(`Admin ${options.projectId}: http://127.0.0.1:${port}`));
}
