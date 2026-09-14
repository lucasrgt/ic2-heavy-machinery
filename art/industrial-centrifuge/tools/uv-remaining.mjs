import { writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { connect, call, raw, saveImages } from "./mcp.mjs";

const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const preview = resolve(art, "preview");
function faceSize(from, to, face) {
  const dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
  if (face === "north" || face === "south") return [dx, dy];
  if (face === "east" || face === "west") return [dz, dy];
  return [dx, dz];
}

await connect();
const info = await call("get_project_info");
console.log("project", info.project.name, info.counts);
const cubes = await call("pixel_list");
const keep = new Set();
for (const cube of cubes) {
  if (cube.name === "controls" || cube.name === "latch" || cube.name === "window") {
    keep.add(cube.uuid + ":south");
    keep.add(cube.uuid + ":east");
  }
  if (cube.name.startsWith("pulp_ring") || cube.name.startsWith("water_ring")) keep.add(cube.uuid);
  if (cube.name === "hv_stub") keep.add(cube.uuid + ":north");
}

const panel = [49, 0, 32, 24];
const shell = [0, 0, 48, 32];
const found = [0, 33, 48, 8];
const water = [0, 50, 16, 16];
const pipe = [91, 33, 16, 8];
const assignments = [];
for (const cube of cubes) {
  for (const face of ["north", "south", "east", "west", "up", "down"]) {
    if (keep.has(cube.uuid) || keep.has(cube.uuid + ":" + face)) continue;
    if (cube.name === "controls" && face === "south") continue;
    if (cube.name === "latch" && face === "south") continue;
    if (cube.name === "window" && face === "east") continue;
    const size = faceSize(cube.from, cube.to, face);
    if (size.some((n) => n <= 0)) continue;
    let region = shell, region_id = "shell_metal";
    if (cube.name.startsWith("cabinet") || cube.name.startsWith("tank") || cube.name === "power_body") { region = panel; region_id = "panel_metal"; }
    if (cube.name.startsWith("foot") || cube.name.startsWith("rail") || cube.name.startsWith("pad") || cube.name.startsWith("hopper") || cube.name.startsWith("chute") || cube.name.startsWith("mouth")) { region = found; region_id = "found_metal"; }
    if (cube.name.startsWith("water_fill")) { region = water; region_id = "water_still"; }
    if (cube.name.startsWith("pulp_housing") || cube.name.startsWith("water_housing") || cube.name.startsWith("overflow") || cube.name.startsWith("pulp_tube") || cube.name.startsWith("water_throat")) { region = pipe; region_id = "pipe_wrap"; }
    const [rw, rh] = [region[2], region[3]];
    let crop = [0, 0, size[0], size[1]], rotation = 0;
    if (size[0] <= rw && size[1] <= rh) {}
    else if (size[1] <= rw && size[0] <= rh) { crop = [0, 0, size[1], size[0]]; rotation = 90; }
    else continue;
    assignments.push({ texture: "detail", region_id, region, id: cube.uuid, face, crop, rotation });
  }
}
const grouped = new Map();
for (const a of assignments) {
  const key = a.region_id;
  if (!grouped.has(key)) grouped.set(key, { texture: a.texture, region_id: a.region_id, region: a.region, assignments: [] });
  grouped.get(key).assignments.push({ id: a.id, face: a.face, crop: a.crop, rotation: a.rotation });
}
for (const batch of grouped.values()) {
  for (let i = 0; i < batch.assignments.length; i += 40) {
    try {
      const r = await call("pixel_uv_region", { texture: batch.texture, region_id: batch.region_id, region: batch.region, assignments: batch.assignments.slice(i, i + 40) });
      console.log("uv", batch.region_id, r.faces);
    } catch (error) {
      console.log("uv_fail", batch.region_id, String(error).slice(0, 200));
    }
  }
}
await raw("update_texture", { texture: "master", from_canvas: true });
await raw("update_texture", { texture: "detail", from_canvas: true });
const audit = await call("pixel_asset_audit", { density: true });
writeFileSync(resolve(art, "asset-audit.json"), JSON.stringify(audit, null, 2));
console.log("audit", audit.ok, audit.issues?.length);
const report = await call("pixel_multiblock_report");
console.log("formed", report.formed_visual?.ok, "air", (report.formed_visual?.issues?.visual_in_air ?? []).length);
console.log("assert", (await call("pixel_assert")).ok);
const savePath = resolve(art, "industrial-centrifuge.bbmodel").replaceAll("\\", "/");
console.log("export", await call("export_model", { codec_id: "project", path: savePath, max_content_length: 0 }));
await call("pixel_guides", { show: false });
saveImages(await raw("pixel_preview", { views: ["iso", "north", "east", "up"] }), preview, "deliver");
console.log("UV_DONE");
