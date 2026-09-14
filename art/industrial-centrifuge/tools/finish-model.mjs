import { mkdirSync, writeFileSync, readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { connect, call, raw, saveImages } from "./mcp.mjs";

const here = dirname(fileURLToPath(import.meta.url));
const art = resolve(here, "..");
const preview = resolve(art, "preview");
const detail = JSON.parse(readFileSync(resolve(art, "detail-atlas.json"), "utf8"));
mkdirSync(preview, { recursive: true });

const MASTER = {
  casing_side: [32, 16, 16, 16],
  casing_top: [16, 16, 16, 16],
  casing_bottom: [0, 16, 16, 16],
  cell_window: [16, 256, 10, 17],
  electrolysis_controls: [80, 256, 14, 8],
  service_latch: [32, 256, 6, 8],
  iron_stub: [256, 128, 16, 16],
  glass_fibre: [256, 144, 16, 16],
};
const D = Object.fromEntries(Object.entries(detail.regions).map(([k, v]) => [k, v.rect]));

function faceSize(from, to, face) {
  const dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
  if (face === "north" || face === "south") return [dx, dy];
  if (face === "east" || face === "west") return [dz, dy];
  return [dx, dz];
}
function log(step, value) {
  const text = typeof value === "string" ? value : JSON.stringify(value);
  console.log(step, text.length > 500 ? text.slice(0, 500) + "…" : text);
  return value;
}
async function shot(prefix, views = ["iso", "north", "east", "up"]) {
  const result = await raw("pixel_preview", { views });
  const files = saveImages(result, preview, prefix);
  console.log("preview", prefix, files.map((f) => f.split(/[/\\]/).pop()).join(", "));
  return files;
}

await connect();
const sync = await call("workspace_sync");
const info = await call("get_project_info");
log("project", info);
if (info.project?.name !== "industrial-centrifuge") throw new Error("Active tab is not the new centrifuge");

try {
  log("cabinet_frame", await call("pixel_surface_detail", {
    name: "cabinet_frame",
    surface: { element: "cabinet_body", face: "south" },
    kind: "bevel_frame",
    size: [18, 14],
    at: [2, 2],
    border: 2,
    chamfer: 2,
    depth: 1,
    texture: "detail",
    uv_origin: [D.panel_metal[0], D.panel_metal[1]],
  }));
} catch (error) {
  log("cabinet_frame_skip", String(error));
}

const motorFace = await call("risky_eval", {
  read_only: true,
  code: "(function(){var m=Mesh.all.find(function(e){return e.name==='motor_body'});var id=Object.keys(m.faces)[8];var f=m.faces[id];return {id:id,vcount:f.vertices.length};})()",
});
log("motor_face_key", motorFace);
try {
  log("motor_ribs", await call("pixel_surface_detail", {
    name: "motor_ribs",
    surface: { element: "motor_body", face: motorFace.id },
    kind: "ribs",
    size: [6, 8],
    at: [1, 1],
    style: "fine",
    depth: 1,
    texture: "detail",
    uv_origin: [D.lid_metal[0], D.lid_metal[1]],
  }));
} catch (error) {
  log("motor_ribs_skip", String(error));
}

await shot("silhouette");

for (const group of ["skid", "cabinet", "tank", "power", "solids", "drum", "structure", "pulp_line", "motor"]) {
  try {
    await call("apply_texture", { id: group, texture: "detail", applyTo: "all" });
  } catch (error) {
    log("apply_skip_" + group, String(error));
  }
}

const cubes = await call("pixel_list");
writeFileSync(resolve(art, "cube-list.json"), JSON.stringify(cubes, null, 2));
log("cubes", cubes.length);

function regionFor(name, face) {
  if (name.startsWith("pulp_ring") || name.startsWith("water_ring")) return { texture: "detail", region_id: "port_blue", region: D.port_blue };
  if (name === "window" && face === "east") return { texture: "master", region_id: "cell_window", region: MASTER.cell_window };
  if (name === "controls" && face === "south") return { texture: "master", region_id: "electrolysis_controls", region: MASTER.electrolysis_controls };
  if (name === "latch" && face === "south") return { texture: "master", region_id: "service_latch", region: MASTER.service_latch };
  if (name === "water_fill") return { texture: "detail", region_id: "water_still", region: D.water_still };
  if (name === "hv_stub") return { texture: "master", region_id: "iron_stub", region: MASTER.iron_stub };
  if (name.startsWith("fibre_")) return { texture: "master", region_id: "glass_fibre", region: MASTER.glass_fibre };
  if (name.startsWith("overflow") || name.startsWith("pulp_tube") || name.startsWith("water_throat") || name.startsWith("pulp_housing") || name.startsWith("water_housing")) {
    return { texture: "detail", region_id: "pipe_wrap", region: D.pipe_wrap };
  }
  if (name.startsWith("foot") || name.startsWith("rail") || name.startsWith("pad") || name === "hopper" || name.startsWith("chute") || name.startsWith("mouth")) {
    return { texture: "detail", region_id: "found_metal", region: D.found_metal };
  }
  if (name.startsWith("cabinet") || name.startsWith("tank") || name === "power_body" || name === "controls" || name === "latch" || name === "window") {
    return { texture: "detail", region_id: "panel_metal", region: D.panel_metal };
  }
  return { texture: "detail", region_id: "shell_metal", region: D.shell_metal };
}

const batches = new Map();
const skipped = [];
for (const cube of cubes) {
  for (const face of ["north", "south", "east", "west", "up", "down"]) {
    const size = faceSize(cube.from, cube.to, face);
    if (size.some((n) => n <= 0)) continue;
    const spec = regionFor(cube.name, face);
    const [rw, rh] = spec.region.slice(2);
    if (size[0] > rw || size[1] > rh) {
      skipped.push({ name: cube.name, face, size, region: spec.region_id, rw, rh });
      continue;
    }
    const key = spec.texture + ":" + spec.region_id;
    if (!batches.has(key)) batches.set(key, { ...spec, assignments: [] });
    batches.get(key).assignments.push({ id: cube.uuid, face, crop: [0, 0, size[0], size[1]] });
  }
}
writeFileSync(resolve(art, "uv-skipped.json"), JSON.stringify(skipped, null, 2));
log("uv_skipped", skipped.length);
const bindings = [];
for (const batch of batches.values()) {
  for (let i = 0; i < batch.assignments.length; i += 60) {
    const slice = batch.assignments.slice(i, i + 60);
    const mapped = await call("pixel_uv_region", {
      texture: batch.texture,
      region_id: batch.region_id,
      region: batch.region,
      assignments: slice,
    });
    log("uv " + batch.region_id, mapped);
    if (mapped.bindings) bindings.push(...mapped.bindings);
  }
}
writeFileSync(resolve(art, "uv-bindings.json"), JSON.stringify(bindings, null, 2));

await shot("textured");

log("ports_eu", await call("pixel_ports", { action: "upsert", port: { id: "eu_in", label: "HV 512 EU", cell: [1, 0, 0], type: "energy", direction: "input", face: "north", resource: "eu" } }));
log("ports_pulp", await call("pixel_ports", { action: "upsert", port: { id: "pulp_in", label: "Mineral pulp", cell: [0, 1, 1], type: "fluid", direction: "input", face: "west", resource: "pulp" } }));
log("ports_water", await call("pixel_ports", { action: "upsert", port: { id: "water_out", label: "Clarified water", cell: [2, 0, 1], type: "fluid", direction: "output", face: "east", resource: "water" } }));
log("ports_solids", await call("pixel_ports", { action: "upsert", port: { id: "solids_out", label: "Solid concentrate", cell: [1, 0, 2], type: "item", direction: "output", face: "south", resource: "concentrate" } }));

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
    [".M.", "MMG", ".A."],
    [".M.", ".M.", "..."],
  ],
}));

