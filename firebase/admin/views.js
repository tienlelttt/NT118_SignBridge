"use strict";
// Giao diện dashboard. Màu, bo góc, chữ Be Vietnam Pro và logo lấy theo app (SignBridge/app/src/main/res).
// Không có JavaScript phía trình duyệt, trừ nút hiện mật khẩu ở trang đăng nhập (CSP chỉ cho chạy đúng đoạn SHOW_PASSWORD).
const { dayKey, lastActive, activeDays, periodStats, learningStats } = require("./stats");
const { EXPORTS } = require("./export");

const DAY = 86_400_000;
const TZ = "Asia/Ho_Chi_Minh";

const esc = (value) => String(value).replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);
const dateTime = (value) => new Intl.DateTimeFormat("vi-VN",
  { timeZone: TZ, day: "2-digit", month: "2-digit", year: "numeric", hour: "2-digit", minute: "2-digit" })
  .format(new Date(value));
const shortDay = (key) => `${key.slice(8)}/${key.slice(5, 7)}`;
const shortMonth = (key) => `T${+key.slice(5)}/${key.slice(2, 4)}`;
const nameOf = (u) => u.email || u.uid;
const userLink = (uid) => `/user?uid=${esc(encodeURIComponent(uid))}`;
const PROVIDERS = { password: "Email / mật khẩu", "google.com": "Google" };
const percentOf = (n, total) => (total ? Math.round((n / total) * 100) : 0);

// Biểu tượng Lucide (ISC, lucide.dev), cùng bộ với app.
const ICONS = {
  grid: "M4 3h5a1 1 0 0 1 1 1v7a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1ZM15 3h5a1 1 0 0 1 1 1v3a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1ZM15 12h5a1 1 0 0 1 1 1v7a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1v-7a1 1 0 0 1 1-1ZM4 16h5a1 1 0 0 1 1 1v3a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1Z",
  bars: "M3 3v16a2 2 0 0 0 2 2h16M8 17v-5M13 17V7M18 17v-8",
  users: "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 3a4 4 0 1 0 0 8a4 4 0 1 0 0-8ZM22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75",
  video: "M4 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2ZM16 13l5.22 3.48a.5.5 0 0 0 .78-.42V7.87a.5.5 0 0 0-.75-.43L16 10.5",
  chat: "M2.992 16.342a2 2 0 0 1 .094 1.167l-1.065 3.29a1 1 0 0 0 1.236 1.168l3.413-.998a2 2 0 0 1 1.099.092 10 10 0 1 0-4.777-4.719",
  calendar: "M8 2v3M16 2v3M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2ZM3 9h18M9 15l2 2 4-4",
  hand: "M18 11V6a2 2 0 0 0-4 0M14 10V4a2 2 0 0 0-4 0v2M10 10.5V6a2 2 0 0 0-4 0v8M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15",
  bell: "M10.268 21a2 2 0 0 0 3.464 0M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326",
  list: "M8 5h13M8 12h13M8 19h13M3 5h.01M3 12h.01M3 19h.01",
  cap: "M21.42 10.922a1 1 0 0 0-.019-1.838L12.83 5.18a2 2 0 0 0-1.66 0L2.6 9.08a1 1 0 0 0 0 1.832l8.57 3.908a2 2 0 0 0 1.66 0zM22 10v6M6 12.5V16a6 3 0 0 0 12 0v-3.5",
};
const icon = (name) => `<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="${ICONS[name]}"/></svg>`;

const LOGO = `<svg class="logo" viewBox="18 18 72 72" aria-hidden="true">
<defs><linearGradient id="lg" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#4338CA"/><stop offset="1" stop-color="#0D9488"/></linearGradient></defs>
<rect x="18" y="18" width="72" height="72" rx="18" fill="url(#lg)"/>
<circle cx="50" cy="58" r="13" fill="#fff"/>
<path fill="none" stroke="#fff" stroke-width="7" stroke-linecap="round" d="M42 54 40 35M49 52V31M56 53l2-19M61 58l4-15M39 62l-9-9"/>
<path fill="none" stroke="#FDE68A" stroke-width="4" stroke-linecap="round" d="M71 46a10 10 0 0 1 0 16M76 40a17 17 0 0 1 0 28"/></svg>`;

