"use strict";
// Chạy bằng: npm test (tự bật Auth + Firestore emulator, project demo-signbridge)
const test = require("node:test");
const assert = require("node:assert");
const http = require("node:http");
const admin = require("firebase-admin");
const { createServer, firebaseOptions } = require("./server");
const { periodStats, learningStats } = require("./stats");

delete process.env.GOOGLE_APPLICATION_CREDENTIALS; // test không bao giờ được chạm project thật
admin.initializeApp(firebaseOptions(process.env));
const auth = admin.auth(), db = admin.firestore();
const server = createServer({ auth, db, project: "demo-signbridge", real: false });
test.before(() => new Promise((done) => server.listen(0, "127.0.0.1", done)));
test.after(async () => { server.close(); await admin.app().delete(); });

function call(path, { form, headers = {} } = {}) {
  const host = `127.0.0.1:${server.address().port}`;
  return new Promise((resolve, reject) => {
    const req = http.request(`http://${host}${path}`, {
      method: form ? "POST" : "GET",
      headers: { ...(form && { origin: `http://${host}`, "content-type": "application/x-www-form-urlencoded" }), ...headers },
    }, (res) => {
      let body = "";
      res.on("data", (c) => (body += c)).on("end", () => resolve({ status: res.statusCode, body }));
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
  assert.match(home.body, /<dt>Người dùng<\/dt><dd>2</);
  assert.match(home.body, /<dt>Hội thoại<\/dt><dd>2</);
  assert.equal((await call("/font/regular")).status, 200);
  const list = await call("/users");
  for (const { body } of [home, list]) {
    assert.ok(body.includes("x&#34;&#62;&#60;b&#62;") && !body.includes(uid), "dữ liệu user phải được escape");
  }
  assert.equal((await call("/stats?range=365")).status, 200);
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
});

test("không trộn service account với Emulator", () => {
  assert.throws(() => firebaseOptions({ GOOGLE_APPLICATION_CREDENTIALS: "k.json", FIRESTORE_EMULATOR_HOST: "x" }));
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
  const signIn = (password) => fetch(`http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=x`,
    { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ email: "moi@example.com", password }) });
  assert.equal((await signIn("mat-khau-1")).status, 400);
  assert.equal((await signIn("mat-khau-2")).status, 200);
});
