// Shared helpers for admin and customer pages
const $ = (s, el = document) => el.querySelector(s);
const $$ = (s, el = document) => [...el.querySelectorAll(s)];

function esc(v) {
  return String(v ?? "").replace(/[&<>"']/g, c => ({"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"}[c]));
}
function money(n) { return "₱" + Number(n || 0).toLocaleString("en-PH", {maximumFractionDigits: 2}); }
function fmtDate(s) {
  if (!s) return "-";
  const d = new Date(s.length <= 10 ? s + "T00:00:00" : s.replace(" ", "T"));
  return d.toLocaleDateString("en-US", {month: "short", day: "2-digit", year: "numeric"});
}
function today() { const d = new Date(); d.setMinutes(d.getMinutes() - d.getTimezoneOffset()); return d.toISOString().slice(0, 10); }

function toast(text, isErr) {
  let t = $("#toast");
  if (!t) { t = document.createElement("div"); t.id = "toast"; t.className = "toast"; document.body.appendChild(t); }
  t.textContent = text;
  t.className = "toast show" + (isErr ? " err" : "");
  clearTimeout(t._h);
  t._h = setTimeout(() => (t.className = "toast"), 2800);
}

async function api(url, opts = {}) {
  const o = {method: "GET", ...opts};
  if (o.json !== undefined) {
    o.headers = {"Content-Type": "application/json", ...(o.headers || {})};
    o.body = JSON.stringify(o.json);
    delete o.json;
  }
  const res = await fetch(url, o);
  if (res.status === 401) { location.href = "/login.html"; throw new Error("Session expired"); }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || "Something went wrong.");
  return data;
}

async function logout() {
  await fetch("/api/logout", {method: "POST"});
  location.href = "/login.html";
}

function openModal(html) {
  closeModal();
  const bg = document.createElement("div");
  bg.className = "modal-bg open";
  bg.id = "modal";
  bg.innerHTML = `<div class="modal">${html}</div>`;
  bg.addEventListener("mousedown", e => { if (e.target === bg) closeModal(); });
  document.body.appendChild(bg);
  return bg;
}
function closeModal() { const m = $("#modal"); if (m) m.remove(); }

function confirmBox(message) {
  return new Promise(resolve => {
    const m = openModal(`<h3>Please confirm</h3><p style="font-size:.9rem">${esc(message)}</p>
      <div class="actions"><button class="btn btn-ghost btn-sm" id="cNo">Cancel</button><button class="btn btn-danger btn-sm" id="cYes">Yes, continue</button></div>`);
    $("#cNo", m).onclick = () => { closeModal(); resolve(false); };
    $("#cYes", m).onclick = () => { closeModal(); resolve(true); };
  });
}

function bootPic(b, cls = "thumb") {
  return bootImg(b, cls);
}

function setupShell() {
  const sb = $(".sidebar");
  $(".hamburger").onclick = () => sb.classList.toggle("open");
  const ub = $("#userBtn"), dd = $("#userDrop");
  ub.onclick = e => { e.stopPropagation(); dd.classList.toggle("open"); };
  document.addEventListener("click", () => dd.classList.remove("open"));
  $$("[data-logout]").forEach(b => (b.onclick = logout));
}

function navigate(page, loaders) {
  $$(".page").forEach(p => p.classList.toggle("active", p.id === "page-" + page));
  $$(".nav-item[data-page]").forEach(n => n.classList.toggle("active", n.dataset.page === page));
  $(".sidebar").classList.remove("open");
  if (loaders[page]) loaders[page]().catch(e => toast(e.message, true));
  history.replaceState(null, "", "#" + page);
}

// Fill the user's name and keep each page for the right role only
async function initUser(role) {
  try {
    const res = await fetch("/api/me");
    if (!res.ok) { location.href = "/login.html"; return null; }
    const u = await res.json();
    if (u.role !== role) { location.href = u.role === "admin" ? "/admin.html" : "/customer.html"; return null; }
    const n = document.getElementById("uname");
    if (n) n.textContent = u.full_name;
    return u;
  } catch (e) { location.href = "/login.html"; return null; }
}