const CSS = `
@font-face{font-family:BVP;font-weight:400;src:url(/font/regular)}
@font-face{font-family:BVP;font-weight:500;src:url(/font/medium)}
@font-face{font-family:BVP;font-weight:600 700;src:url(/font/semibold)}
:root{color-scheme:light;--primary:#2563EB;--on-container:#1D4ED8;--container:#E6EEFD;--ink:#1E2533;--muted:#5A6475;
--line:#DDE2EA;--glass:rgba(255,255,255,.78);--danger:#DC2626}
*{box-sizing:border-box;margin:0;padding:0}
body{font:15px/1.6 BVP,system-ui,sans-serif;color:var(--ink);min-height:100vh;
background:radial-gradient(40rem 30rem at 8% 0,rgba(191,219,254,.7),transparent 70%),
radial-gradient(36rem 28rem at 100% 15%,rgba(196,237,245,.6),transparent 70%),
radial-gradient(40rem 30rem at 60% 100%,rgba(218,217,253,.5),transparent 70%),
linear-gradient(#EAF2FF,#F3F6FC);background-attachment:fixed}
a{color:var(--on-container)}
.i{width:22px;height:22px;flex:none;fill:none;stroke:currentColor;stroke-width:1.75;stroke-linecap:round;stroke-linejoin:round}
.shell{display:grid;grid-template-columns:15rem minmax(0,1fr);gap:1.25rem;max-width:80rem;margin:0 auto;padding:1.25rem}
.card{background:var(--glass);border:1px solid rgba(255,255,255,.9);border-radius:20px;padding:1.25rem;
box-shadow:0 6px 24px rgba(30,58,117,.07)}
aside{display:flex;flex-direction:column;gap:1.25rem;position:sticky;top:1.25rem;height:calc(100vh - 2.5rem)}
.brand{display:flex;align-items:center;gap:.7rem}
.logo{width:44px;height:44px;flex:none}
.brand b{display:block;font-size:1.1rem;line-height:1.3}
.brand small,.muted,small{color:var(--muted)}
nav{display:flex;flex-direction:column;gap:.35rem}
nav a{display:flex;align-items:center;gap:.7rem;padding:.65rem .8rem;border-radius:12px;text-decoration:none;color:var(--muted);font-weight:500}
nav a:hover{background:#fff}
nav a[aria-current]{background:var(--container);color:var(--on-container)}
.account{margin-top:auto;display:flex;flex-direction:column;gap:.4rem;align-items:flex-start;overflow-wrap:anywhere}
.env{font-size:.8rem;padding:.6rem .8rem;border-radius:12px;background:var(--container);color:var(--on-container)}
main{display:flex;flex-direction:column;gap:1.25rem;min-width:0}
h1{font-size:1.75rem;line-height:1.3;letter-spacing:-.01em}
h2{font-size:1.1rem;line-height:1.4}
.hero{color:#fff;border-radius:20px;padding:1.5rem;display:flex;flex-wrap:wrap;gap:1.25rem;justify-content:space-between;align-items:center;
background:radial-gradient(20rem 12rem at 100% 0,rgba(255,255,255,.18),transparent 70%),linear-gradient(135deg,#1E40AF,#2563EB 55%,#0A6FB8)}
.hero dl{flex:1 1 30rem;max-width:100%;display:grid;grid-template-columns:repeat(3,1fr);gap:.75rem}
.hero dl div{background:rgba(255,255,255,.15);border:1px solid rgba(255,255,255,.25);border-radius:14px;padding:.6rem 1.1rem}
dt{font-size:.82rem}
dd{font-size:2rem;font-weight:600;line-height:1.25}
.tiles{display:grid;grid-template-columns:repeat(3,1fr);gap:1rem}.tiles.four{grid-template-columns:repeat(4,1fr)}
.tiles .card{display:grid;grid-template-columns:auto 1fr;gap:0 .9rem;align-items:center;align-content:center;padding:1rem}
.tiles .chip{grid-row:span 3;width:46px;height:46px;border-radius:14px;display:grid;place-items:center}
.tiles dt{color:var(--muted)}
.tiles dd{font-size:1.6rem}
.tiles .delta{font-size:.75rem;font-weight:400;line-height:1.4}
.up{color:#166534}.down{color:#9B1C1C}
.blue{background:#E6EEFD;color:#1D4ED8}.green{background:#E3F5EA;color:#166534}
.purple{background:#EEEBFD;color:#4C3DB8}.orange{background:#FDF1E3;color:#8A4B08}.red{background:#FDE8E8;color:#9B1C1C}
.charts{display:grid;grid-template-columns:2fr 1fr;gap:1.25rem}
.halves{display:grid;grid-template-columns:1fr 1fr;gap:1.25rem}
.plot{display:flex;align-items:flex-end;gap:2px;height:12rem;margin-top:2rem;border-bottom:1px solid var(--line)}
.col{flex:1;height:100%;display:flex;flex-direction:column;justify-content:flex-end;align-items:center;position:relative;outline-offset:2px}
.col:hover,.col:focus{background:rgba(37,99,235,.07)}
.bar{width:100%;max-width:24px;background:var(--primary);border-radius:4px 4px 0 0}
.peak{font-size:.8rem;font-weight:600}
.tip{display:none;position:absolute;bottom:calc(100% + 4px);background:var(--ink);color:#fff;border-radius:8px;
padding:.25rem .55rem;font-size:.75rem;white-space:nowrap;z-index:1}
.col:hover .tip,.col:focus .tip{display:block}
.axis{display:flex;gap:2px;font-size:.72rem;color:var(--muted);margin-top:.35rem}
.axis span{flex:1;min-width:0;display:flex;justify-content:center;white-space:nowrap}
details{margin-top:.75rem;font-size:.85rem}summary{cursor:pointer;color:var(--on-container)}
.hbar{margin-top:1rem}
.hbar p{display:flex;justify-content:space-between;gap:.5rem;font-size:.9rem}
.track{height:10px;border-radius:4px;background:var(--container);margin-top:.25rem}
.track i{display:block;height:100%;border-radius:4px;background:var(--primary)}
.head{display:flex;justify-content:space-between;align-items:center;gap:1rem;flex-wrap:wrap;margin-bottom:.5rem}
.tabs{display:flex;flex-direction:row;gap:.25rem;background:var(--glass);border-radius:14px;padding:.25rem}
.tabs a{padding:.4rem 1rem;border-radius:11px;text-decoration:none;color:var(--muted);font-weight:500}
.tabs a[aria-current]{background:var(--primary);color:#fff}
.scroll{overflow-x:auto}
table{border-collapse:collapse;width:100%}
th{text-align:left;font-size:.78rem;font-weight:600;color:var(--muted);padding:.55rem .6rem;border-bottom:1px solid var(--line);white-space:nowrap}
td{padding:.7rem .6rem;border-bottom:1px solid var(--line);vertical-align:middle;overflow-wrap:anywhere}
tbody tr:last-child td{border-bottom:0}.date{overflow-wrap:normal}
tbody tr:hover{background:rgba(230,238,253,.5)}
.who{display:flex;align-items:center;gap:.7rem;min-width:14rem;line-height:1.4}
.who small{display:block;font-size:.75rem}
.avatar{width:38px;height:38px;flex:none;border-radius:50%;display:grid;place-items:center;font-weight:600}
.pill{display:inline-block;border-radius:999px;padding:.15rem .65rem;font-size:.78rem;font-weight:500;white-space:nowrap}
.actions{display:flex;gap:.4rem;justify-content:flex-end;flex-wrap:wrap;align-items:center}
.actions.start{justify-content:flex-start;margin-top:.75rem}
td .actions{flex-wrap:nowrap;justify-content:flex-start}td .btn{padding:.45rem .6rem}
.btn{font:500 .85rem/1.4 BVP,system-ui,sans-serif;border:0;border-radius:12px;padding:.5rem .9rem;cursor:pointer;
background:var(--container);color:var(--on-container);text-decoration:none;white-space:nowrap;display:inline-block}
.btn:hover{filter:brightness(.95)}
.btn.primary{background:var(--primary);color:#fff}
.btn.soft-danger{background:#FDE8E8;color:#9B1C1C}
.btn.danger{background:var(--danger);color:#fff}
.field{display:flex;flex-direction:column;gap:.25rem;font-size:.85rem;font-weight:500}
input,select,textarea{font:400 .95rem/1.4 BVP,system-ui,sans-serif;color:var(--ink);background:#E8ECF2;border:0;border-radius:12px;
padding:.6rem .8rem;width:100%;min-width:0}
input[type=checkbox]{width:auto}
select{appearance:none;padding-right:2.4rem;background:linear-gradient(45deg,transparent 50%,var(--muted) 50%) right 1.2rem center/6px 6px no-repeat,
linear-gradient(-45deg,transparent 50%,var(--muted) 50%) right .85rem center/6px 6px no-repeat,#E8ECF2}
:focus-visible{outline:2px solid var(--primary);outline-offset:2px}
.search{display:flex;gap:.5rem;flex-wrap:wrap;margin-bottom:.75rem}.search input{flex:1 1 14rem}.search select{width:auto}
.form{display:grid;gap:.9rem;margin-top:.9rem}
.error{background:#FDE8E8;color:#9B1C1C;border-radius:12px;padding:.6rem .8rem}
.center{min-height:100vh;display:grid;place-items:center;padding:1.25rem}.center .dialog{margin:0}
.login{display:grid;grid-template-columns:1fr 1fr;width:100%;max-width:58rem;padding:.75rem;border-radius:28px;background:#fff;box-shadow:0 24px 64px rgba(30,58,117,.14)}
.login .side{color:#fff;border-radius:20px;padding:1.75rem;display:flex;flex-direction:column;justify-content:space-between;gap:1rem;
background:radial-gradient(18rem 18rem at 50% 46%,rgba(147,197,253,.35),transparent 70%),linear-gradient(160deg,#1E3A8A,#1D4ED8 60%,#0F766E)}
.login .name{display:flex;align-items:center;gap:.6rem;font-size:1.1rem;font-weight:600}.login .name .logo{width:40px;height:40px}.login .logo rect{fill:rgba(255,255,255,.18)}
.login .hand{width:min(100%,19rem);margin:0 auto}
.login .side h2{font-size:1.35rem;line-height:1.4;text-wrap:balance}
.login .main{padding:2.5rem 3rem;display:flex;flex-direction:column;gap:.35rem;justify-content:center}
.login .form{gap:1.1rem;margin-top:1.5rem}.login .field{gap:.4rem}
.login input{padding:.8rem 1rem;background:#fff;border:1px solid #C3CBD8}.login input:focus{border-color:var(--primary)}
.password{position:relative}.password input{padding-right:3.4rem}.password input::-ms-reveal{display:none}
.eye{position:absolute;right:.2rem;bottom:.2rem;width:2.75rem;height:2.75rem;display:grid;place-items:center;border:0;border-radius:10px;background:none;color:var(--muted);cursor:pointer}
.eye[hidden],.eye[aria-pressed=false] .off{display:none}
.login .btn{padding:.85rem 1rem;font-size:1rem;margin-top:.4rem}
.login .env{margin-top:1.5rem;text-align:center;background:none;padding:0;color:var(--muted)}
.env.real{background:none;padding:0;color:var(--muted);font-size:.7rem;text-align:right}
.dialog{max-width:28rem;margin:3rem auto;display:flex;flex-direction:column;gap:.9rem;width:100%}
@media(max-width:1100px){.tiles.four{grid-template-columns:1fr 1fr}.charts,.halves{grid-template-columns:1fr}}
@media(max-width:760px){.tiles{grid-template-columns:1fr}.tiles.six{grid-template-columns:1fr 1fr}.shell{grid-template-columns:1fr}aside{position:static;height:auto}nav{flex-direction:row;flex-wrap:wrap}.account{margin-top:0}}
@media(max-width:760px){.login{grid-template-columns:1fr;max-width:28rem}.login .main{padding:1.75rem 1.25rem 1.25rem}.login .side{padding:1.1rem}.login .hand,.login .side h2{display:none}.hero dl div{padding:.6rem .7rem}}
`;

