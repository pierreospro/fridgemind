import assert from "node:assert/strict";
import { afterEach, beforeEach, describe, test } from "node:test";
import { resetRateLimitBuckets } from "../api/guard.js";
import { createApp } from "../server.js";

const ENV_KEYS = [
  "FRIDGEMIND_APP_TOKEN",
  "FRIDGEMIND_TESTER_TOKEN",
  "FRIDGEMIND_IMAGE_GENERATION_ENABLED",
  "FRIDGEMIND_JSON_BODY_LIMIT",
  "FRIDGEMIND_RATE_LIMIT_WINDOW_MS",
  "FRIDGEMIND_RECIPES_PER_WINDOW",
  "FRIDGEMIND_SCANS_PER_WINDOW",
  "FRIDGEMIND_IMAGES_PER_WINDOW",
  "OPENROUTER_API_KEY",
  "OPENROUTER_IMAGE_MODEL",
  "OPENROUTER_RECIPE_MODEL",
  "FREELLMAPI_API_KEY",
  "FREELLMAPI_BASE_URL",
  "FREELLMAPI_RECIPE_MODEL",
  "FREELLMAPI_VISION_MODEL",
  "GROQ_API_KEY",
  "GROQ_BASE_URL",
  "GROQ_RECIPE_MODEL",
  "GROQ_VISION_MODEL",
  "TRUST_PROXY_HOPS"
];

const ORIGINAL = Object.fromEntries(ENV_KEYS.map((key) => [key, process.env[key]]));
const originalFetch = globalThis.fetch;

function restoreEnv() {
  for (const [key, value] of Object.entries(ORIGINAL)) {
    if (value == null) delete process.env[key];
    else process.env[key] = value;
  }
  globalThis.fetch = originalFetch;
  resetRateLimitBuckets();
}

beforeEach(() => {
  for (const key of ENV_KEYS) delete process.env[key];
});

afterEach(restoreEnv);

async function withServer(fn) {
  const app = createApp();
  const server = app.listen(0, "127.0.0.1");
  await new Promise((resolve) => server.once("listening", resolve));
  const { port } = server.address();
  try {
    await fn(`http://127.0.0.1:${port}`);
  } finally {
    await new Promise((resolve, reject) => server.close((error) => (error ? reject(error) : resolve())));
  }
}

async function postJson(base, path, { token, testerToken, body, contentType = "application/json", rawBody } = {}) {
  const headers = {};
  if (contentType) headers["Content-Type"] = contentType;
  if (token) headers["X-FridgeMind-Token"] = token;
  if (testerToken) headers["X-FridgeMind-Tester-Token"] = testerToken;
  const response = await fetch(`${base}${path}`, {
    method: "POST",
    headers,
    body: rawBody ?? (body === undefined ? undefined : JSON.stringify(body))
  });
  const text = await response.text();
  let parsed = {};
  try {
    parsed = text ? JSON.parse(text) : {};
  } catch {
    parsed = { raw: text };
  }
  return { status: response.status, body: parsed, headers: response.headers };
}

