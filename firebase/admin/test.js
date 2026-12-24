"use strict";
// Chạy bằng: npm test (tự bật Auth + Firestore emulator, project demo-signbridge)
const test = require("node:test");
const assert = require("node:assert");
const http = require("node:http");
const admin = require("firebase-admin");
const { createServer, firebaseOptions, describeError, passwordSignIn } = require("./server");
const { EXPORTS } = require("./export");
const { periodStats, learningStats } = require("./stats");

delete process.env.GOOGLE_APPLICATION_CREDENTIALS; // test không bao giờ được chạm project thật
admin.initializeApp(firebaseOptions(process.env));
const auth = admin.auth(), db = admin.firestore();
const sent = [];
const signIn = passwordSignIn(process.env, "demo-signbridge");
const server = createServer({ auth, db, signIn, messaging: { send: async (m) => sent.push(m) }, project: "demo-signbridge", real: false });
const ADMIN = { email: "quan-tri@example.com", password: "mat-khau-quan-tri" };
let cookie = "";
test.before(async () => {
  await new Promise((done) => server.listen(0, "127.0.0.1", done));
  const { uid } = await auth.createUser(ADMIN);
  await auth.setCustomUserClaims(uid, { admin: true });
  cookie = (await login(ADMIN)).cookie;
});
test.after(async () => { server.close(); await admin.app().delete(); });

async function login({ email, password }) {
  const token = (await call("/login")).body.match(/name="token" value="(\w+)"/)[1];
  const res = await call("/login", { form: { token, email, password } });
  return { ...res, cookie: res.headers["set-cookie"]?.[0].split(";")[0] };
}
const logs = async () => (await db.collection("adminLogs").orderBy("at", "desc").get()).docs.map((d) => d.data());

function call(path, { form, headers = {} } = {}) {
  const host = `127.0.0.1:${server.address().port}`;
  return new Promise((resolve, reject) => {
    const req = http.request(`http://${host}${path}`, {
      method: form ? "POST" : "GET",
      headers: { ...(form && { origin: `http://${host}`, "content-type": "application/x-www-form-urlencoded" }), cookie, ...headers },
    }, (res) => {
      let body = "";
      res.on("data", (c) => (body += c)).on("end", () => resolve({ status: res.statusCode, headers: res.headers, body }));
    });
    req.on("error", reject).end(form && new URLSearchParams(form).toString());
  });
}

async function seed(uid, email) {
  await auth.createUser({ uid, email });
  const user = db.collection("users").doc(uid);
  await user.set({ goal: 10 });
  for (const name of ["conversations", "daily", "signs", "lessons"]) await user.collection(name).doc("x").set({});
}

test("liệt kê, chống CSRF, khóa và xóa", async () => {
  const uid = `x"><b>`, other = "other";
  await seed(uid, "a@example.com");
  await seed(other, "b@example.com");

  const home = await call("/");
  assert.match(home.body, /<dt>Người dùng<\/dt><dd>3</);
  assert.match(home.body, /<dt>Hội thoại<\/dt><dd>2</);
  assert.equal((await call("/font/regular")).status, 200);
  const list = await call("/users");
  for (const { body } of [home, list]) {
    assert.ok(body.includes("x&#34;&#62;&#60;b&#62;") && !body.includes(uid), "dữ liệu user phải được escape");
  }
  assert.equal((await call("/stats?range=365")).status, 200);
  assert.equal((await call("/stats?range=all")).status, 200);
  assert.equal((await call("/learning")).status, 200);
  assert.equal((await call("/user?uid=" + encodeURIComponent(uid))).status, 200);
  assert.ok(!(await call("/users?q=b%40example")).body.includes("a@example.com"));
  const token = list.body.match(/name="token" value="(\w+)"/)[1];
  const form = { token, uid };

  assert.equal((await call("/", { headers: { host: "evil.example" } })).status, 403);
  assert.equal((await call("/delete", { form: { uid } })).status, 403);
  assert.equal((await call("/delete", { form, headers: { origin: "http://evil.example" } })).status, 403);
  assert.equal((await call("/delete?uid=" + encodeURIComponent(uid))).status, 200); // trang xác nhận, chưa xóa
  await auth.getUser(uid);

  assert.equal((await call("/lock", { form: { ...form, disabled: "1" } })).status, 303);
  assert.equal((await auth.getUser(uid)).disabled, true);
  await call("/lock", { form: { ...form, disabled: "0" } });
  assert.equal((await auth.getUser(uid)).disabled, false);

  assert.equal((await call("/delete", { form })).status, 303);
  await assert.rejects(auth.getUser(uid), { code: "auth/user-not-found" });
  const gone = db.collection("users").doc(uid);
  assert.equal((await gone.get()).exists, false);
  assert.deepStrictEqual(await gone.listCollections(), []);
  assert.equal((await db.collection("accountDeletions").doc(uid).get()).data().requested, true);
  assert.equal((await db.collection("users").doc(other).collection("conversations").get()).size, 1);
  assert.equal((await call("/delete", { form })).status, 404);

  const history = await logs();
  assert.deepStrictEqual(history.map((l) => [l.action, l.target, l.ok]).slice(0, 3),
    [["Xóa tài khoản", uid, true], ["Mở khóa tài khoản", uid, true], ["Khóa tài khoản", uid, true]]);
  assert.ok(!JSON.stringify(history).includes("a@example.com"), "nhật ký không giữ email của người đã xóa");
  assert.ok((await call("/logs")).body.includes(ADMIN.email));
});

