"use strict";
// Xuất CSV để phân tích (mở được bằng Excel, Google Sheets, pandas). Không kèm email và tên: chỉ có UID.
const { dayKey, lastActive, activeDays, learningStats } = require("./stats");

/** Ô chữ bắt đầu bằng = + - @ bị Excel hiểu là công thức nên thêm dấu nháy đơn phía trước. */
function cell(value) {
  if (value === null || value === undefined) return "";
  if (typeof value === "number") return String(value);
  const text = /^[=+\-@\t\r]/.test(value) ? `'${value}` : String(value);
  return /[",\r\n]/.test(text) ? `"${text.replaceAll('"', '""')}"` : text;
}

/** BOM ở đầu để Excel nhận đúng tiếng Việt. */
const csv = (columns, rows) => `\uFEFF${[columns, ...rows].map((row) => row.map(cell).join(",")).join("\r\n")}\r\n`;

const countBy = (list) => list.reduce((map, d) => map.set(d.uid, (map.get(d.uid) || 0) + 1), new Map());

function users(data) {
  const days = activeDays(data);
  const [conversations, lessons, signs] = [data.conversations, data.lessons, data.signs].map(countBy);
  const points = data.daily.reduce((map, d) => map.set(d.uid, (map.get(d.uid) || 0) + (d.points || 0)), new Map());
  return csv(["uid", "ngay_tao", "hoat_dong_gan_nhat", "bi_khoa", "so_ngay_dung", "tong_diem", "hoi_thoai_da_luu", "bai_da_lam", "ky_hieu_dang_on"],
    data.users.map((u) => [u.uid, dayKey(u.metadata.creationTime), lastActive(u) ? dayKey(lastActive(u)) : "", u.disabled ? 1 : 0,
      days.get(u.uid).size, points.get(u.uid) || 0, conversations.get(u.uid) || 0, lessons.get(u.uid) || 0, signs.get(u.uid) || 0]));
}

/** Mỗi dòng: một người trong một ngày có học hoặc lưu hội thoại. */
function activity(data) {
  const rows = new Map();
  const row = (uid, day) => {
    const key = `${day} ${uid}`;
    if (!rows.has(key)) rows.set(key, [day, uid, 0, 0]);
    return rows.get(key);
  };
  for (const d of data.daily) row(d.uid, d.id)[2] += d.points || 0;
  for (const c of data.conversations) if (c.createdAt) row(c.uid, dayKey(c.createdAt))[3]++;
  return csv(["ngay", "uid", "diem", "hoi_thoai_da_luu"], [...rows].sort(([a], [b]) => (a < b ? -1 : 1)).map(([, r]) => r));
}

function lessons(data, names) {
  const done = learningStats(data).lessons;
  return csv(["ma_bai", "ten_bai", "so_nguoi_lam", "diem_trung_binh", "ti_le_dat_phan_tram"],
    [...new Set([...names.keys(), ...done.keys()])].map((id) => {
      const l = done.get(id);
      return [id, names.get(id) || "", l?.learners ?? 0, l?.avg, l?.passed];
    }));
}

const signs = (data) => csv(["ky_hieu", "so_nguoi_hoc", "so_nguoi_luyen_camera", "diem_trung_binh"],
  learningStats(data).signs.map((s) => [s.id, s.learners, s.practised, s.avg]));

const EXPORTS = {
  "nguoi-dung": { label: "Người dùng", build: users },
  "hoat-dong": { label: "Hoạt động theo ngày", build: activity },
  "bai-hoc": { label: "Kết quả bài học", build: lessons },
  "ky-hieu": { label: "Kết quả ký hiệu", build: signs },
};

module.exports = { EXPORTS };
