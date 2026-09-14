import { writeFileSync, copyFileSync, mkdirSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { connect, call, raw, saveImages } from "./mcp.mjs";

const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const preview = resolve(art, "preview");
mkdirSync(preview, { recursive: true });
const log = (s, v) => { console.log(s, typeof v === "string" ? v : JSON.stringify(v).slice(0, 400)); return v; };

await connect();
log("info", await call("get_project_info"));

const cubes = await call("pixel_list");
const problem = "d4411a9e-fe0f-9026-b2ea-4f2294de78fd";
log("problem_cube", cubes.find((c) => c.uuid.startsWith("d4411a9e") || c.uuid === problem));

for (const cube of cubes) {
  if (!cube.name.startsWith("cabinet_body")) continue;
  const hit = cube.to[2] > 47 && cube.from[2] < 48 && cube.to[1] > 10 && cube.from[1] < 18 && cube.to[0] > 12 && cube.from[0] < 32;
  if (!hit) continue;
  const from = [Math.max(cube.from[0], 12), Math.max(cube.from[1], 10), Math.max(cube.from[2], 47)];
  const to = [Math.min(cube.to[0], 32), Math.min(cube.to[1], 18), Math.min(cube.to[2], 48)];
  if (to.every((n, i) => n > from[i])) {
    try { log("notch " + cube.name, await call("pixel_notch", { id: cube.uuid, from, to })); }
    catch (error) { log("notch_skip " + cube.name, String(error)); }
  }
}

log("multiblock", await call("pixel_multiblock_define", {
  fit: "aabb", master: [1, 0, 2], trigger: [1, 0, 2],
  palette: {
    I: { block: "minecraft:iron_block", label: "Skid iron", role: "structure" },
    M: { block: "ic2:machine_block", label: "Machine casing", role: "engineering" },
    A: { block: "ic2:advanced_machine_block", label: "Controller", role: "controller" },
    G: { block: "ic2:reinforced_glass", label: "Water tank glass", role: "decorative" },
  },
  layers: [
    ["IMI", "MMG", "IAM"],
    ["MMG", "MMG", "MA."],
    ["MMM", "MMM", "..."],
  ],
}));
const report = await call("pixel_multiblock_report");
writeFileSync(resolve(art, "multiblock-report.json"), JSON.stringify(report, null, 2));
log("formed_visual", report.formed_visual?.ok);
log("air", report.formed_visual?.issues?.visual_in_air ?? []);

if (problem) {
  const cube = cubes.find((c) => c.uuid === problem);
  if (cube) {
    const dx = cube.to[0] - cube.from[0], dz = cube.to[2] - cube.from[2];
    try {
      log("fix_uv", await call("pixel_uv_region", {
        texture: "detail", region_id: "shell_metal", region: [0, 0, 48, 32],
        assignments: [
          { id: cube.uuid, face: "up", crop: [0, 0, dx, dz] },
          { id: cube.uuid, face: "down", crop: [0, 0, dx, dz] },
        ],
      }));
    } catch (error) { log("fix_uv_skip", String(error)); }
  }
}

await raw("update_texture", { texture: "master", from_canvas: true });
await raw("update_texture", { texture: "detail", from_canvas: true });
const audit = await call("pixel_asset_audit", { density: true });
writeFileSync(resolve(art, "asset-audit.json"), JSON.stringify(audit, null, 2));
log("audit", { ok: audit.ok, n: audit.issues?.length });
log("assert", await call("pixel_assert"));

const savePath = resolve(art, "industrial-centrifuge.bbmodel").replaceAll("\\", "/");
log("export", await call("export_model", { codec_id: "project", path: savePath, max_content_length: 0 }));

await call("pixel_guides", { show: false });
const shots = await raw("pixel_preview", { views: ["iso", "north", "east", "up"] });
saveImages(shots, preview, "deliver");

const copy = resolve(art, "industrial-centrifuge.reopen.bbmodel");
copyFileSync(resolve(art, "industrial-centrifuge.bbmodel"), copy);
const reopened = await call("pixel_from_bbmodel", { path: copy.replaceAll("\\", "/"), new_project: true });
log("reopen", reopened);
const reopenInfo = await call("get_project_info");
log("reopen_info", reopenInfo);
const reopenAudit = await call("pixel_asset_audit", { density: true });
writeFileSync(resolve(art, "reopen-audit.json"), JSON.stringify({ info: reopenInfo, audit: { ok: reopenAudit.ok, issues: reopenAudit.issues?.length } }, null, 2));
log("reopen_audit", { ok: reopenAudit.ok, n: reopenAudit.issues?.length, cubes: reopenInfo.counts });

await call("pixel_guides", { show: false });
const reopenShots = await raw("pixel_preview", { views: ["iso"] });
saveImages(reopenShots, preview, "reopen");
console.log("CLOSEOUT");