describe("HTTP guards", { concurrency: 1 }, () => {
  test("health stays open and an unset token does not block the routes", async () => {
    delete process.env.FRIDGEMIND_APP_TOKEN;
    delete process.env.OPENROUTER_API_KEY;
    delete process.env.FREELLMAPI_API_KEY;
    delete process.env.FREELLMAPI_BASE_URL;
    delete process.env.GROQ_API_KEY;
    resetRateLimitBuckets();
    const warnings = [];
    const originalWarn = console.warn;
    console.warn = (...args) => { warnings.push(args.join(" ")); };
    try {
      await withServer(async (base) => {
        const health = await fetch(`${base}/health`);
        assert.equal(health.status, 200);
        assert.deepEqual(await health.json(), { status: "ok", service: "gardemanger-ai-api" });

        const recipes = await postJson(base, "/api/recipes", { body: {}, token: "ignored-when-unset" });
        assert.equal(recipes.status, 503);
        assert.equal(recipes.body.code, undefined);
        assert.equal(recipes.body.error, "AI service is not configured yet.");

        const scan = await postJson(base, "/api/scan", { body: {} });
        assert.equal(scan.status, 400);
        assert.match(scan.body.error, /valid image/i);

        const image = await postJson(base, "/api/product-image", { body: {} });
        assert.equal(image.status, 503);
        assert.match(image.body.error, /OPENROUTER_API_KEY/);

        const wrongMethod = await fetch(`${base}/api/recipes`);
        assert.equal(wrongMethod.status, 405);
      });
    } finally {
      console.warn = originalWarn;
    }
    assert.match(warnings.join("\n"), /FRIDGEMIND_APP_TOKEN is not set/);
  });

  test("rejects a missing or wrong app token before checking the OpenRouter key", async () => {
    process.env.FRIDGEMIND_APP_TOKEN = "launch-token";
    delete process.env.OPENROUTER_API_KEY;
    delete process.env.FREELLMAPI_API_KEY;
    delete process.env.FREELLMAPI_BASE_URL;
    delete process.env.FREELLMAPI_RECIPE_MODEL;
    delete process.env.GROQ_API_KEY;
    await withServer(async (base) => {
      const missing = await postJson(base, "/api/recipes", { body: {} });
      assert.equal(missing.status, 401);
      assert.equal(missing.body.code, "unauthorized");
      assert.match(missing.body.error, /update the app/);

      const wrong = await postJson(base, "/api/recipes", { token: "other-token", body: {} });
      assert.equal(wrong.status, 401);

      const accepted = await postJson(base, "/api/recipes", { token: "launch-token", body: {} });
      assert.equal(accepted.status, 503);
      assert.equal(accepted.body.error, "AI service is not configured yet.");
    });
  });

  test("returns JSON for invalid JSON and oversized bodies", async () => {
    process.env.FRIDGEMIND_APP_TOKEN = "launch-token";
    process.env.FRIDGEMIND_JSON_BODY_LIMIT = "1kb";
    await withServer(async (base) => {
      const invalid = await postJson(base, "/api/recipes", {
        token: "launch-token",
        rawBody: "{",
      });
      assert.equal(invalid.status, 400);
      assert.equal(invalid.body.error, "Request body must be valid JSON.");

      const oversized = await postJson(base, "/api/recipes", {
        token: "launch-token",
        body: { ingredients: [{ name: "x".repeat(2000) }] }
      });
      assert.equal(oversized.status, 413);
      assert.equal(oversized.body.code, "payload_too_large");
      assert.match(oversized.body.error, /too large/);
    });
  });

  test("validates recipes before spending quota and rate limits the AI call", async () => {
    process.env.FRIDGEMIND_APP_TOKEN = "launch-token";
    process.env.OPENROUTER_API_KEY = "test-key";
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "1";
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "60000";
    resetRateLimitBuckets();
    let calls = 0;
    globalThis.fetch = async (url, options) => {
      if (!String(url).includes("openrouter.ai")) return originalFetch(url, options);
      calls += 1;
      return new Response(JSON.stringify({ error: { message: "stub" } }), {
        status: 500,
        headers: { "Content-Type": "application/json" }
      });
    };

    const validBody = { ingredients: [{ name: "Eggs", quantity: "2", unit: "piece" }], servings: 2, language: "Auto" };
    await withServer(async (base) => {
      const firstInvalid = await postJson(base, "/api/recipes", { token: "launch-token", body: {} });
      const secondInvalid = await postJson(base, "/api/recipes", { token: "launch-token", body: { ingredients: [] } });
      assert.equal(firstInvalid.status, 400);
      assert.equal(secondInvalid.status, 400);
      assert.equal(calls, 0);

      const allowed = await postJson(base, "/api/recipes", { token: "launch-token", body: validBody });
      assert.equal(allowed.status, 502);
      assert.equal(calls, 2);

      const limited = await postJson(base, "/api/recipes", { token: "launch-token", body: validBody });
      assert.equal(limited.status, 429);
      assert.equal(limited.body.code, "rate_limited");
      assert.match(limited.body.error, /wait a little while/);
      assert.match(limited.headers.get("retry-after"), /^[1-9]\d*$/);
      assert.equal(calls, 2);
    });
  });

  test("uses the proxy-appended IP so a spoofed X-Forwarded-For cannot mint a new quota", async () => {
    process.env.FRIDGEMIND_APP_TOKEN = "launch-token";
    process.env.OPENROUTER_API_KEY = "test-key";
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "1";
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "60000";
    process.env.TRUST_PROXY_HOPS = "1";
    resetRateLimitBuckets();
    globalThis.fetch = async (url, options) => {
      if (!String(url).includes("openrouter.ai")) return originalFetch(url, options);
      return new Response(JSON.stringify({ error: { message: "stub" } }), {
        status: 500,
        headers: { "Content-Type": "application/json" }
      });
    };
    const body = JSON.stringify({ ingredients: [{ name: "Eggs" }] });
    await withServer(async (base) => {
      const send = (forwardedFor) => fetch(`${base}/api/recipes`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "X-FridgeMind-Token": "launch-token",
          "X-Forwarded-For": forwardedFor
        },
        body
      });
      assert.equal((await send("198.51.100.9, 203.0.113.50")).status, 502);
      assert.equal((await send("203.0.113.99, 203.0.113.50")).status, 429);
      assert.equal((await send("198.51.100.9, 203.0.113.51")).status, 502);
    });
  });

  test("still rate limits recipes and scans when the app token is unset", async () => {
    delete process.env.FRIDGEMIND_APP_TOKEN;
    process.env.OPENROUTER_API_KEY = "test-key";
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "1";
    process.env.FRIDGEMIND_SCANS_PER_WINDOW = "1";
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "60000";
    resetRateLimitBuckets();
    const warnings = [];
    const originalWarn = console.warn;
    console.warn = (...args) => { warnings.push(args.join(" ")); };
    globalThis.fetch = async (url, options) => {
      if (!String(url).includes("openrouter.ai")) return originalFetch(url, options);
      return new Response(JSON.stringify({ error: { message: "stub" } }), {
        status: 500,
        headers: { "Content-Type": "application/json" }
      });
    };
    const recipeBody = { ingredients: [{ name: "Eggs", quantity: "2", unit: "piece" }] };
    const scanBody = { imageBase64: "a".repeat(120), mode: "products" };
    try {
      await withServer(async (base) => {
        const firstRecipe = await postJson(base, "/api/recipes", { token: "not-configured", body: recipeBody });
        const secondRecipe = await postJson(base, "/api/recipes", { body: recipeBody });
        assert.equal(firstRecipe.status, 502);
        assert.equal(secondRecipe.status, 429);
        assert.equal(secondRecipe.body.code, "rate_limited");

        const firstScan = await postJson(base, "/api/scan", { body: scanBody });
        const secondScan = await postJson(base, "/api/scan", { body: scanBody });
        assert.equal(firstScan.status, 502);
        assert.equal(secondScan.status, 429);
      });
    } finally {
      console.warn = originalWarn;
    }
    assert.match(warnings.join("\n"), /Rate limits still apply/);
  });

  test("a valid tester token bypasses rate limits and an invalid or unset one does not", async () => {
    delete process.env.FRIDGEMIND_APP_TOKEN;
    process.env.OPENROUTER_API_KEY = "test-key";
    process.env.OPENROUTER_IMAGE_MODEL = "image-test";
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "1";
    process.env.FRIDGEMIND_SCANS_PER_WINDOW = "1";
    process.env.FRIDGEMIND_IMAGES_PER_WINDOW = "1";
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "60000";
    resetRateLimitBuckets();
    globalThis.fetch = async (url, options) => {
      if (!String(url).includes("openrouter.ai")) return originalFetch(url, options);
      return new Response(JSON.stringify({ error: { message: "stub" } }), {
        status: 500,
        headers: { "Content-Type": "application/json" }
      });
    };
    const recipeBody = { ingredients: [{ name: "Eggs", quantity: "2", unit: "piece" }] };
    const scanBody = { imageBase64: "a".repeat(120), mode: "products" };
    const imageBody = { productName: "Tomato" };

    delete process.env.FRIDGEMIND_TESTER_TOKEN;
    await withServer(async (base) => {
      assert.equal((await postJson(base, "/api/recipes", { body: recipeBody })).status, 502);
      const stillLimited = await postJson(base, "/api/recipes", { body: recipeBody, testerToken: "anything" });
      assert.equal(stillLimited.status, 429);
    });

    process.env.FRIDGEMIND_TESTER_TOKEN = "tester-secret";
    resetRateLimitBuckets();
    await withServer(async (base) => {
      assert.equal((await postJson(base, "/api/recipes", { body: recipeBody })).status, 502);
      assert.equal((await postJson(base, "/api/recipes", { body: recipeBody, testerToken: "wrong" })).status, 429);
      assert.equal((await postJson(base, "/api/recipes", { body: recipeBody, testerToken: "tester-secret" })).status, 502);

      assert.equal((await postJson(base, "/api/scan", { body: scanBody })).status, 502);
      assert.equal((await postJson(base, "/api/scan", { body: scanBody, testerToken: "wrong" })).status, 429);
      assert.equal((await postJson(base, "/api/scan", { body: scanBody, testerToken: "tester-secret" })).status, 502);

      assert.equal((await postJson(base, "/api/product-image", { body: imageBody })).status, 502);
      assert.equal((await postJson(base, "/api/product-image", { body: imageBody, testerToken: "wrong" })).status, 429);
      assert.equal((await postJson(base, "/api/product-image", { body: imageBody, testerToken: "tester-secret" })).status, 502);
    });
  });

  test("a tester token does not skip the app token or the JSON size cap", async () => {
    process.env.FRIDGEMIND_APP_TOKEN = "launch-token";
    process.env.FRIDGEMIND_TESTER_TOKEN = "tester-secret";
    process.env.FRIDGEMIND_JSON_BODY_LIMIT = "1kb";
    process.env.OPENROUTER_API_KEY = "test-key";
    await withServer(async (base) => {
      const missingAppToken = await postJson(base, "/api/recipes", {
        testerToken: "tester-secret",
        body: { ingredients: [{ name: "Eggs" }] }
      });
      assert.equal(missingAppToken.status, 401);

      const oversized = await postJson(base, "/api/recipes", {
        token: "launch-token",
        testerToken: "tester-secret",
        body: { ingredients: [{ name: "x".repeat(2000) }] }
      });
      assert.equal(oversized.status, 413);
      assert.equal(oversized.body.code, "payload_too_large");
    });
  });

  test("protects product-image with the token when one is configured", async () => {
    process.env.FRIDGEMIND_APP_TOKEN = "launch-token";
    process.env.OPENROUTER_API_KEY = "test-key";
    delete process.env.OPENROUTER_IMAGE_MODEL;
    let calls = 0;
    globalThis.fetch = async (url, options) => {
      if (!String(url).includes("openrouter.ai")) return originalFetch(url, options);
      calls += 1;
      return new Response("{}", { status: 500 });
    };
    await withServer(async (base) => {
      const missingToken = await postJson(base, "/api/product-image", { body: { productName: "Tomato" } });
      assert.equal(missingToken.status, 401);
      const enabled = await postJson(base, "/api/product-image", {
        token: "launch-token",
        body: { productName: "Tomato" }
      });
      assert.equal(enabled.status, 503);
      assert.match(enabled.body.error, /OPENROUTER_IMAGE_MODEL|image-generation model|Food icon generation/);
      assert.equal(calls, 0);
    });
  });
});