test("đăng nhập: CSP cho chạy đúng đoạn script của nút hiện mật khẩu, không cho script khác", async () => {
  const page = await call("/login");
  const script = page.body.match(/<script>([\s\S]*?)<\/script>/)[1];
  const hash = require("node:crypto").createHash("sha256").update(script).digest("base64");
  assert.match(page.headers["content-security-policy"], /script-src '[^' ]+';/);
  assert.ok(page.headers["content-security-policy"].includes(`script-src 'sha256-${hash}';`));
});

test("đăng nhập: chặn người lạ, tự mất phiên khi bị gỡ quyền", async () => {
  const stranger = { headers: { cookie: "" } };
  for (const path of ["/", "/users", "/logs", "/export?kind=nguoi-dung"]) {
    const res = await call(path, stranger);
    assert.deepStrictEqual([res.status, res.headers.location, res.body], [303, "/login", ""]);
  }
  const token = (await call("/login", stranger)).body.match(/name="token" value="(\w+)"/)[1];
  const victim = await auth.createUser({ email: "thuong@example.com", password: "mat-khau-thuong" });
  assert.equal((await call("/delete", { form: { token, uid: victim.uid }, ...stranger })).headers.location, "/login");
  await auth.getUser(victim.uid);

  assert.equal((await login({ ...ADMIN, password: "sai-mat-khau" })).status, 401);
  assert.equal((await login({ email: "thuong@example.com", password: "mat-khau-thuong" })).status, 401, "đúng mật khẩu nhưng không phải quản trị");

  await auth.setCustomUserClaims(victim.uid, { admin: true });
  const second = await login({ email: "thuong@example.com", password: "mat-khau-thuong" });
  assert.match(second.headers["set-cookie"][0], /HttpOnly; SameSite=Strict/);
  const as = { headers: { cookie: second.cookie } };
  assert.equal((await call("/", as)).status, 200);
  assert.equal((await call("/lock", { form: { token, uid: victim.uid, disabled: "1" }, ...as })).status, 400, "không tự khóa mình");
  await auth.setCustomUserClaims(victim.uid, null);
  assert.equal((await call("/", as)).headers.location, "/login");

  const third = await login(ADMIN);
  await call("/logout", { form: { token }, headers: { cookie: third.cookie } });
  assert.equal((await call("/", { headers: { cookie: third.cookie } })).headers.location, "/login");
});

test("gửi thông báo: kiểm tra, xem lại, gửi, ghi nhật ký", async () => {
  const token = (await call("/notify")).body.match(/name="token" value="(\w+)"/)[1];
  const form = { token, kind: "update", title: "Bản 1.2", body: "Thêm bài mới", version: "abc" };
  assert.equal((await call("/notify", { form })).status, 400);
  assert.equal((await call("/notify", { form: { ...form, version: "3" } })).status, 200);
  assert.equal(sent.length, 0, "xem lại thì chưa gửi");
  assert.equal((await call("/notify/send", { form: { ...form, version: "3" } })).status, 303);
  assert.deepStrictEqual([sent.length, sent[0].topic, sent[0].data], [1, "news", { kind: "update", title: "Bản 1.2", body: "Thêm bài mới", version: "3" }]);
  assert.ok(Object.values(sent[0].data).every((v) => typeof v === "string"), "FCM chỉ nhận chuỗi");
  assert.equal((await logs())[0].action, "Gửi thông báo");
});

