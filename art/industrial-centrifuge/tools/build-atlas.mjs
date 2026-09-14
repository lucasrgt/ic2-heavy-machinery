import { loadPNG, savePNG, newImage, getPx, setPx, blit } from "./png.mjs";
import { writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, "../../../../../../");
const master = loadPNG(resolve(root, ".agents/skills/ic2-style-replicator/assets/ic2-master-v1.png"));
const terrain = loadPNG(resolve(root, "tools/temp/atlas/terrain.png"));
let waterSrc = null;
try {
  waterSrc = loadPNG(resolve(root, "tools/temp/atlas/water.png"));
} catch {
  waterSrc = null;
}

function sample(img, x, y, w, h) {
  const pixels = [];
  for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
    const px = getPx(img, x + i, y + j);
    if (px[3] > 8) pixels.push(px);
  }
  return pixels;
}
function avg(pixels) {
  const n = pixels.length || 1;
  return [0, 1, 2, 3].map((c) => Math.round(pixels.reduce((s, p) => s + p[c], 0) / n));
}
function hash(x, y, s) {
  let v = Math.imul(x | 0, 374761393) + Math.imul(y | 0, 668265263) + Math.imul(s | 0, 1274126177);
  v = Math.imul(v ^ (v >>> 13), 1274126177);
  return ((v ^ (v >>> 16)) >>> 0) / 4294967295;
}
function pick(pool, x, y, seed) {
  if (!pool.length) return [0, 0, 0, 255];
  const i = Math.floor(hash(x, y, seed) * pool.length) % pool.length;
  return pool[i];
}

const casingSide = sample(master, 33, 17, 14, 14);
const casingTop = sample(master, 17, 17, 14, 14);
const casingBottom = sample(master, 1, 17, 14, 14);
const pale = casingSide.filter((p) => p[0] + p[1] + p[2] > 430);
const mid = casingSide.filter((p) => {
  const s = p[0] + p[1] + p[2];
  return s >= 320 && s <= 430;
});
const dark = casingSide.filter((p) => p[0] + p[1] + p[2] < 320);
const topPale = casingTop.length ? casingTop : pale;
const bottomPool = casingBottom.length ? casingBottom : dark;

function waterTile() {
  if (waterSrc && waterSrc.width >= 16 && waterSrc.height >= 16) {
    const px = sample(waterSrc, 0, 0, 16, 16);
    const a = avg(px);
    if (a[2] > a[0] + 8 || (a[0] + a[1] + a[2] > 80 && a[3] > 8)) {
      return { img: waterSrc, x: 0, y: 0, note: "misc/water.png" };
    }
  }
  const candidates = [
    [208, 192],
    [192, 192],
    [224, 192],
    [208, 176],
    [13 * 16, 12 * 16],
  ];
  let best = null;
  for (const [x, y] of candidates) {
    const px = sample(terrain, x, y, 16, 16);
    if (!px.length) continue;
    const a = avg(px);
    const blue = a[2] - (a[0] + a[1]) / 2;
    const pink = a[0] > 200 && a[2] > 200 && a[1] < 120;
    if (pink) continue;
    const score = blue * 2 + (a[3] > 200 ? 20 : 0);
    if (!best || score > best.score) best = { x, y, score, avg: a };
  }
  return { img: terrain, x: best?.x ?? 208, y: best?.y ?? 192, note: "terrain.png still", avg: best?.avg };
}

const water = waterTile();
const W = 128, H = 128;
const img = newImage(W, H);
const regions = {};
let cursorY = 0, cursorX = 0, rowH = 0;
function alloc(id, w, h, note) {
  if (cursorX + w > W) {
    cursorX = 0;
    cursorY += rowH + 1;
    rowH = 0;
  }
  if (cursorY + h > H) throw new Error("atlas full for " + id);
  const r = { rect: [cursorX, cursorY, w, h], note };
  regions[id] = r;
  cursorX += w + 1;
  rowH = Math.max(rowH, h);
  return r.rect;
}
function stamp(id, w, h, pool, note, opts = {}) {
  const [x, y] = alloc(id, w, h, note);
  for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
    const bias = opts.topLight ? j / Math.max(1, h - 1) : 0.45;
    const source = bias < 0.35 && pale.length ? pale : bias > 0.7 && dark.length ? dark : pool;
    setPx(img, x + i, y + j, pick(source, i, j, opts.seed ?? 3));
  }
}

