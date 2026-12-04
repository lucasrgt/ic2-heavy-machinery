import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { decodePNG, loadPNG, getPx } from "./png.mjs";
const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const repo = resolve(art, "../../../../../");
const master = loadPNG(resolve(repo, ".agents/skills/ic2-style-replicator/assets/ic2-master-v1.png"));
const model = JSON.parse(readFileSync(resolve(art, "industrial-centrifuge.bbmodel"), "utf8"));
const tex = model.textures.find(t => t.name === "master");
const img = decodePNG(Buffer.from(tex.source.split(",")[1], "base64"));
const buckets = { block0: 0, cable: 0, below: 0 };
let first = null, count = 0;
for (let y = 0; y < 512; y++) for (let x = 0; x < 512; x++) {
  const a = getPx(img, x, y), b = getPx(master, x, y);
  if (a.some((n,i)=>n!==b[i])) {
    count++;
    if (!first) first = {x,y,a,b};
    if (y < 256 && x < 256) buckets.block0++;
    else if (y < 256) buckets.cable++;
    else buckets.below++;
  }
}
console.log({count, first, buckets});