const page = (title, body) => `<!DOCTYPE html>
<html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>${esc(title)}</title><style>${CSS}</style></head><body>${body}</body></html>`;

const NAV = [["/", "Tổng quan", "grid"], ["/stats", "Thống kê", "bars"], ["/learning", "Học tập", "cap"],
  ["/lectures", "Bài giảng", "video"], ["/users", "Người dùng", "users"], ["/notify", "Thông báo", "bell"], ["/logs", "Nhật ký", "list"]];

const environment = ({ project, real }) =>
  `<p class="env${real ? " real" : ""}">${real ? "Project thật" : `Dữ liệu thử (Emulator)<br>${esc(project)}`}</p>`;

function layout(ctx, title, active, content) {
  const links = NAV.map(([href, label, name]) =>
    `<a href="${href}"${active === href ? ' aria-current="page"' : ""}>${icon(name)}${label}</a>`).join("");
  return page(`${title} · SignBridge admin`, `<div class="shell">
<aside class="card"><div class="brand">${LOGO}<div><b>SignBridge</b><small>Quản trị</small></div></div>
<nav aria-label="Trang">${links}</nav>
<div class="account"><small>${esc(ctx.admin)}</small>${post(ctx, "/logout", {}, "Đăng xuất", ctx.admin)}</div>
${environment(ctx)}
</aside><main>${content}</main></div>`);
}

/** Nút thực hiện thao tác ghi: form POST kèm token chống CSRF. */
function post({ token }, action, fields, label, name, className = "") {
  const hidden = Object.entries({ token, ...fields })
    .map(([key, value]) => `<input type="hidden" name="${key}" value="${esc(value)}">`).join("");
  return `<form method="post" action="${action}">${hidden}
<button class="btn ${className}" aria-label="${esc(`${label} ${name}`)}">${esc(label)}</button></form>`;
}

