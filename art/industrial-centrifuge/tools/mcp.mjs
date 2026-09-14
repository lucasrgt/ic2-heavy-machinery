const endpoint = "http://localhost:3000/bb-mcp";
let session;
let sequence = 0;
let expected;
const fs = await import("node:fs");
const path = await import("node:path");

export async function rpc(method, params) {
  const headers = {
    "content-type": "application/json",
    accept: "application/json, text/event-stream",
  };
  if (session) headers["mcp-session-id"] = session;
  const response = await fetch(endpoint, {
    method: "POST",
    headers,
    body: JSON.stringify({ jsonrpc: "2.0", id: ++sequence, method, params }),
    signal: AbortSignal.timeout(120000),
  });
  session = response.headers.get("mcp-session-id") ?? session;
  const text = await response.text();
  const body =
    text.startsWith("event:") || text.startsWith("data:")
      ? JSON.parse(text.split("\n").find((line) => line.startsWith("data:")).slice(5))
      : JSON.parse(text);
  if (body.error) throw new Error(JSON.stringify(body.error));
  return body.result;
}

export function data(result) {
  let value =
    result.content?.filter((item) => item.type === "text").map((item) => item.text).join("\n") ?? result;
  for (let n = 0; n < 3 && typeof value === "string"; n++) {
    try {
      value = JSON.parse(value);
    } catch {
      break;
    }
  }
  return value;
}

export async function connect() {
  await rpc("initialize", {
    protocolVersion: "2024-11-05",
    capabilities: {},
    clientInfo: { name: "ic2-industrial-centrifuge", version: "1" },
  });
}

export async function call(name, args = {}) {
  const payload = { ...args };
  if (expected && payload.expected_project_id === undefined) payload.expected_project_id = expected;
  const result = await rpc("tools/call", { name, arguments: payload });
  const metaId = result._meta?.blockbench?.project_id;
  if (metaId) expected = metaId;
  if (result.isError) throw new Error(name + ": " + JSON.stringify(data(result)));
  return data(result);
}

export async function raw(name, args = {}) {
  const payload = { ...args };
  if (expected && payload.expected_project_id === undefined) payload.expected_project_id = expected;
  const result = await rpc("tools/call", { name, arguments: payload });
  const metaId = result._meta?.blockbench?.project_id;
  if (metaId) expected = metaId;
  if (result.isError) throw new Error(name + ": " + JSON.stringify(data(result)));
  return result;
}

export function projectId() {
  return expected;
}

export function saveImages(result, directory, prefix) {
  fs.mkdirSync(directory, { recursive: true });
  const saved = [];
  let index = 0;
  for (const item of result.content ?? []) {
    if (item.type === "image" && item.data) {
      const file = path.join(directory, `${prefix}-${index}.png`);
      fs.writeFileSync(file, Buffer.from(item.data, "base64"));
      saved.push(file);
      index += 1;
    }
  }
  return saved;
}

export async function resync() {
  expected = undefined;
  const info = await call("get_project_info");
  expected = info.project?.uuid ?? info.project_id ?? expected;
  return info;
}
