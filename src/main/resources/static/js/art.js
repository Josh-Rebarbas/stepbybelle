// Artwork: gold crown, western boots and line icons (no emoji)

const ICON_PATHS = {
  home: '<path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/>',
  users: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
  calendar: '<rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/>',
  package: '<line x1="16.5" y1="9.4" x2="7.5" y2="4.21"/><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/><polyline points="3.27 6.96 12 12.01 20.73 6.96"/><line x1="12" y1="22.08" x2="12" y2="12"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/>',
  user: '<path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
  lock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  eye: '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>',
  eyeoff: '<path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/>',
  mail: '<path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"/><polyline points="22,6 12,13 2,6"/>',
  phone: '<path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"/>',
  idcard: '<rect x="2" y="5" width="20" height="14" rx="2"/><circle cx="8" cy="12" r="2"/><line x1="13" y1="10" x2="19" y2="10"/><line x1="13" y1="14" x2="19" y2="14"/>',
  edit: '<path d="M17 3a2.83 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5L17 3z"/>',
  trash: '<polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/>',
  heart: '<path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>',
  check: '<path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>',
  money: '<path d="M20 11H4"/><path d="M20 7H4"/><path d="M7 21V4h5a4 4 0 0 1 0 8H7"/>',
  globe: '<circle cx="12" cy="12" r="10"/><line x1="2" y1="12" x2="22" y2="12"/><path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z"/>',
  boot: '<path d="M8 3h6v8.5l5.2 2.4c.5.2.8.7.8 1.3V20H6.5C6 20 6 19.6 6 19V3z"/><path d="M6 8h8"/>',
  warn: '<path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>'
};

function icon(name, size, color) {
  if (name === "crown") return crownSvg(size || 28, color);
  const p = ICON_PATHS[name];
  if (!p) return "";
  const s = size ? ` width="${size}" height="${size}"` : "";
  return `<svg class="ic" viewBox="0 0 24 24"${s} fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${p}</svg>`;
}

// replace <i data-ic="name" data-size="24"></i> with the real SVG
function hydrateIcons(root) {
  (root || document).querySelectorAll("[data-ic]").forEach(el => {
    el.outerHTML = icon(el.dataset.ic, el.dataset.size ? +el.dataset.size : 0, el.dataset.color);
  });
}

let _artId = 0;

function crownSvg(w, flat) {
  const id = "cg" + (++_artId);
  const fill = flat ? flat : `url(#${id})`;
  return `<svg class="crown-svg" viewBox="0 0 100 72" width="${w}" height="${Math.round(w * 0.72)}" aria-hidden="true">
    <defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#f8e38f"/><stop offset=".5" stop-color="#d6a93e"/><stop offset="1" stop-color="#9b6f23"/></linearGradient></defs>
    <path d="M10 60 L4 20 L30 38 L50 10 L70 38 L96 20 L90 60 Z" fill="${fill}" stroke="${flat ? "none" : "#8f6420"}" stroke-width="1.5" stroke-linejoin="round"/>
    <rect x="10" y="59" width="80" height="9" rx="3" fill="${fill}" stroke="${flat ? "none" : "#8f6420"}" stroke-width="1.5"/>
    <circle cx="4" cy="18" r="4.5" fill="${fill}"/><circle cx="50" cy="8" r="4.5" fill="${fill}"/><circle cx="96" cy="18" r="4.5" fill="${fill}"/>
  </svg>`;
}

// Real boot photos (taken from the design). Used when a boot has no uploaded picture.
const BOOT_PHOTOS = ["/img/boots/rodeo.png", "/img/boots/mocha.png", "/img/boots/floral.png", "/img/boots/brown.png"];
function bootPhoto(b) {
  if (b && b.image) return b.image;
  const n = String((b && b.name) || "").toLowerCase();
  if (n.includes("rodeo")) return BOOT_PHOTOS[0];
  if (n.includes("mocha")) return BOOT_PHOTOS[1];
  if (n.includes("golden") || n.includes("floral")) return BOOT_PHOTOS[2];
  return BOOT_PHOTOS[(((b && b.id) || 0) + 3) % BOOT_PHOTOS.length];
}
function bootImg(b, cls) {
  const alt = String((b && b.name) || "Boots").replace(/"/g, "&quot;");
  return `<img class="boot-photo ${cls || ""}" src="${bootPhoto(b)}" alt="${alt}" loading="lazy">`;
}

// ---- Crown: sits at the upper-left corner of the first letter "S" of the brand name ----
// The position is measured from the real glyph, so it fits whatever font the browser ends up using.
function placeCrowns() {
  document.querySelectorAll(".brand .name").forEach(el => {
    let img = el.querySelector(".brand-crown");
    if (!img) {
      img = document.createElement("img");
      img.className = "brand-crown";
      img.src = "/img/crown.svg";
      img.alt = "";
      img.setAttribute("aria-hidden", "true");
      el.appendChild(img);
    }
    const text = el.firstChild;
    if (!text || text.nodeType !== 3) return;
    const cs = getComputedStyle(el);
    const fs = parseFloat(cs.fontSize);
    const ctx = document.createElement("canvas").getContext("2d");
    ctx.font = `${cs.fontStyle} ${cs.fontWeight} ${fs}px ${cs.fontFamily}`;
    const m = ctx.measureText("S");
    const range = document.createRange();
    range.setStart(text, 0); range.setEnd(text, 1);
    const r = range.getBoundingClientRect();
    const box = el.getBoundingClientRect();
    const asc = m.fontBoundingBoxAscent || fs * 0.8;
    const baseline = r.top + asc;
    const sTop = baseline - (m.actualBoundingBoxAscent || fs * 0.7);
    const sLeft = r.left - (m.actualBoundingBoxLeft || 0);
    const w = fs * 1.05, h = w * 430 / 481;
    img.style.width = w + "px";
    img.style.height = h + "px";
    img.style.left = (sLeft - box.left - w * 0.52) + "px";
    img.style.top = (sTop - box.top - h * 0.82) + "px";
  });
}
document.addEventListener("DOMContentLoaded", placeCrowns);
window.addEventListener("load", placeCrowns);
window.addEventListener("resize", placeCrowns);
if (document.fonts && document.fonts.ready) document.fonts.ready.then(placeCrowns);