const header = (title, note, side = "") =>
  `<header class="head"><div><h1>${title}</h1><p class="muted">${note}</p></div>${side}</header>`;

const table = (columns, rows, empty) => `<div class="scroll"><table><thead><tr>${columns.map((c) =>
  `<th scope="col">${c}</th>`).join("")}</tr></thead>
<tbody>${rows.join("") || `<tr><td colspan="${columns.length}">${empty}</td></tr>`}</tbody></table></div>`;

const AVATAR_TONES = ["blue", "green", "purple", "orange"];
const avatar = (u) => `<span class="avatar ${AVATAR_TONES[[...u.uid].reduce((n, c) => n + c.charCodeAt(0), 0) % 4]}" aria-hidden="true">${esc([...nameOf(u)][0].toUpperCase())}</span>`;
const statusPill = (u) => (u.disabled ? '<span class="pill red">✕ Bị khóa</span>' : '<span class="pill green">✓ Hoạt động</span>');
const providers = (u) => u.providerData.map((p) => `<span class="pill blue">${esc(PROVIDERS[p.providerId] || p.providerId)}</span>`).join(" ") || "—";

const lockButton = (ctx, u, back) => post(ctx, "/lock", { uid: u.uid, disabled: u.disabled ? 0 : 1, back },
  u.disabled ? "Mở khóa" : "Khóa", nameOf(u));
const deleteLink = (u) => `<a class="btn soft-danger" href="/delete?uid=${esc(encodeURIComponent(u.uid))}" aria-label="${esc(`Xóa ${nameOf(u)}`)}">Xóa…</a>`;

function userTable(ctx, users, withActions, empty = "Chưa có người dùng.") {
  const rows = users.map((u) => {
    const active = lastActive(u);
    return `<tr><td><div class="who">${avatar(u)}<span><a href="${userLink(u.uid)}">${esc(u.email || "(không có email)")}</a><small>${esc(u.displayName || u.uid)}</small></span></div></td>
<td>${providers(u)}</td>
<td class="date">${dateTime(u.metadata.creationTime)}</td>
<td class="date">${active ? dateTime(active) : "Chưa đăng nhập"}</td>
<td>${statusPill(u)}</td>
${withActions ? `<td><div class="actions">${lockButton(ctx, u, "")}${deleteLink(u)}</div></td>` : ""}</tr>`;
  });
  return table(["Người dùng", "Đăng nhập bằng", "Ngày tạo", "Hoạt động gần nhất", "Trạng thái", ...(withActions ? ["Thao tác"] : [])], rows, empty);
}

/** Biểu đồ cột một chuỗi số liệu; items: [{label, short, value}]. */
function columns(title, note, items, unit) {
  const max = Math.max(1, ...items.map((i) => i.value));
  const peak = items.findLastIndex((i) => i.value === max);
  const step = Math.ceil(items.length / 7);
  const bars = items.map(({ label, value }, i) => `<div class="col" tabindex="0" aria-label="${label}: ${value} ${unit}">
<span class="tip">${label}: <b>${value}</b> ${unit}</span>${i === peak ? `<span class="peak">${value}</span>` : ""}
<span class="bar" style="height:${(value / max) * 90}%"></span></div>`);
  return `<section class="card"><h2>${title}</h2><p class="muted">${note}</p>
${items.some((i) => i.value) ? "" : "<p>Chưa có dữ liệu trong khoảng này.</p>"}
<div class="plot">${bars.join("")}</div>
<div class="axis" aria-hidden="true">${items.map(({ short }, i) => `<span>${(items.length - 1 - i) % step ? "" : short}</span>`).join("")}</div>
<details><summary>Xem bảng số</summary>${table(["Thời gian", unit], items.map((i) => `<tr><td>${i.label}</td><td>${i.value}</td></tr>`), "")}</details></section>`;
}

/** Thanh ngang; items: [{label, n}], phần trăm tính trên total. */
function hbars(title, note, items, total) {
  return `<section class="card"><h2>${title}</h2><p class="muted">${note}</p>${items.map(({ label, n }) => `
<div class="hbar"><p><span>${esc(label)}</span><b>${n} <small>(${percentOf(n, total)}%)</small></b></p>
<div class="track"><i style="width:${percentOf(n, total)}%"></i></div></div>`).join("") || "<p>Chưa có dữ liệu.</p>"}</section>`;
}

function providerChart(users) {
  const ids = [...new Set(["password", "google.com", ...users.flatMap((u) => u.providerData.map((p) => p.providerId))])];
  return hbars("Cách đăng nhập", "Một người có thể liên kết nhiều cách", ids.map((id) => (
    { label: PROVIDERS[id] || id, n: users.filter((u) => u.providerData.some((p) => p.providerId === id)).length })), users.length);
}

const buckets = (stats, field) => stats.buckets.map((b) => (stats.unit === "day"
  ? { label: shortDay(b.key), short: shortDay(b.key), value: b[field] }
  : { label: `Tháng ${+b.key.slice(5)}/${b.key.slice(0, 4)}`, short: shortMonth(b.key), value: b[field] }));

const stat = (label, value) => `<div><dt>${label}</dt><dd>${value}</dd></div>`;
const tile = (label, value, name, tone, extra = "") =>
  `<div class="card"><span class="chip ${tone}">${icon(name)}</span><dt>${label}</dt><dd>${value}</dd>${extra}</div>`;
const delta = (now, before) => {
  const d = now - before;
  return `<dd class="delta ${d > 0 ? "up" : d < 0 ? "down" : ""}">${d > 0 ? `▲ ${d}` : d < 0 ? `▼ ${-d}` : "="} so với kỳ trước</dd>`;
};

/** Giờ đọc số liệu và link đọc lại (server nhớ tạm để đỡ tốn hạn mức). */
const freshness = (data, href) => `<p class="muted">Số liệu lúc ${dateTime(data.at)} · <a href="${href}">Tải số liệu mới</a></p>`;

