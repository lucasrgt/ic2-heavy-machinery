import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { decodePNG, loadPNG, getPx } from "./png.mjs";

const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const repo = resolve(art, "../../../../../");
const master = loadPNG(resolve(repo, ".agents/skills/ic2-style-replicator/assets/ic2-master-v1.png"));
const model = JSON.parse(readFileSync(resolve(art, "industrial-centrifuge.bbmodel"), "utf8"));
console.log("textures", (model.textures||[]).map(t => ({name:t.name, uuid:t.uuid, w:t.width, h:t.height, uvw:t.uv_width, uvh:t.uv_height, src: (t.source||"").slice(0,40), srclen:(t.source||"").length})));
for (const texture of model.textures||[]) {
  const src = texture.source || "";
  if (!src.startsWith("data:image/")) continue;
  const img = decodePNG(Buffer.from(src.split(",")[1], "base64"));
  let diff = 0, checked = 0;
  const w = Math.min(img.width, master.width, 512);
  const h = Math.min(img.height, 256);
  for (let y = 0; y < h; y += 4) for (let x = 0; x < w; x += 4) {
    checked++;
    const a = getPx(img, x, y), b = getPx(master, x, y);
    if (a.some((n,i)=>n!==b[i])) diff++;
  }
  console.log(texture.name, img.width, img.height, "sampled", checked, "diff", diff, "px00", getPx(img,32,16), "master", getPx(master,32,16));
}
console.log("elements", (model.elements||[]).length, "outliner", (model.outliner||[]).length);