const report = await call("pixel_multiblock_report");
writeFileSync(resolve(art, "multiblock-report.json"), JSON.stringify(report, null, 2));
log("report", report);
log("assert", await call("pixel_assert"));
try { log("quantize", await call("pixel_quantize")); } catch (error) { log("quantize_skip", String(error)); }

const clearance = await call("pixel_surface_audit", {
  clearances: [
    { from: [0, 22, 22], to: [14, 26, 24] },
    { from: [1, 22.2, 22.2], to: [4, 25.8, 25.8] },
    { from: [38, 8, 22], to: [48, 12, 24] },
    { from: [45, 7.2, 21.2], to: [47, 10.8, 24.8] },
    { from: [22, 5, 47], to: [26, 9, 48] },
  ],
});
writeFileSync(resolve(art, "clearance.json"), JSON.stringify(clearance, null, 2));
log("clearance", clearance);

const regions = [
  { id: "casing_side", texture: "master", rect: MASTER.casing_side },
  { id: "casing_top", texture: "master", rect: MASTER.casing_top },
  { id: "casing_bottom", texture: "master", rect: MASTER.casing_bottom },
  { id: "cell_window", texture: "master", rect: MASTER.cell_window },
  { id: "electrolysis_controls", texture: "master", rect: MASTER.electrolysis_controls },
  { id: "service_latch", texture: "master", rect: MASTER.service_latch },
  { id: "iron_stub", texture: "master", rect: MASTER.iron_stub },
  { id: "glass_fibre", texture: "master", rect: MASTER.glass_fibre },
  ...Object.entries(D).map(([id, rect]) => ({ id, texture: "detail", rect })),
];
const audit = await call("pixel_asset_audit", { density: true, regions, bindings });
writeFileSync(resolve(art, "asset-audit.json"), JSON.stringify(audit, null, 2));
log("audit", audit);

await raw("update_texture", { texture: "master", from_canvas: true });
await raw("update_texture", { texture: "detail", from_canvas: true });

try {
  log("machine", await call("pixel_machine", {
    action: "begin",
    id: "ic2hm:industrial-centrifuge",
    title: "Industrial Centrifuge",
    target: { game: "Minecraft Beta 1.7.3", loader: "ModLoaderMP + Forge 1.0.6", adapter: "visual-only" },
  }));
  const exported = await call("pixel_machine", { action: "export", draft: true });
  writeFileSync(resolve(art, "machine.contract.json"), JSON.stringify(exported.machine ?? exported, null, 2));
} catch (error) {
  log("machine_skip", String(error));
}

const savePath = resolve(art, "industrial-centrifuge.bbmodel").replaceAll("\\", "/");
try {
  log("export", await call("export_model", { codec_id: "project", path: savePath, max_content_length: 0 }));
} catch (error) {
  log("export_skip", String(error));
  log("eval_write", await call("risky_eval", {
    code: "var fs=requireNativeModule('fs');fs.writeFileSync(" + JSON.stringify(savePath) + ",JSON.stringify(Codecs.project.compile({raw:true})));'wrote'",
  }));
}

await shot("final");
const ports = await call("pixel_ports", { action: "export" });
writeFileSync(resolve(art, "ports.json"), JSON.stringify(ports, null, 2));
writeFileSync(resolve(art, "build-receipt.json"), JSON.stringify({
  project_id: info.project.uuid,
  cubes: cubes.length,
  skipped_uv: skipped,
  ports,
  report,
}, null, 2));
console.log("DONE", info.project.uuid, savePath);
