#!/usr/bin/env node
// Garde-Manger AI stack doctor.
// Verifies, in order: .env config, the AI provider (list models, text probe,
// vision probe), and optionally a running Garde-Manger API (health, recipes, scan).
//
//   node tools/check-ai-stack.mjs                 # provider checks only
//   node tools/check-ai-stack.mjs --api http://127.0.0.1:10000   # plus backend
//
// Reads .env from the repository root when present. Real environment wins.

import { readFileSync, existsSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { deflateSync } from "node:zlib";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const envFile = path.join(root, ".env");
if (existsSync(envFile)) {
  for (const line of readFileSync(envFile, "utf8").split("\n")) {
    const match = line.match(/^\s*([A-Z0-9_]+)\s*=\s*(.*)\s*$/);
    if (match && !(match[1] in process.env)) {
      process.env[match[1]] = match[2].replace(/^["']|["']$/g, "");
    }
  }
}

const apiIndex = process.argv.indexOf("--api");
const apiBase = apiIndex >= 0 ? process.argv[apiIndex + 1].replace(/\/$/, "") : null;
const groqKey = (process.env.GROQ_API_KEY || "").trim();
const baseUrl = (process.env.FREELLMAPI_BASE_URL || "").replace(/\/$/, "");
const apiKey = (process.env.FREELLMAPI_API_KEY || "").trim();
const openRouterKey = (process.env.OPENROUTER_API_KEY || "").trim();

// Same priority as lib/chat-provider.js: Groq > FreeLLMAPI > OpenRouter.
let providerName = null, providerBase = null, providerKey = null, recipeModel = null, visionModel = null;
if (groqKey) {
  providerName = "groq";
  providerBase = (process.env.GROQ_BASE_URL || "https://api.groq.com/openai/v1").replace(/\/$/, "");
  providerKey = groqKey;
  recipeModel = (process.env.GROQ_RECIPE_MODEL || "").trim() || "qwen/qwen3.8-27b";
  visionModel = (process.env.GROQ_VISION_MODEL || "").trim() || "qwen/qwen3.8-27b";
} else if (baseUrl && apiKey) {
  providerName = "freellmapi";
  providerBase = baseUrl;
  providerKey = apiKey;
  recipeModel = (process.env.FREELLMAPI_RECIPE_MODEL || "").trim() || "auto";
  visionModel = (process.env.FREELLMAPI_VISION_MODEL || "").trim() || "auto";
} else if (openRouterKey) {
  providerName = "openrouter";
  providerBase = "https://openrouter.ai/api/v1";
  providerKey = openRouterKey;
  recipeModel = (process.env.OPENROUTER_RECIPE_MODEL || "").trim() || "openrouter/free";
  visionModel = "auto";
}

function solidPngBase64(size) {
  const raw = Buffer.alloc(size * (size * 3 + 1));
  for (let y = 0; y < size; y += 1) {
    const row = y * (size * 3 + 1);
    for (let x = 0; x < size; x += 1) {
      const o = row + 1 + x * 3;
      raw[o] = (x * 4) % 256;
      raw[o + 1] = (y * 4) % 256;
      raw[o + 2] = 128;
    }
  }
  const table = [...Array(256)].map((_, n) => {
    let c = n;
    for (let k = 0; k < 8; k += 1) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    return c >>> 0;
  });
  const crc = (buf) => {
    let c = 0xffffffff;
    for (const b of buf) c = table[(c ^ b) & 255] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
  };
  const chunk = (type, data) => {
    const head = Buffer.alloc(4);
    head.writeUInt32BE(data.length);
    const tag = Buffer.from(type);
    const sum = Buffer.alloc(4);
    sum.writeUInt32BE(crc(Buffer.concat([tag, data])));
    return Buffer.concat([head, tag, data, sum]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(size, 0);
  ihdr.writeUInt32BE(size, 4);
  ihdr[8] = 8;
  ihdr[9] = 2;
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    chunk("IHDR", ihdr),
    chunk("IDAT", deflateSync(raw)),
    chunk("IEND", Buffer.alloc(0)),
  ]).toString("base64");
}

// Providers reject 1px images (Groq requires at least 32 px per side).
const probePng = solidPngBase64(64);
let failures = 0;
const ok = (label, detail = "") => console.log(`  ok    ${label}${detail ? `  (${detail})` : ""}`);
const bad = (label, detail = "") => { failures += 1; console.log(`  FAIL  ${label}${detail ? `  (${detail})` : ""}`); };
const info = (label) => console.log(`  ..    ${label}`);

async function postJson(url, headers, body, timeoutMs = 120000) {
  const response = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json", ...headers },
    body: JSON.stringify(body),
    signal: AbortSignal.timeout(timeoutMs),
  });
  const data = await response.json().catch(() => ({}));
  return { status: response.status, data };
}

async function getJson(url, headers, timeoutMs = 30000) {
  const response = await fetch(url, { headers, signal: AbortSignal.timeout(timeoutMs) });
  const data = await response.json().catch(() => ({}));
  return { status: response.status, data };
}

function contentText(message) {
  const raw = message?.content;
  if (typeof raw === "string") return raw;
  if (Array.isArray(raw)) return raw.map((p) => (typeof p === "string" ? p : p?.text || "")).join("");
  return "";
}

console.log("Garde-Manger AI stack check\n");

console.log("[1] Configuration");
if (providerName === "groq") ok("GROQ_API_KEY set (preferred provider)", providerBase);
else if (providerName === "freellmapi") ok("FREELLMAPI_BASE_URL + FREELLMAPI_API_KEY set", providerBase);
else if (providerName === "openrouter") info("Only OPENROUTER_API_KEY set; Groq and FreeLLMAPI absent");
else bad("no provider configured", "set GROQ_API_KEY, or FREELLMAPI_BASE_URL + FREELLMAPI_API_KEY, or OPENROUTER_API_KEY in .env");
if (providerName) {
  ok("active provider", providerName);
  ok("recipe model", recipeModel);
  ok("vision model", visionModel);
}
info(process.env.FRIDGEMIND_APP_TOKEN ? "FRIDGEMIND_APP_TOKEN set" : "FRIDGEMIND_APP_TOKEN empty (API accepts tokenless requests)");

const auth = { Authorization: `Bearer ${providerKey || ""}` };

if (providerKey) {
  console.log("\n[2] Provider reachability");
  try {
    const models = await getJson(`${providerBase}/models`, auth);
    if (models.status === 200) {
      const count = Array.isArray(models.data?.data) ? models.data.data.length : 0;
      ok("GET /v1/models authenticated", `${count} models listed`);
    } else {
      bad("GET /v1/models", `HTTP ${models.status} ${models.data?.error?.message || models.data?.error?.code || ""}`.trim());
    }
  } catch (error) {
    bad("provider unreachable", error.message);
  }

  console.log("\n[3] Text completion probe (chat, the /api/recipes path)");
  try {
    const chat = await postJson(`${providerBase}/chat/completions`, auth, {
      model: recipeModel,
      messages: [{ role: "user", content: 'Reply with exactly this JSON: {"ok":true}' }],
      response_format: { type: "json_object" },
      // Free-tier keys cap output tokens per minute; keep probes tiny.
      max_completion_tokens: 40,
      temperature: 0,
    });
    const text = contentText(chat.data?.choices?.[0]?.message);
    if (chat.status === 200 && text.trim()) ok("chat completion answered", `routed via ${chat.data?.model || recipeModel}`);
    else if (chat.status === 200) bad("chat completion answered empty", `finish_reason=${chat.data?.choices?.[0]?.finish_reason}`);
    else bad("chat completion", `HTTP ${chat.status} ${chat.data?.error?.message || chat.data?.error?.code || ""}`.trim());
    if (chat.status === 400 && JSON.stringify(chat.data).includes("response_format")) {
      info("this route rejects response_format; /api/recipes already retries without it");
    }
  } catch (error) {
    bad("chat completion request failed", error.message);
  }

  console.log("\n[4] Vision probe (image_url, the /api/scan path)");
  try {
    const vision = await postJson(`${providerBase}/chat/completions`, auth, {
      model: visionModel,
      messages: [{ role: "user", content: [
        { type: "text", text: "Reply with the single word: done" },
        { type: "image_url", image_url: { url: `data:image/png;base64,${probePng}` } },
      ] }],
      max_completion_tokens: 20,
      temperature: 0,
    });
    const text = contentText(vision.data?.choices?.[0]?.message);
    if (vision.status === 422 && JSON.stringify(vision.data).includes("no_vision_model")) {
      bad("vision probe", "no vision-capable model enabled in the router (enable Gemini or a vision model)");
    } else if (vision.status === 200 && text.trim()) ok("vision completion answered", `routed via ${vision.data?.model || visionModel}`);
    else if (vision.status === 200) info("vision call succeeded but returned no text (model may need a bigger image)");
    else bad("vision probe", `HTTP ${vision.status} ${vision.data?.error?.message || vision.data?.error?.code || ""}`.trim());
  } catch (error) {
    bad("vision probe request failed", error.message);
  }
}

if (apiBase) {
  console.log(`\n[5] Garde-Manger API at ${apiBase}`);
  const appToken = (process.env.FRIDGEMIND_APP_TOKEN || "").trim();
  const tokenHeaders = appToken ? { "X-FridgeMind-Token": appToken } : {};
  try {
    const health = await getJson(`${apiBase}/health`, {});
    health.status === 200 && health.data?.status === "ok"
      ? ok("GET /health")
      : bad("GET /health", `HTTP ${health.status}`);
  } catch (error) {
    bad("API unreachable", error.message);
  }
  try {
    const recipes = await postJson(`${apiBase}/api/recipes`, tokenHeaders, {
      ingredients: [{ name: "eggs", quantity: "3", unit: "piece", expiryDate: null }],
      servings: 2,
      dietaryPreferences: "",
      language: "English",
    });
    Array.isArray(recipes.data?.recipes) && recipes.data.recipes.length > 0
      ? ok("POST /api/recipes", `${recipes.data.recipes.length} recipes, first: "${recipes.data.recipes[0].title}"`)
      : bad("POST /api/recipes", `HTTP ${recipes.status} ${recipes.data?.error || "no recipes"}`);
  } catch (error) {
    bad("POST /api/recipes failed", error.message);
  }
  try {
    const scan = await postJson(`${apiBase}/api/scan`, tokenHeaders, {
      mode: "products",
      // The API requires at least 100 base64 chars; the probe image clears it.
      imageBase64: probePng,
    });
    if (scan.status === 200) ok("POST /api/scan", `${(scan.data?.items || []).length} items found on a blank pixel (0 is fine)`);
    else bad("POST /api/scan", `HTTP ${scan.status} ${scan.data?.error || ""}`.trim());
  } catch (error) {
    bad("POST /api/scan failed", error.message);
  }
} else {
  console.log("\n[5] Garde-Manger API: skipped (pass --api http://127.0.0.1:10000 to include it)");
}

console.log(failures === 0 ? "\nAll checks passed." : `\n${failures} check(s) failed.`);
process.exit(failures === 0 ? 0 : 1);