test("xuất CSV: đủ cột, không lộ email, không chạy công thức", async () => {
  const res = await call("/export?kind=nguoi-dung");
  assert.match(res.headers["content-type"], /text\/csv/);
  assert.ok(res.body.startsWith("\uFEFFuid,ngay_tao"));
  assert.ok(!res.body.includes("@example.com"));
  assert.equal((await logs())[0].action, "Xuất dữ liệu");
  assert.equal((await call("/export?kind=__proto__")).status, 404);

  const users = [{ uid: "a", disabled: false, metadata: { creationTime: "2026-12-01T00:00:00Z" } }];
  const data = { users, daily: [{ uid: "a", id: "2026-12-02", points: 7 }], conversations: [{ uid: "a", createdAt: Date.parse("2026-12-02T05:00:00Z") }],
    lessons: [{ uid: "a", id: "1-1", best: 90 }], signs: [{ uid: "a", id: '=HYPERLINK("x")', best: 40 }] };
  assert.equal(EXPORTS["hoat-dong"].build(data).split("\r\n")[1], "2026-12-02,a,7,1");
  assert.equal(EXPORTS["bai-hoc"].build(data, new Map([["1-1", "Chào, hỏi"]])).split("\r\n")[1], '1-1,"Chào, hỏi",1,90,100');
  assert.ok(EXPORTS["ky-hieu"].build(data).split("\r\n")[1].startsWith("\"'=HYPERLINK(\"\"x\"\")\""));
});

test("không trộn service account với Emulator", () => {
  assert.throws(() => firebaseOptions({ GOOGLE_APPLICATION_CREDENTIALS: "k.json", FIRESTORE_EMULATOR_HOST: "x" }));
});

test("Firebase lỗi: báo đúng nguyên nhân, không treo, không nhớ kết quả hỏng", async () => {
  let listUsers;
  const broken = createServer({ auth: { listUsers: (...args) => listUsers(...args), getUser: (uid) => auth.getUser(uid) }, db, signIn, project: "demo-signbridge", real: false, timeout: 300 });
  await new Promise((done) => broken.listen(0, "127.0.0.1", done));
  const base = `http://127.0.0.1:${broken.address().port}`;
  const token = (await (await fetch(`${base}/login`)).text()).match(/name="token" value="(\w+)"/)[1];
  const entered = await fetch(`${base}/login`, { method: "POST", redirect: "manual", headers: { origin: base }, body: new URLSearchParams({ token, ...ADMIN }) });
  const session = entered.headers.get("set-cookie").split(";")[0];
  const open = async (path) => {
    const res = await fetch(base + path, { headers: { cookie: session } });
    return { status: res.status, body: await res.text() };
  };
  listUsers = async () => { throw Object.assign(new Error("Quota exceeded."), { code: 8 }); };
  const quota = await open("/");
  assert.equal(quota.status, 503);
  assert.match(quota.body, /hết hạn mức/);
  listUsers = () => new Promise(() => {}); // máy chủ nhận kết nối nhưng không trả lời
  const hung = await open("/");
  assert.equal(hung.status, 503);
  assert.match(hung.body, /Không kết nối được/);

  let reads = 0;
  listUsers = async () => { reads++; return { users: [] }; };
  for (const path of ["/", "/stats", "/learning"]) assert.equal((await open(path)).status, 200);
  assert.equal(reads, 1, "ba trang dùng chung một lần đọc");
  assert.equal((await open("/stats?range=30&fresh=1")).status, 200);
  assert.equal(reads, 2);
  broken.close();

  assert.equal(describeError({ code: "app/network-error", message: "ENOTFOUND" })[0], 503);
  assert.match(describeError({ code: 16, message: "UNAUTHENTICATED" })[1], /từ chối quyền/);
  assert.equal(describeError(new TypeError("x"))[0], 500);
  assert.throws(() => firebaseOptions({ GOOGLE_APPLICATION_CREDENTIALS: "khong-co.json" }), /không có file này/);
});