/** App không lưu ngày phát hành nên lấy ngày tạo của tài khoản đầu tiên còn tồn tại. */
function sinceFirst(users) {
  const [first] = oldest(users);
  return first ? `Từ tài khoản đầu tiên (${dateTime(first.metadata.creationTime)}) đến nay` : "Chưa có tài khoản nào";
}
const oldest = (users) => [...users].sort((a, b) => new Date(a.metadata.creationTime) - new Date(b.metadata.creationTime));

function overviewPage(ctx, data) {
  const { users } = data;
  const week = periodStats(data, 7);
  const month = periodStats(data, 30);
  const all = periodStats(data, "all");
  const newest = oldest(users).reverse().slice(0, 5);
  return layout(ctx, "Tổng quan", "/", `
<header class="hero"><div><h1>Tổng quan</h1><p>Tình hình người dùng và dữ liệu học của SignBridge</p></div>
<dl>${stat("Người dùng", users.length)}${stat("Hoạt động 7 ngày", week.active)}${stat("Đang bị khóa", users.filter((u) => u.disabled).length)}</dl></header>
${freshness(data, "/?fresh=1")}
<dl class="tiles four">
${tile("Hội thoại", data.conversations.length, "chat", "blue")}
${tile("Ngày học", data.daily.length, "calendar", "green")}
${tile("Ký hiệu đang ôn", data.signs.length, "hand", "purple")}
${tile("Bài đã làm", data.lessons.length, "cap", "orange")}
</dl>
<div class="charts">${columns("Người hoạt động", '30 ngày gần nhất · <a href="/stats?range=30">xem thống kê</a>', buckets(month, "active"), "người")}${providerChart(users)}</div>
${columns("Tổng số người dùng từ khi phát hành", `${sinceFirst(users)} · <a href="/stats?range=all">xem thống kê từ đầu</a>`, buckets(all, "total"), "người")}
<section class="card"><div class="head"><h2>Người dùng mới nhất</h2><a class="btn" href="/users">Xem tất cả</a></div>${userTable(ctx, newest, false)}</section>`);
}

const exportCard = `<section class="card"><h2>Xuất dữ liệu (CSV)</h2>
<p class="muted">Toàn bộ số liệu từ khi phát hành, mở được bằng Excel hoặc Google Sheets. Không kèm email và tên, chỉ có mã người dùng (UID).</p>
<div class="actions start">${Object.entries(EXPORTS).map(([kind, { label }]) => `<a class="btn" href="/export?kind=${kind}">${label}</a>`).join("")}</div></section>`;

const RANGE_LABELS = { 7: "7 ngày", 30: "30 ngày", 365: "12 tháng", all: "Từ khi phát hành" };

function statsPage(ctx, data, range) {
  const s = periodStats(data, range);
  const all = range === "all";
  const per = s.unit === "day" ? "ngày" : "tháng";
  const tabs = `<nav class="tabs" aria-label="Khoảng thời gian">${Object.entries(RANGE_LABELS).map(([key, label]) =>
    `<a href="/stats?range=${key}"${key === range ? ' aria-current="page"' : ""}>${label}</a>`).join("")}</nav>`;
  return layout(ctx, "Thống kê", "/stats", `
${header("Thống kê sử dụng", all ? sinceFirst(data.users) : `${RANGE_LABELS[range]} gần nhất, so với ${RANGE_LABELS[range]} liền trước`, tabs)}
${freshness(data, `/stats?range=${range}&amp;fresh=1`)}
<dl class="tiles six">
${tile("Người hoạt động", s.active, "users", "blue", all ? "" : delta(s.active, s.prevActive))}
${tile(all ? "Tổng tài khoản" : "Đăng ký mới", s.signups, "users", "green", all ? "" : delta(s.signups, s.prevSignups))}
${tile("Ngày dùng / người", s.avgDays.toFixed(1), "calendar", "purple")}
${tile("Quay lại từ 2 ngày", `${percentOf(s.returning, s.active)}%`, "calendar", "orange")}
${tile("Hội thoại đã lưu", s.conversations, "chat", "blue")}
${tile("Điểm luyện tập", s.points, "cap", "green")}
</dl>
${all ? columns("Tổng số người dùng", "Cộng dồn đến cuối mỗi tháng, chỉ tính tài khoản còn tồn tại", buckets(s, "total"), "người") : ""}
${columns(`Người hoạt động theo ${per}`, "Số người khác nhau có dùng app", buckets(s, "active"), "người")}
<div class="halves">${columns(`Đăng ký mới theo ${per}`, "Tài khoản tạo mới", buckets(s, "signups"), "tài khoản")}
${hbars("Tần suất sử dụng", "Mỗi người dùng app bao nhiêu ngày trong kỳ", s.frequency, s.active)}</div>
${hbars("Tính năng được dùng", "Tỉ lệ trên số người hoạt động trong kỳ",
    [{ label: "Học và luyện tập", n: s.learners }, { label: "Lưu hội thoại", n: s.talkers }], s.active)}
${exportCard}
${all ? `<section class="card"><h2>10 người dùng đầu tiên</h2>${userTable(ctx, oldest(data.users).slice(0, 10), false)}</section>` : ""}
<p class="muted">Một người được tính là hoạt động trong ngày nếu đăng ký, học, lưu hội thoại hoặc đó là lần mở app gần nhất.
Dùng app mà không đăng nhập thì không đo được. Ngày cũ có thể thấp hơn thực tế vì chỉ lưu lần mở gần nhất.</p>`);
}

