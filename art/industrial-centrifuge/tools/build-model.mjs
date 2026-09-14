import { mkdirSync, writeFileSync, readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { connect, call, raw, saveImages, projectId, resync } from "./mcp.mjs";

const here = dirname(fileURLToPath(import.meta.url));
const art = resolve(here, "..");
const repo = resolve(art, "../../../../../");
const preview = resolve(art, "preview");
const masterPng = resolve(repo, ".agents/skills/ic2-style-replicator/assets/ic2-master-v1.png");
const detailPng = resolve(art, "detail-atlas.png");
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

async function shot(prefix, views = ["iso", "north", "east", "up"]) {
  const result = await raw("pixel_preview", { views });
  const files = saveImages(result, preview, prefix);
  writeFileSync(resolve(preview, prefix + "-assert.json"), JSON.stringify(result.content?.find((c) => c.type === "text") ? JSON.parse(result.content.find((c) => c.type === "text").text) : {}, null, 2));
  console.log("preview", prefix, files.map((f) => f.split(/[/\\]/).pop()).join(", "));
  return files;
}

const log = (step, value) => {
  const text = typeof value === "string" ? value : JSON.stringify(value);
  console.log(step, text.length > 400 ? text.slice(0, 400) + "…" : text);
  return value;
};

await connect();
const before = await call("workspace_sync");
writeFileSync(resolve(art, "workspace-before.json"), JSON.stringify(before, null, 2));
log("workspace", { active: before.project_id, name: before.name, tabs: before.projects?.map((p) => p.name) });

const info = await call("get_project_info");
const emptyCentrifuge = info.project?.name === "industrial-centrifuge" && (info.counts?.cubes ?? 0) === 0 && (info.counts?.meshes ?? 0) === 0;
log("active_info", info);
const began = await call("pixel_begin", {
  name: "industrial-centrifuge",
  model_style: "detailed",
  kind: "machine",
  size: [3, 3, 3],
  format: "free",
  fit: "aabb",
  new_project: !emptyCentrifuge,
  guides: true,
});
log("begin", began);
const uuid = began.project_id;
if (!uuid) throw new Error("pixel_begin did not return project_id");

await call("pixel_guides", { show: true, cells: "all", bounds: true, face_grid: "outer" });

await raw("create_texture", { name: "master", data: masterPng.replaceAll("\\", "/") });
await raw("create_texture", { name: "detail", data: detailPng.replaceAll("\\", "/") });
log("textures", await call("list_textures"));

async function boxes(group, items) {
  return call("pixel_place", {
    boxes: items.map(([name, from, to]) => ({ name, from, to, group })),
  });
}

await boxes("skid", [
  ["foot_nw", [2, 0, 2], [6, 4, 6]],
  ["foot_ne", [42, 0, 2], [46, 4, 6]],
  ["foot_sw", [2, 0, 42], [6, 4, 46]],
  ["foot_se", [42, 0, 42], [46, 4, 46]],
  ["rail_n", [6, 1, 2], [42, 3, 6]],
  ["rail_s", [6, 1, 42], [42, 3, 46]],
  ["rail_w", [2, 1, 6], [6, 3, 42]],
  ["rail_e", [42, 1, 6], [46, 3, 42]],
  ["pad_n", [18, 1, 12], [26, 3, 14]],
  ["pad_s", [18, 1, 26], [26, 3, 28]],
  ["pad_w", [12, 1, 18], [14, 3, 22]],
  ["pad_e", [30, 1, 18], [32, 3, 22]],
]);

const meshTex = { texture: "detail", uv_origin: [D.shell_metal[0], D.shell_metal[1]] };
log("floor", await call("pixel_cylinder", { name: "bowl_floor", center: [22, 8, 20], radius: 10, length: 2, axis: "y", group: "drum", ...meshTex }));
log("lower", await call("pixel_ring", { name: "bowl_lower", center: [22, 10, 20], radius: 10, thickness: 2, depth: 6, axis: "y", group: "drum", ...meshTex }));
log("upper", await call("pixel_ring", { name: "bowl_upper", center: [22, 26, 20], radius: 10, thickness: 2, depth: 6, axis: "y", group: "drum", ...meshTex }));
log("lid", await call("pixel_cylinder", { name: "bowl_lid", center: [22, 32, 20], radius: 10, length: 2, axis: "y", group: "drum", ...meshTex }));
for (const [name, y] of [["band_low", 10], ["band_cage_lo", 16], ["band_cage_hi", 26], ["band_lid", 32]]) {
  log(name, await call("pixel_ring", { name, center: [22, y, 20], radius: 11, thickness: 1, depth: 2, axis: "y", group: "drum", ...meshTex }));
}
log("shaft", await call("pixel_cylinder", { name: "drive_shaft", center: [22, 16, 20], radius: 2, length: 16, axis: "y", group: "drum", texture: "detail", uv_origin: [D.recess_metal[0], D.recess_metal[1]] }));
log("motor", await call("pixel_cylinder", { name: "motor_body", center: [22, 34, 20], radius: 6, length: 10, axis: "y", group: "motor", ...meshTex }));
log("motor_cap", await call("pixel_cylinder", { name: "motor_cap", center: [22, 44, 20], radius: 5, length: 2, axis: "y", group: "motor", texture: "detail", uv_origin: [D.lid_metal[0], D.lid_metal[1]] }));

await boxes("drum", [
  ["cage_n", [21, 16, 10], [23, 26, 12]],
  ["cage_s", [21, 16, 28], [23, 26, 30]],
  ["cage_w", [12, 16, 19], [14, 26, 21]],
  ["cage_e", [30, 16, 19], [32, 26, 21]],
  ["cage_nw", [14, 16, 12], [16, 26, 14]],
  ["cage_ne", [28, 16, 12], [30, 26, 14]],
  ["cage_sw", [14, 16, 26], [16, 26, 28]],
  ["cage_se", [28, 16, 26], [30, 26, 28]],
]);

await boxes("cabinet", [
  ["cabinet_body", [10, 4, 34], [32, 22, 48]],
  ["cabinet_lid", [10, 22, 34], [32, 24, 46]],
  ["controls", [12, 10, 47], [26, 18, 48]],
  ["latch", [26, 10, 47], [32, 18, 48]],
]);

await boxes("tank", [
  ["tank_body", [34, 4, 12], [47, 22, 30]],
  ["tank_lid", [34, 22, 12], [47, 24, 30]],
  ["water_fill", [36, 6, 14], [46, 14, 28]],
  ["window", [47, 5, 16], [48, 22, 26]],
]);

await boxes("power", [
  ["power_body", [16, 4, 3], [32, 20, 11]],
  ["hv_stub", [18, 6, 0], [30, 18, 3]],
  ["fibre_rise", [22, 16, 6], [26, 34, 10]],
  ["fibre_run", [22, 34, 10], [26, 38, 16]],
]);

await boxes("solids", [
  ["hopper", [16, 4, 16], [28, 8, 28]],
  ["chute", [20, 4, 28], [26, 10, 44]],
  ["mouth", [21, 4, 44], [27, 10, 48]],
]);

log("pulp_housing", await call("pixel_frame", { name: "pulp_housing", from: [0, 21, 21], to: [2, 27, 27], thickness: 1, depth: 2, axis: "x" }));
log("pulp_ring", await call("pixel_frame", { name: "pulp_ring", from: [2, 22, 22], to: [3, 26, 26], thickness: 1, depth: 1, axis: "x" }));
log("pulp_tube", await call("pixel_pipe", { name: "pulp_tube", from: [3, 22, 22], to: [14, 26, 26], thickness: 1 }));

log("water_housing", await call("pixel_frame", { name: "water_housing", from: [46, 6, 20], to: [48, 12, 26], thickness: 1, depth: 2, axis: "x" }));
log("water_ring", await call("pixel_frame", { name: "water_ring", from: [46, 7, 21], to: [47, 11, 25], thickness: 1, depth: 1, axis: "x" }));
log("water_throat", await call("pixel_pipe", { name: "water_throat", from: [38, 8, 22], to: [46, 12, 26], thickness: 1 }));
log("overflow_h", await call("pixel_pipe", { name: "overflow_h", from: [32, 28, 18], to: [40, 32, 22], thickness: 1 }));
log("overflow_v", await call("pixel_pipe", { name: "overflow_v", from: [36, 20, 18], to: [40, 28, 22], thickness: 1 }));

try {
  await call("pixel_group", { group: "pulp_line", ids: ["pulp_housing_down", "pulp_housing_up", "pulp_housing_north", "pulp_housing_south", "pulp_ring_down", "pulp_ring_up", "pulp_ring_north", "pulp_ring_south"] });
} catch (error) {
  log("pulp_group_skip", String(error));
}
try {
  await call("pixel_notch", { id: "mouth", from: [22, 5, 47], to: [26, 9, 48] });
} catch (error) {
  log("mouth_notch_skip", String(error));
}

const motorFaces = await call("pixel_surface", { surface: { element: "motor_body", face: "north" } });
log("motor_face", motorFaces);
try {
  log("motor_ribs", await call("pixel_surface_detail", {
    name: "motor_ribs",
    surface: { element: "motor_body", face: "north" },
    kind: "ribs",
    size: [8, 8],
    at: [2, 1],
    style: "fine",
    depth: 1,
    texture: "detail",
    uv_origin: [D.lid_metal[0], D.lid_metal[1]],
  }));
} catch (error) {
  log("motor_ribs_skip", String(error));
}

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

await shot("silhouette");

await call("apply_texture", { id: "skid", texture: "detail", applyTo: "all" });
await call("apply_texture", { id: "cabinet", texture: "detail", applyTo: "all" });
await call("apply_texture", { id: "tank", texture: "detail", applyTo: "all" });
await call("apply_texture", { id: "power", texture: "detail", applyTo: "all" });
await call("apply_texture", { id: "solids", texture: "detail", applyTo: "all" });
await call("apply_texture", { id: "drum", texture: "detail", applyTo: "all" });
await call("apply_texture", { id: "structure", texture: "detail", applyTo: "all" });

const cubes = await call("pixel_list");
writeFileSync(resolve(art, "cube-list.json"), JSON.stringify(cubes, null, 2));
log("cubes", cubes.length);

const named = Object.fromEntries(cubes.map((c) => [c.name, c]));
function regionFor(name, face) {
  if (name.startsWith("pulp_ring") || name.startsWith("water_ring")) return { texture: "detail", region_id: "port_blue", region: D.port_blue };
  if (name === "window") return { texture: "master", region_id: "cell_window", region: MASTER.cell_window };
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
  if (name.startsWith("cabinet") || name.startsWith("tank") || name === "power_body") {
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
    let spec = regionFor(cube.name, face);
    if (cube.name === "controls" && face !== "south") spec = { texture: "detail", region_id: "panel_metal", region: D.panel_metal };
    if (cube.name === "latch" && face !== "south") spec = { texture: "detail", region_id: "panel_metal", region: D.panel_metal };
    if (cube.name === "window" && face !== "east") spec = { texture: "detail", region_id: "panel_metal", region: D.panel_metal };
    const [rw, rh] = spec.region.slice(2);
    if (size[0] > rw || size[1] > rh) {
      skipped.push({ name: cube.name, face, size, region: spec.region_id, rw, rh });
      continue;
    }
    const key = spec.texture + ":" + spec.region_id;
    if (!batches.has(key)) batches.set(key, { ...spec, assignments: [] });
    batches.get(key).assignments.push({
      id: cube.uuid,
      face,
      crop: [0, 0, size[0], size[1]],
    });
  }
}
writeFileSync(resolve(art, "uv-skipped.json"), JSON.stringify(skipped, null, 2));
const bindings = [];
for (const batch of batches.values()) {
  const chunk = 80;
  for (let i = 0; i < batch.assignments.length; i += chunk) {
    const slice = batch.assignments.slice(i, i + chunk);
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

log("report", await call("pixel_multiblock_report"));
log("assert", await call("pixel_assert"));
log("quantize", await call("pixel_quantize"));

const clearance = await call("pixel_surface_audit", {
  clearances: [
    { from: [0, 22, 22], to: [14, 26, 24] },
    { from: [1, 22.5, 22.5], to: [4, 25.5, 25.5] },
    { from: [38, 8, 22], to: [48, 12, 24] },
    { from: [45, 8.5, 22.5], to: [47, 11.5, 25.5] },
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

await call("pixel_machine", {
  action: "begin",
  id: "ic2hm:industrial-centrifuge",
  title: "Industrial Centrifuge",
  target: { game: "Minecraft Beta 1.7.3", loader: "ModLoaderMP + Forge 1.0.6", adapter: "visual-only" },
});
const machine = await call("pixel_machine", { action: "export", draft: true });
writeFileSync(resolve(art, "machine.contract.json"), JSON.stringify(machine.machine ?? machine, null, 2));

const savePath = resolve(art, "industrial-centrifuge.bbmodel").replaceAll("\\", "/");
try {
  log("export", await call("export_model", { codec_id: "project", path: savePath, max_content_length: 0 }));
} catch (error) {
  log("export_skip", String(error));
  const written = await call("risky_eval", {
    code: "var fs=requireNativeModule('fs');fs.writeFileSync(" + JSON.stringify(savePath) + ",JSON.stringify(Codecs.project.compile({raw:true})));'wrote'",
  });
  log("eval_write", written);
}
log("saved", { project: uuid, path: savePath });

await shot("final");
writeFileSync(resolve(art, "build-receipt.json"), JSON.stringify({
  project_id: uuid,
  before_tabs: before.projects,
  cubes: cubes.length,
  skipped_uv: skipped,
  ports: await call("pixel_ports", { action: "export" }),
}, null, 2));
console.log("DONE", uuid);
