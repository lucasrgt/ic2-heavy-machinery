import { writeFileSync, readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { connect, call, raw, saveImages } from "./mcp.mjs";

const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const preview = resolve(art, "preview");
const detail = JSON.parse(readFileSync(resolve(art, "detail-atlas.json"), "utf8"));
const D = Object.fromEntries(Object.entries(detail.regions).map(([k, v]) => [k, v.rect]));
const MASTER = {
  cell_window: [16, 256, 10, 17],
  electrolysis_controls: [80, 256, 14, 8],
  service_latch: [32, 256, 6, 8],
  iron_stub: [256, 128, 16, 16],
  glass_fibre: [256, 144, 16, 16],
};

function log(step, value) {
  const text = typeof value === "string" ? value : JSON.stringify(value);
  console.log(step, text.length > 400 ? text.slice(0, 400) + "…" : text);
  return value;
}
function faceSize(from, to, face) {
  const dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
  if (face === "north" || face === "south") return [dx, dy];
  if (face === "east" || face === "west") return [dz, dy];
  return [dx, dz];
}

await connect();
log("project", await call("get_project_info"));

try { log("notch_cabinet", await call("pixel_notch", { id: "cabinet_body", from: [21, 4, 44], to: [27, 10, 48] })); }
catch (error) { log("notch_cabinet_skip", String(error)); }
try { log("notch_water", await call("pixel_notch", { id: "water_fill", from: [38, 8, 22], to: [46, 12, 26] })); }
catch (error) { log("notch_water_skip", String(error)); }
try { log("split_fibre", await call("pixel_split", { id: "fibre_rise", axis: "y", at: 25 })); }
catch (error) { log("split_fibre_skip", String(error)); }

try {
  log("hv_north", await call("pixel_uv_region", {
    texture: "master", region_id: "iron_stub", region: MASTER.iron_stub,
    assignments: [{ id: "hv_stub", face: "north", crop: [2, 2, 12, 12] }],
  }));
} catch (error) { log("hv_north_skip", String(error)); }

const cubes = await call("pixel_list");
const assignments = [];
for (const cube of cubes) {
  for (const face of ["north", "south", "east", "west", "up", "down"]) {
    if (cube.name === "controls" && face === "south") continue;
    if (cube.name === "latch" && face === "south") continue;
    if (cube.name === "window" && face === "east") continue;
    if (cube.name.startsWith("pulp_ring") || cube.name.startsWith("water_ring")) continue;
    if (cube.name === "hv_stub" && face === "north") continue;
    const size = faceSize(cube.from, cube.to, face);
    if (size.some((n) => n <= 0)) continue;
    let spec = { texture: "detail", region_id: "shell_metal", region: D.shell_metal };
    if (cube.name.startsWith("fibre")) spec = { texture: "master", region_id: "glass_fibre", region: MASTER.glass_fibre };
    else if (cube.name.startsWith("rail") || cube.name.startsWith("foot") || cube.name.startsWith("pad") || cube.name.startsWith("hopper") || cube.name.startsWith("chute") || cube.name.startsWith("mouth") || cube.name.startsWith("cabinet_body")) {
      spec = { texture: "detail", region_id: "found_metal", region: D.found_metal };
      if (cube.name.startsWith("cabinet")) spec = { texture: "detail", region_id: "panel_metal", region: D.panel_metal };
    } else if (cube.name.startsWith("water_fill")) spec = { texture: "detail", region_id: "water_still", region: D.water_still };
    const [rw, rh] = spec.region.slice(2);
    let crop = [0, 0, size[0], size[1]], rotation = 0;
    if (size[0] <= rw && size[1] <= rh) { /* fit */ }
    else if (size[1] <= rw && size[0] <= rh) { crop = [0, 0, size[1], size[0]]; rotation = 90; }
    else continue;
    assignments.push({ ...spec, id: cube.uuid, face, crop, rotation });
  }
}

const grouped = new Map();
for (const a of assignments) {
  const key = a.texture + ":" + a.region_id;
  if (!grouped.has(key)) grouped.set(key, { texture: a.texture, region_id: a.region_id, region: a.region, assignments: [] });
  grouped.get(key).assignments.push({ id: a.id, face: a.face, crop: a.crop, rotation: a.rotation });
}
for (const batch of grouped.values()) {
  for (let i = 0; i < batch.assignments.length; i += 50) {
    try {
      log("uv " + batch.region_id, await call("pixel_uv_region", {
        texture: batch.texture, region_id: batch.region_id, region: batch.region,
        assignments: batch.assignments.slice(i, i + 50),
      }));
    } catch (error) {
      log("uv_fail " + batch.region_id, String(error));
    }
  }
}

log("multiblock", await call("pixel_multiblock_define", {
  fit: "aabb",
  master: [1, 0, 2],
  trigger: [1, 0, 2],
  palette: {
    I: { block: "minecraft:iron_block", label: "Skid iron", role: "structure" },
    M: { block: "ic2:machine_block", label: "Machine casing", role: "engineering" },
    A: { block: "ic2:advanced_machine_block", label: "Controller", role: "controller" },
    G: { block: "ic2:reinforced_glass", label: "Water tank glass", role: "decorative" },
  },
  layers: [
    ["IMI", "MMG", "IAM"],
    ["MM.", "MMG", "MA."],
    ["MMM", "MMM", "..."],
  ],
}));
const report = await call("pixel_multiblock_report");
writeFileSync(resolve(art, "multiblock-report.json"), JSON.stringify(report, null, 2));
log("report_ok", report.formed_visual?.ok);
log("visual_in_air", report.formed_visual?.issues?.visual_in_air ?? []);
log("assert", await call("pixel_assert"));

const clearance = await call("pixel_surface_audit", {
  clearances: [
    { from: [0.1, 22.2, 22.2], to: [13.9, 25.8, 23.8] },
    { from: [38.1, 8.2, 22.2], to: [47.9, 11.8, 23.8] },
    { from: [22.1, 5.1, 47.1], to: [25.9, 8.9, 47.9] },
  ],
});
writeFileSync(resolve(art, "clearance.json"), JSON.stringify(clearance, null, 2));
log("clearance", clearance.ok + " issues " + (clearance.issues?.length ?? 0));

const audit = await call("pixel_asset_audit", { density: true });
writeFileSync(resolve(art, "asset-audit.json"), JSON.stringify(audit, null, 2));
log("audit", { ok: audit.ok, issues: audit.issues?.length });

await raw("update_texture", { texture: "master", from_canvas: true });
await raw("update_texture", { texture: "detail", from_canvas: true });
await call("pixel_guides", { show: false });

const savePath = resolve(art, "industrial-centrifuge.bbmodel").replaceAll("\\", "/");
log("export", await call("export_model", { codec_id: "project", path: savePath, max_content_length: 0 }));

await raw("pixel_preview", { views: ["iso", "north", "east", "up"] }).then((r) => {
  saveImages(r, preview, "clean");
});
console.log("REFINED");