function learningPage(ctx, data, lessonNames) {
  const { lessons, signs } = learningStats(data);
  const ids = [...new Set([...lessonNames.keys(), ...lessons.keys()])];
  const done = [...lessons].sort((a, b) => a[1].avg - b[1].avg);
  const hardest = signs.filter((s) => s.practised).sort((a, b) => a.avg - b.avg || b.practised - a.practised).slice(0, 10);
  const popular = [...signs].sort((a, b) => b.learners - a.learners).slice(0, 8);
  const sign = (id) => esc(id.replaceAll("_", " "));
  const lesson = (id) => esc(lessonNames.get(id) || id);
  return layout(ctx, "Học tập", "/learning", `
${header("Học tập", "Bài nào khó, ký hiệu nào cần cải thiện (tính từ trước đến nay)")}
${freshness(data, "/learning?fresh=1")}
<dl class="tiles">
${tile("Bài điểm thấp nhất", done.length ? lesson(done[0][0]) : "—", "cap", "red")}
${tile("Bài chưa ai làm", ids.filter((id) => !lessons.has(id)).length, "cap", "orange")}
${tile("Ký hiệu khó nhất", hardest.length ? sign(hardest[0].id) : "—", "hand", "purple")}
</dl>
<section class="card"><h2>Kết quả theo bài trong lộ trình</h2>${table(["Bài", "Người đã làm", "Điểm trung bình", "Tỉ lệ đạt (≥80)"],
    ids.map((id) => {
      const l = lessons.get(id);
      return `<tr><td>${esc(id)} · ${lesson(id)}</td><td>${l?.learners ?? 0}</td>
<td>${l ? `${l.avg}<div class="track"><i style="width:${l.avg}%"></i></div>` : "—"}</td><td>${l ? `${l.passed}%` : "—"}</td></tr>`;
    }), "Chưa có dữ liệu.")}</section>
<div class="halves"><section class="card"><h2>10 ký hiệu điểm thấp nhất</h2><p class="muted">Nên xem lại video mẫu hoặc thu thêm dữ liệu</p>
${table(["Ký hiệu", "Điểm TB", "Người đã luyện"], hardest.map((s) => `<tr><td>${sign(s.id)}</td><td>${s.avg}</td><td>${s.practised}</td></tr>`), "Chưa ai luyện.")}</section>
${hbars("Ký hiệu được học nhiều nhất", "Tỉ lệ trên tổng số người dùng",
    popular.map((s) => ({ label: s.id.replaceAll("_", " "), n: s.learners })), data.users.length)}</div>`);
}

/** draft: email và tên đang điền khi thêm bị lỗi (không điền lại mật khẩu). */
function usersPage(ctx, users, { q, status, add }, draft = {}, error = "") {
  const needle = q.trim().toLowerCase();
  const found = users.filter((u) => (!needle || [u.email, u.displayName, u.uid].some((text) => text?.toLowerCase().includes(needle)))
    && (status !== "disabled" || u.disabled) && (status !== "active" || !u.disabled));
  const option = (value, label) => `<option value="${value}"${status === value ? " selected" : ""}>${label}</option>`;
  return layout(ctx, "Người dùng", "/users", `
${header("Người dùng", `${found.length} / ${users.length} tài khoản`,
    add ? "" : '<a class="btn primary" href="/users?add=1">+ Thêm tài khoản</a>')}
${add ? `<section class="card"><h2>Thêm tài khoản</h2>
<form class="form" method="post" action="/users/create">
<input type="hidden" name="token" value="${ctx.token}">
${error ? `<p class="error" role="alert">${esc(error)}</p>` : ""}
<label class="field">Email<input name="email" type="email" required autofocus maxlength="200" value="${esc(draft.email || "")}"></label>
<label class="field">Tên hiển thị (không bắt buộc)<input name="name" maxlength="100" value="${esc(draft.name || "")}"></label>
<label class="field">Mật khẩu (ít nhất 6 ký tự)<input name="password" type="password" required minlength="6" maxlength="100" autocomplete="new-password"></label>
<div class="actions"><a class="btn" href="/users">Hủy</a><button class="btn primary">Tạo tài khoản</button></div>
</form></section>` : ""}
<section class="card"><form class="search" method="get" action="/users" role="search">
<input type="search" name="q" value="${esc(q)}" placeholder="Tìm theo email, tên hoặc UID" aria-label="Tìm theo email, tên hoặc UID">
<select name="status" aria-label="Trạng thái">${option("", "Mọi trạng thái")}${option("active", "Đang hoạt động")}${option("disabled", "Bị khóa")}</select>
<button class="btn primary">Tìm</button></form>
${userTable(ctx, found, true, "Không tìm thấy người dùng.")}</section>`);
}

/** data chỉ chứa dữ liệu của user này. */
function userPage(ctx, user, data, profile, lessonNames) {
  const days = activeDays({ ...data, users: [user] }).get(user.uid);
  const points = new Map(data.daily.map((d) => [d.id, d.points || 0]));
  const recent = Array.from({ length: 30 }, (_, i) => dayKey(Date.now() - (29 - i) * DAY));
  const scores = [...data.lessons].sort((a, b) => a.id.localeCompare(b.id));
  return layout(ctx, "Chi tiết người dùng", "/users", `
<p><a href="/users">← Danh sách người dùng</a></p>
<section class="card head"><div class="who">${avatar(user)}<span><b>${esc(user.email || "(không có email)")}</b>
<small>${esc(user.displayName || "Chưa đặt tên")} · ${esc(user.uid)}</small></span></div>
<div class="actions">${statusPill(user)}${providers(user)}${lockButton(ctx, user, "user")}${deleteLink(user)}</div></section>
<p class="muted">Tạo ngày ${dateTime(user.metadata.creationTime)} · Hoạt động gần nhất ${lastActive(user) ? dateTime(lastActive(user)) : "chưa đăng nhập"}
· Mục tiêu ${esc(profile.goal ?? "—")} điểm/ngày</p>
<section class="card"><h2>Sửa tài khoản</h2>
<form class="form" method="post" action="/users/update">
<input type="hidden" name="token" value="${ctx.token}"><input type="hidden" name="uid" value="${esc(user.uid)}">
<label class="field">Tên hiển thị<input name="name" maxlength="100" value="${esc(user.displayName || "")}"></label>
<label class="field">Mật khẩu mới (để trống nếu không đổi)<input name="password" type="password" minlength="6" maxlength="100" autocomplete="new-password"></label>
<div class="actions"><button class="btn primary">Lưu thay đổi</button></div>
</form></section>
<dl class="tiles four">
${tile("Ngày hoạt động (30 ngày)", recent.filter((d) => days.has(d)).length, "calendar", "green")}
${tile("Hội thoại đã lưu", data.conversations.length, "chat", "blue")}
${tile("Ký hiệu đang ôn", data.signs.length, "hand", "purple")}
${tile("Bài đã làm", data.lessons.length, "cap", "orange")}
</dl>
<div class="charts">${columns("Điểm luyện tập", "30 ngày gần nhất",
    recent.map((d) => ({ label: shortDay(d), short: shortDay(d), value: points.get(d) || 0 })), "điểm")}
<section class="card"><h2>Điểm theo bài</h2>${table(["Bài", "Cao nhất"],
    scores.map((l) => `<tr><td>${esc(lessonNames.get(l.id) || l.id)}</td><td>${esc(l.best)}</td></tr>`), "Chưa làm bài nào.")}</section></div>`);
}

