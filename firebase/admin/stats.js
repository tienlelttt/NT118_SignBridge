"use strict";
// Gộp số liệu từ dữ liệu app đã lưu. Hàm thuần, không gọi Firebase.

const DAY = 86_400_000;
const PASS_PERCENT = 80; // như Course.PASS_PERCENT trong app

const dayKey = (time) => new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh" }).format(new Date(time));
const shiftDay = (key, n) => new Date(Date.parse(key) + n * DAY).toISOString().slice(0, 10);
const shiftMonth = (key, n) => new Date(Date.UTC(+key.slice(0, 4), +key.slice(5, 7) - 1 + n, 1)).toISOString().slice(0, 7);
const lastActive = (u) => u.metadata.lastRefreshTime || u.metadata.lastSignInTime;
const sum = (list) => list.reduce((a, b) => a + b, 0);

const RANGES = {
  7: { length: 7, unit: "day", bins: [[1, "1 ngày"], [3, "2–3 ngày"], [5, "4–5 ngày"], [7, "6–7 ngày"]] },
  30: { length: 30, unit: "day", bins: [[1, "1 ngày"], [3, "2–3 ngày"], [7, "4–7 ngày"], [15, "8–15 ngày"], [31, "16–30 ngày"]] },
  365: { length: 12, unit: "month", bins: [[1, "1 ngày"], [7, "2–7 ngày"], [30, "8–30 ngày"], [100, "31–100 ngày"], [366, "Trên 100 ngày"]] },
  all: { unit: "month", bins: [[1, "1 ngày"], [7, "2–7 ngày"], [30, "8–30 ngày"], [100, "31–100 ngày"], [Infinity, "Trên 100 ngày"]] },
};

/** uid -> các ngày người đó có dùng app: đăng ký, lần mở gần nhất, ngày học, ngày lưu hội thoại. */
function activeDays({ users, daily, conversations }) {
  const days = new Map(users.map((u) => [u.uid, new Set()]));
  const add = (uid, time) => time && days.get(uid)?.add(dayKey(time));
  for (const u of users) {
    add(u.uid, u.metadata.creationTime);
    add(u.uid, lastActive(u));
  }
  for (const d of daily) days.get(d.uid)?.add(d.id);
  for (const c of conversations) add(c.uid, c.createdAt);
  return days;
}

/** Số tháng từ hoạt động đầu tiên đến tháng last (tính cả hai đầu). */
function monthsSinceStart(perUserDays, last) {
  const first = [...perUserDays.values()].flatMap((days) => [...days]).reduce((a, b) => (a < b ? a : b), last).slice(0, 7);
  return (+last.slice(0, 4) - +first.slice(0, 4)) * 12 + +last.slice(5) - +first.slice(5) + 1;
}

/** Số liệu 7 ngày, 30 ngày (cột theo ngày), 12 tháng hoặc từ khi phát hành (cột theo tháng), kèm kỳ liền trước để so sánh. */
function periodStats(data, range, now = Date.now()) {
  const { unit, bins } = RANGES[range];
  const userDays = activeDays(data);
  const [shift, size] = unit === "day" ? [shiftDay, 10] : [shiftMonth, 7];
  const last = dayKey(now).slice(0, size);
  const length = RANGES[range].length ?? monthsSinceStart(userDays, last);
  const keys = Array.from({ length }, (_, i) => shift(last, i - length + 1));
  const current = new Set(keys);
  const previous = new Set(keys.map((k) => shift(k, -length)));
  const active = new Map(keys.map((k) => [k, new Set()]));
  const signups = new Map(keys.map((k) => [k, 0]));

  const perUser = [];
  let prevActive = 0;
  for (const [uid, days] of userDays) {
    let inPeriod = 0, before = false;
    for (const day of days) {
      const key = day.slice(0, size);
      if (current.has(key)) {
        inPeriod++;
        active.get(key).add(uid);
      } else if (previous.has(key)) before = true;
    }
    if (inPeriod) perUser.push(inPeriod);
    if (before) prevActive++;
  }

  let prevSignups = 0;
  const created = data.users.map((u) => dayKey(u.metadata.creationTime).slice(0, size));
  for (const key of created) {
    if (current.has(key)) signups.set(key, signups.get(key) + 1);
    else if (previous.has(key)) prevSignups++;
  }

  const inPeriod = (day) => current.has(day.slice(0, size));
  const studied = data.daily.filter((d) => inPeriod(d.id));
  const talked = data.conversations.filter((c) => c.createdAt && inPeriod(dayKey(c.createdAt)));
  return {
    unit,
    buckets: keys.map((key) => ({ key, active: active.get(key).size, signups: signups.get(key), total: created.filter((c) => c <= key).length })),
    active: perUser.length,
    prevActive,
    signups: sum([...signups.values()]),
    prevSignups,
    avgDays: perUser.length ? sum(perUser) / perUser.length : 0,
    returning: perUser.filter((n) => n > 1).length,
    frequency: bins.map(([max, label], i) => ({ label, n: perUser.filter((n) => n <= max && n > (bins[i - 1]?.[0] ?? 0)).length })),
    conversations: talked.length,
    points: sum(studied.map((d) => d.points || 0)),
    learners: new Set(studied.map((d) => d.uid)).size,
    talkers: new Set(talked.map((c) => c.uid)).size,
  };
}

const average = (list) => (list.length ? Math.round(sum(list) / list.length) : null);

/** Bài nào ít người làm / điểm thấp, ký hiệu nào khó: để quyết định cải thiện gì tiếp theo. */
function learningStats({ lessons, signs }) {
  return {
    lessons: new Map([...Map.groupBy(lessons, (d) => d.id)].map(([id, docs]) => [id, {
      learners: docs.length,
      avg: average(docs.map((d) => d.best)),
      passed: Math.round((docs.filter((d) => d.best >= PASS_PERCENT).length / docs.length) * 100),
    }])),
    signs: [...Map.groupBy(signs, (d) => d.id)].map(([id, docs]) => {
      const scores = docs.map((d) => d.best).filter((best) => best >= 0);
      return { id, learners: docs.length, practised: scores.length, avg: average(scores) };
    }),
  };
}

module.exports = { RANGES, dayKey, lastActive, activeDays, periodStats, learningStats };