stamp("shell_metal", 48, 32, mid.length ? mid : casingSide, "quiet drum/motor substrate from casing_side interior", { topLight: true, seed: 11 });
stamp("panel_metal", 32, 24, pale.length ? pale : casingSide, "cabinet/tank substrate from casing_side lights", { topLight: true, seed: 12 });
stamp("found_metal", 48, 8, bottomPool, "skid/underside from casing_bottom", { seed: 13 });
stamp("lid_metal", 24, 16, topPale, "lids from casing_top interior", { topLight: true, seed: 14 });
stamp("recess_metal", 16, 12, dark.length ? dark : casingSide, "recess interiors", { seed: 15 });

{
  const rampPools = [pale, mid, dark, bottomPool].map((p) => (p.length ? p : casingSide));
  const [x, y] = alloc("pipe_wrap", 16, 8, "4-tone wrap across 4px pipe; extra rows for top/underside");
  for (let row = 0; row < 4; row++) for (let i = 0; i < 16; i++) setPx(img, x + i, y + row, pick(rampPools[row], i, row, 21 + row));
  for (let i = 0; i < 16; i++) setPx(img, x + i, y + 4, pick(pale.length ? pale : casingSide, i, 4, 31));
  for (let i = 0; i < 16; i++) setPx(img, x + i, y + 5, pick(dark.length ? dark : casingSide, i, 5, 41));
  for (let i = 0; i < 16; i++) {
    setPx(img, x + i, y + 6, pick(mid.length ? mid : casingSide, i, 6, 51));
    setPx(img, x + i, y + 7, pick(mid.length ? mid : casingSide, i, 7, 61));
  }
}

{
  const BLUE = [
    [0x76, 0xb9, 0xdd, 255],
    [0x50, 0x94, 0xc1, 255],
    [0x37, 0x6d, 0x98, 255],
    [0x2a, 0x52, 0x74, 255],
  ];
  const [x, y] = alloc("port_blue", 8, 8, "recessed identification ring, lighter top");
  for (let j = 0; j < 8; j++) for (let i = 0; i < 8; i++) {
    const row = j < 2 ? 0 : j < 4 ? 1 : j < 6 ? 2 : 3;
    setPx(img, x + i, y + j, BLUE[row]);
  }
}

{
  const [x, y] = alloc("water_still", 16, 16, "native water still " + water.note);
  blit(water.img, img, water.x, water.y, 16, 16, x, y);
  const [px, py] = alloc("pulp_still", 16, 16, "native water pattern, brown pulp tint");
  for (let j = 0; j < 16; j++) for (let i = 0; i < 16; i++) {
    const p = getPx(img, x + i, y + j);
    const lum = Math.round(0.3 * p[0] + 0.5 * p[1] + 0.2 * p[2]);
    setPx(img, px + i, py + j, [Math.min(255, Math.round(lum * 0.85 + 40)), Math.min(255, Math.round(lum * 0.55 + 18)), Math.min(255, Math.round(lum * 0.28)), p[3]]);
  }
}

{
  const [x, y] = alloc("hopper_dark", 16, 8, "solids chute interior");
  for (let j = 0; j < 8; j++) for (let i = 0; i < 16; i++) setPx(img, x + i, y + j, pick(dark.length ? dark : casingSide, i, j, 71));
}

const outDir = resolve(here, "..");
savePNG(resolve(outDir, "detail-atlas.png"), img);
writeFileSync(resolve(outDir, "detail-atlas.json"), JSON.stringify({
  schema: "ic2.detail-atlas.v1",
  size: [W, H],
  texelsPerModelPixel: 1,
  water_source: water,
  casing_pools: { side: casingSide.length, pale: pale.length, mid: mid.length, dark: dark.length, top: casingTop.length, bottom: casingBottom.length },
  regions,
}, null, 2));
console.log(JSON.stringify({ out: resolve(outDir, "detail-atlas.png"), regions, water }, null, 2));