function confirmPage(ctx, title, active, subject, warning, button, cancel) {
  return layout(ctx, "Xác nhận", active, `<section class="card dialog"><h1>${title}</h1>
<p>${subject}</p><p>${warning}</p><div class="actions"><a class="btn" href="${cancel}">Hủy</a>${button}</div></section>`);
}

const confirmUserPage = (ctx, user) => confirmPage(ctx, "Xóa tài khoản?", "/users",
  `<b>${esc(nameOf(user))}</b><br><small>${esc(user.uid)}</small>`,
  "Hội thoại, tiến độ học và tài khoản đăng nhập sẽ bị xóa vĩnh viễn, không hoàn tác được.",
  post(ctx, "/delete", { uid: user.uid }, "Xóa vĩnh viễn", nameOf(user), "danger"), "/users");

const confirmLecturePage = (ctx, lecture) => confirmPage(ctx, "Xóa bài giảng?", "/lectures",
  `<b>${esc(lecture.title)}</b>`, "Bài giảng sẽ bị xóa khỏi danh sách. Video gốc trên YouTube hoặc máy chủ khác không bị ảnh hưởng.",
  post(ctx, "/lectures/delete", { id: lecture.id }, "Xóa bài giảng", lecture.title, "danger"), "/lectures");

/** lecture: giá trị đang điền (rỗng khi thêm mới). */
function lecturesPage(ctx, lectures, lessonNames, lecture = {}, error = "") {
  const rows = lectures.map((l) => `<tr>
<td><b>${esc(l.title)}</b><br><small>${esc(l.description || "")}</small></td>
<td>${l.lessonId ? esc(lessonNames.get(l.lessonId) || l.lessonId) : "Bài học thêm"}</td>
<td><a href="${esc(l.videoUrl)}" target="_blank" rel="noopener noreferrer">Xem video</a></td>
<td>${l.published ? '<span class="pill green">✓ Đã đăng</span>' : '<span class="pill orange">Bản nháp</span>'}</td>
<td><div class="actions">${post(ctx, "/lectures/publish", { id: l.id, published: l.published ? 0 : 1 }, l.published ? "Ẩn" : "Đăng", l.title)}
${l.published ? `<a class="btn" href="/notify?lecture=${esc(l.id)}" aria-label="${esc(`Thông báo ${l.title}`)}">Thông báo</a>` : ""}
<a class="btn" href="/lectures?id=${esc(l.id)}" aria-label="${esc(`Sửa ${l.title}`)}">Sửa</a>
<a class="btn soft-danger" href="/lectures/delete?id=${esc(l.id)}" aria-label="${esc(`Xóa ${l.title}`)}">Xóa…</a></div></td></tr>`);
  const option = ([id, name]) => `<option value="${esc(id)}"${lecture.lessonId === id ? " selected" : ""}>${esc(id)} · ${esc(name)}</option>`;
  return layout(ctx, "Bài giảng", "/lectures", `
${header("Bài giảng video", `${lectures.filter((l) => l.published).length} đã đăng / ${lectures.length} bài`)}
<section class="card"><h2>${lecture.id ? "Sửa bài giảng" : "Thêm bài giảng"}</h2>
<form class="form" method="post" action="/lectures/save">
<input type="hidden" name="token" value="${ctx.token}"><input type="hidden" name="id" value="${esc(lecture.id || "")}">
${error ? `<p class="error" role="alert">${esc(error)}</p>` : ""}
<label class="field">Tiêu đề<input name="title" required maxlength="120" value="${esc(lecture.title || "")}"></label>
<label class="field">Link video (https, YouTube hoặc file .mp4)<input name="videoUrl" type="url" required maxlength="500" value="${esc(lecture.videoUrl || "")}"></label>
<label class="field">Thuộc bài<select name="lessonId"><option value="">Bài học thêm (ngoài lộ trình)</option>${[...lessonNames].map(option).join("")}</select></label>
<label class="field">Mô tả<textarea name="description" rows="3" maxlength="2000">${esc(lecture.description || "")}</textarea></label>
<label><input type="checkbox" name="published" value="1"${lecture.published ? " checked" : ""}> Đăng cho người học ngay</label>
<div class="actions">${lecture.id ? '<a class="btn" href="/lectures">Hủy sửa</a>' : ""}<button class="btn primary">${lecture.id ? "Lưu thay đổi" : "Thêm bài giảng"}</button></div>
</form></section>
<section class="card">${table(["Bài giảng", "Thuộc bài", "Video", "Trạng thái", "Thao tác"], rows, "Chưa có bài giảng nào.")}</section>`);
}

/** news: giá trị đang điền. */
function notifyPage(ctx, kinds, news, error = "") {
  return layout(ctx, "Thông báo", "/notify", `
${header("Gửi thông báo", "Hiện trên điện thoại của mọi người đã cài app và chưa tắt thông báo")}
<section class="card"><form class="form" method="post" action="/notify">
<input type="hidden" name="token" value="${ctx.token}">
${error ? `<p class="error" role="alert">${esc(error)}</p>` : ""}
<label class="field">Loại<select name="kind">${Object.entries(kinds).map(([id, label]) => `<option value="${id}"${news.kind === id ? " selected" : ""}>${label}</option>`).join("")}</select></label>
<label class="field">Tiêu đề<input name="title" required maxlength="65" value="${esc(news.title || "")}"></label>
<label class="field">Nội dung<textarea name="body" rows="3" required maxlength="240">${esc(news.body || "")}</textarea></label>
<label class="field">Mã phiên bản mới (versionCode, chỉ dùng cho Bản cập nhật)<input name="version" inputmode="numeric" maxlength="9" value="${esc(news.version || "")}"></label>
<p class="muted">Bấm thông báo Video mới sẽ mở tab Học → Bài giảng. Bấm thông báo Bản cập nhật sẽ mở Google Play; máy đã có phiên bản này trở lên thì không hiện.</p>
<div class="actions"><button class="btn primary">Xem lại trước khi gửi</button></div>
</form></section>`);
}

