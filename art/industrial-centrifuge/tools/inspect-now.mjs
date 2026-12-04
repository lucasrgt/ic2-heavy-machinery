import { writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { connect, call } from "./mcp.mjs";

const art = resolve(dirname(fileURLToPath(import.meta.url)), "..");
await connect();
const sync = await call("workspace_sync");
const info = await call("get_project_info");
const outline = await call("list_outline", { include_cubes: true, include_meshes: true, max_depth: 4 });
const cubes = await call("pixel_list");
const faces = await call("risky_eval", {
  read_only: true,
  code: "Mesh.all.map(m=>({name:m.name,uuid:m.uuid,faces:Object.keys(m.faces||{})}))",
});
writeFileSync(resolve(art, "inspect-now.json"), JSON.stringify({ sync, info, cubes: cubes.length, cube_names: cubes.map(c=>c.name), faces, outline }, null, 2));
console.log(JSON.stringify({ project: info.project, counts: info.counts, cubes: cubes.length, meshes: faces }, null, 2));