test("thống kê theo kỳ: ngày giờ Việt Nam, kỳ trước, tần suất", () => {
  const user = (uid, creationTime, lastSignInTime) => ({ uid, metadata: { creationTime, lastSignInTime } });
  const now = Date.parse("2026-12-22T10:00:00Z");
  const data = {
    users: [
      user("a", "2026-12-21T17:00:00Z"), // 00:00 ngày 22 giờ Việt Nam
      user("b", "2026-12-10T03:00:00Z", "2026-12-21T16:59:00Z"), // đăng ký kỳ trước, mở app ngày 21
      user("c", "2025-01-01T00:00:00Z"),
    ],
    daily: [{ uid: "b", id: "2026-12-20", points: 7 }, { uid: "xoa-roi", id: "2026-12-22", points: 9 }],
    conversations: [{ uid: "a", createdAt: now }],
  };
  data.daily.pop(); // server đã lọc dữ liệu của tài khoản không còn
  const week = periodStats(data, 7, now);
  assert.equal(week.buckets.length, 7);
  assert.deepStrictEqual(week.buckets.slice(-3).map((x) => [x.key, x.active, x.signups]),
    [["2026-12-20", 1, 0], ["2026-12-21", 1, 0], ["2026-12-22", 1, 1]]);
  assert.deepStrictEqual([week.active, week.prevActive, week.signups, week.prevSignups], [2, 1, 1, 1]);
  assert.deepStrictEqual([week.returning, week.points, week.conversations, week.learners, week.talkers], [1, 7, 1, 1, 1]);
  assert.deepStrictEqual(week.frequency.map((f) => f.n), [1, 1, 0, 0]);
  const year = periodStats(data, 365, now);
  assert.equal(year.buckets.length, 12);
  assert.equal(year.buckets[0].key, "2026-01");
  assert.deepStrictEqual([year.active, year.signups, year.prevActive], [2, 2, 1]);

  const all = periodStats(data, "all", now); // từ tháng của tài khoản đầu tiên
  assert.deepStrictEqual([all.buckets.length, all.buckets[0].key, all.buckets[0].total], [24, "2025-01", 1]);
  assert.deepStrictEqual([all.buckets.at(-1).total, all.signups, all.active], [3, 3, 3]);
  assert.equal(periodStats({ users: [], daily: [], conversations: [] }, "all", now).buckets.length, 1);
});

test("thống kê bài và ký hiệu", () => {
  const { lessons, signs } = learningStats({
    lessons: [{ id: "1-1", best: 90 }, { id: "1-1", best: 50 }],
    signs: [{ id: "bố", best: 40 }, { id: "bố" }],
  });
  assert.deepStrictEqual(lessons.get("1-1"), { learners: 2, avg: 70, passed: 50 });
  assert.deepStrictEqual(signs, [{ id: "bố", learners: 2, practised: 1, avg: 40 }]);
});

test("bài giảng: kiểm tra link, thêm, ẩn, xóa", async () => {
  const token = (await call("/lectures")).body.match(/name="token" value="(\w+)"/)[1];
  const input = { token, title: "Chào <hỏi>", videoUrl: "javascript:alert(1)", lessonId: "1-1", published: "1" };
  const bad = await call("/lectures/save", { form: input });
  assert.equal(bad.status, 400);
  assert.ok(bad.body.includes("Chào &#60;hỏi&#62;"), "giữ lại dữ liệu đã nhập");
  assert.equal((await db.collection("lectures").get()).size, 0);
  assert.equal((await call("/lectures/save", { form: { ...input, token: "x", videoUrl: "https://youtu.be/a" } })).status, 403);

  assert.equal((await call("/lectures/save", { form: { ...input, videoUrl: "https://youtu.be/a" } })).status, 303);
  const [doc] = (await db.collection("lectures").get()).docs;
  assert.equal(doc.data().published, true);
  await call("/lectures/publish", { form: { token, id: doc.id, published: "0" } });
  assert.equal((await doc.ref.get()).data().published, false);
  assert.equal((await call(`/lectures/delete?id=${doc.id}`)).status, 200); // trang xác nhận, chưa xóa
  assert.equal((await doc.ref.get()).exists, true);
  await call("/lectures/delete", { form: { token, id: doc.id } });
  assert.equal((await doc.ref.get()).exists, false);
});

test("thêm và sửa tài khoản", async () => {
  const token = (await call("/users")).body.match(/name="token" value="(\w+)"/)[1];
  const input = { token, email: "moi@example.com", name: "Người <mới>", password: "12345" };
  assert.equal((await call("/users/create", { form: input })).status, 400);
  assert.equal((await call("/users/create", { form: { ...input, token: "x", password: "mat-khau-1" } })).status, 403);
  assert.equal((await call("/users/create", { form: { ...input, password: "mat-khau-1" } })).status, 303);
  const { uid } = await auth.getUserByEmail("moi@example.com");

  const again = await call("/users/create", { form: { ...input, password: "mat-khau-1" } });
  assert.equal(again.status, 400);
  assert.ok(again.body.includes("Email này đã có tài khoản") && again.body.includes("Người &#60;mới&#62;"));
  assert.ok(!again.body.includes("mat-khau-1"), "không điền lại mật khẩu");

  assert.equal((await call("/users/update", { form: { token, uid, name: "Tên khác", password: "mat-khau-2" } })).status, 303);
  assert.equal((await auth.getUser(uid)).displayName, "Tên khác");
  assert.ok((await call("/users?q=" + encodeURIComponent("tên khác"))).body.includes("moi@example.com"), "tìm theo tên");
  const signIn = (password) => fetch(`http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=x`,
    { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ email: "moi@example.com", password }) });
  assert.equal((await signIn("mat-khau-1")).status, 400);
  assert.equal((await signIn("mat-khau-2")).status, 200);
});