const confirmNotifyPage = (ctx, kinds, news) => confirmPage(ctx, "Gửi thông báo?", "/notify",
  `<b>${esc(news.title)}</b><br>${esc(news.body)}<br><small>${kinds[news.kind]}${news.version ? ` · phiên bản ${esc(news.version)}` : ""}</small>`,
  ctx.real ? "Gửi tới mọi người dùng ngay lập tức và không thu hồi được." : "Đang dùng Emulator: đi hết các bước nhưng không gửi tới điện thoại nào.",
  post(ctx, "/notify/send", news, "Gửi cho mọi người", news.title, "primary"), "/notify");

/** emails: UID -> email của tài khoản còn tồn tại. */
function logsPage(ctx, logs, emails) {
  const result = (ok) => (ok === null ? '<span class="pill orange">Chưa rõ</span>' : ok ? '<span class="pill green">✓ Xong</span>' : '<span class="pill red">✕ Lỗi</span>');
  return layout(ctx, "Nhật ký", "/logs", `
${header("Nhật ký thao tác", "100 thao tác gần nhất của quản trị viên")}
<section class="card">${table(["Thời gian", "Quản trị viên", "Thao tác", "Đối tượng", "Chi tiết", "Kết quả"], logs.map((l) => `<tr>
<td class="date">${dateTime(l.at)}</td><td class="date">${esc(l.admin)}</td><td>${esc(l.action)}</td><td>${esc(emails.get(l.target) || l.target || "—")}</td><td>${esc(l.detail || "—")}</td><td>${result(l.ok)}</td></tr>`), "Chưa có thao tác nào.")}</section>`);
}

// Bàn tay xòe (ký hiệu "Xin chào") vẽ bằng 21 điểm khớp như bộ nhận dạng trong app nhìn thấy.
const JOINTS = [[100, 226], [70, 207], [46, 180], [29, 154], [16, 131], [72, 130], [65, 93], [61, 68], [58, 45], [98, 122], [98, 81], [98, 53], [98, 27],
  [123, 128], [129, 91], [132, 66], [135, 43], [145, 143], [157, 116], [164, 97], [170, 78]];
const BONES = "0 1 2 3 4|0 5 6 7 8|5 9 10 11 12|9 13 14 15 16|13 17 18 19 20|0 17".split("|")
  .map((line) => `M${line.split(" ").map((n) => JOINTS[n].join(" ")).join("L")}`).join("");
const HAND = `<svg class="hand" viewBox="0 10 230 230" aria-hidden="true">
<path d="M${[0, 1, 5, 9, 13, 17].map((n) => JOINTS[n].join(" ")).join("L")}Z" fill="#fff" fill-opacity=".12"/>
<path d="${BONES}" fill="none" stroke="#fff" stroke-opacity=".75" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
${JOINTS.map(([x, y], n) => `<circle cx="${x}" cy="${y}" r="${n && n % 4 === 0 ? 6.5 : 4.5}" fill="${n && n % 4 === 0 ? "#FDE68A" : "#fff"}"/>`).join("")}
<rect x="138" y="176" width="88" height="34" rx="17" fill="#fff"/><text x="182" y="198" text-anchor="middle" font-size="14" font-weight="600" fill="#1D4ED8">Xin chào</text></svg>`;

// Gửi form thì trả ô về kiểu password: trình duyệt không lưu mật khẩu vào lịch sử nhập chữ.
const SHOW_PASSWORD = `const eye=document.querySelector(".eye"),box=document.querySelector("[name=password]");
const show=(on)=>{box.type=on?"text":"password";eye.setAttribute("aria-pressed",on)};
eye.hidden=false;eye.onclick=()=>{show(box.type==="password");box.focus()};box.form.onsubmit=()=>show(false)`;

const loginPage = (ctx, email = "", error = "") => page("Đăng nhập · SignBridge admin", `<div class="center"><main class="card login">
<div class="side"><div class="name">${LOGO}SignBridge</div>${HAND}<h2>Cầu nối giữa ký hiệu và lời nói</h2></div>
<div class="main"><h1>Đăng nhập quản trị</h1><p class="muted">Dùng tài khoản đã được cấp quyền</p>
<form class="form" method="post" action="/login"><input type="hidden" name="token" value="${ctx.token}">
${error ? `<p class="error" role="alert">${esc(error)}</p>` : ""}
<label class="field">Email<input name="email" type="email" required maxlength="200" autocomplete="username"${email ? "" : " autofocus"} value="${esc(email)}"></label>
<div class="password"><label class="field">Mật khẩu<input name="password" type="password" required maxlength="100" autocomplete="current-password"${email ? " autofocus" : ""}></label>
<button class="eye" type="button" hidden aria-label="Hiện mật khẩu" aria-pressed="false"><svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"/><path class="off" d="M4 4l16 16"/></svg></button></div>
<button class="btn primary">Đăng nhập</button></form>
${environment(ctx)}</div></main></div><script>${SHOW_PASSWORD}</script>`);

const errorPage = (message) => page("Lỗi · SignBridge admin",
  `<div class="center"><main class="card dialog"><h1>Không thực hiện được</h1><p>${esc(message)}</p><p><a class="btn" href="/">Về trang chính</a></p></main></div>`);

module.exports = {
  esc, overviewPage, statsPage, learningPage, usersPage, userPage, lecturesPage, confirmUserPage, confirmLecturePage, errorPage,
  loginPage, SHOW_PASSWORD, notifyPage, confirmNotifyPage, logsPage,
};
