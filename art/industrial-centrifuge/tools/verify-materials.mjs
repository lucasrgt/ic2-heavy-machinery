import { readFileSync, writeFileSync, copyFileSync } from "node:fs";
import { createHash } from "node:crypto";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { loadPNG, decodePNG } from "./png.mjs";

const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const repo = resolve(art, "../../../../../");
const master = loadPNG(resolve(repo, ".agents/skills/ic2-style-replicator/assets/ic2-master-v1.png"));
const model = JSON.parse(readFileSync(resolve(art, "industrial-centrifuge.bbmodel"), "utf8"));
const issues = [];
let preserved = 0, used = 0;
for (const [i, texture] of (model.textures ?? []).entries()) {
  const src = texture.source || "";
  if (!src.startsWith("data:image/")) continue;
  const buf = Buffer.from(src.split(",")[1], "base64");
  const img = decodePNG(buf);
  if (img.width !== 512 || img.height !== 512) continue;
  let match = true;
  for (const rect of [[0, 0, 256, 256], [256, 0, 256, 256]]) {
    for (let y = 0; y < rect[3]; y++) for (let x = 0; x < rect[2]; x++) {
      const a = ( (rect[1] + y) * img.width + (rect[0] + x) ) * 4;
      const b = ( (rect[1] + y) * master.width + (rect[0] + x) ) * 4;
      if (img.data[a] !== master.data[b] || img.data[a+1] !== master.data[b+1] || img.data[a+2] !== master.data[b+2] || img.data[a+3] !== master.data[b+3]) match = false;
    }
  }
  if (match) {
    preserved += 1;
    const uuid = texture.uuid;
    for (const el of model.elements ?? []) {
      for (const face of Object.values(el.faces ?? {})) {
        if (face.texture !== uuid && face.texture !== i && face.texture !== "#" + i) continue;
        const uv = face.uv;
        if (!Array.isArray(uv) || uv.length !== 4) continue;
        const minY = Math.min(uv[1], uv[3]), maxY = Math.max(uv[1], uv[3]);
        if (minY >= 0 && maxY <= 256) used += 1;
      }
    }
  }
}
if (!preserved) issues.push("No embedded 512x512 atlas preserves both original IC2 source sheets");
if (!used) issues.push("No textured face uses the preserved source-sheet area");
const result = { ok: issues.length === 0, issues, preserved_atlases: preserved, faces_using_source_sheets: used, model_sha256: createHash("sha256").update(readFileSync(resolve(art, "industrial-centrifuge.bbmodel"))).digest("hex") };
writeFileSync(resolve(art, "material-verify.json"), JSON.stringify(result, null, 2));
console.log(JSON.stringify(result, null, 2));
for (const [from, to] of [["deliver-0.png", "iso.png"], ["deliver-1.png", "north.png"], ["deliver-2.png", "east.png"], ["deliver-3.png", "up.png"]]) {
  copyFileSync(resolve(art, "preview", from), resolve(art, to));
}
process.exit(result.ok ? 0 : 1);
