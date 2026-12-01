import assert from "node:assert/strict";
import test from "node:test";
import handler, { normalizeScanItems } from "./scan.js";

delete process.env.FRIDGEMIND_APP_TOKEN;

function mockRes() {
  return {
    statusCode: 200,
    headers: {},
    body: null,
    setHeader(name, value) { this.headers[name] = value; },
    status(code) { this.statusCode = code; return this; },
    json(payload) { this.body = payload; return this; },
  };
}

test("scan route rejects the wrong method and a missing image", async () => {
  const wrongMethod = mockRes();
  await handler({ method: "GET", body: {} }, wrongMethod);
  assert.equal(wrongMethod.statusCode, 405);

  const missing = mockRes();
  await handler({ method: "POST", body: {} }, missing);
  assert.equal(missing.statusCode, 400);
  assert.match(missing.body.error, /valid image/i);
});

test("scan route rejects an oversized image before any model call", async () => {
  const res = mockRes();
  await handler({ method: "POST", body: { imageBase64: "a".repeat(7_000_001), mode: "receipt" } }, res);
  assert.equal(res.statusCode, 413);
});

test("scan route reports a missing key without calling a model", async () => {
  const previous = process.env.OPENROUTER_API_KEY;
  const previousFree = process.env.FREELLMAPI_API_KEY;
  const previousGroq = process.env.GROQ_API_KEY;
  delete process.env.OPENROUTER_API_KEY;
  delete process.env.FREELLMAPI_API_KEY;
  delete process.env.GROQ_API_KEY;
  try {
    const res = mockRes();
    await handler({ method: "POST", body: { imageBase64: "a".repeat(120), mode: "products" } }, res);
    assert.equal(res.statusCode, 503);
  } finally {
    if (previous === undefined) delete process.env.OPENROUTER_API_KEY;
    else process.env.OPENROUTER_API_KEY = previous;
    if (previousFree === undefined) delete process.env.FREELLMAPI_API_KEY;
    else process.env.FREELLMAPI_API_KEY = previousFree;
    if (previousGroq === undefined) delete process.env.GROQ_API_KEY;
    else process.env.GROQ_API_KEY = previousGroq;
  }
});

test("scan route surfaces provider rate limits as 429, not 502", async () => {
  const previousGroq = process.env.GROQ_API_KEY;
  process.env.GROQ_API_KEY = "gsk_test_key";
  const previousFetch = globalThis.fetch;
  globalThis.fetch = async () => ({
    ok: false,
    status: 429,
    json: async () => ({ error: { message: "Rate limit reached" } }),
  });
  try {
    const res = mockRes();
    await handler({ method: "POST", body: { imageBase64: "a".repeat(120), mode: "receipt" }, headers: {} }, res);
    assert.equal(res.statusCode, 429);
    assert.equal(res.body.code, "rate_limited");
  } finally {
    globalThis.fetch = previousFetch;
    if (previousGroq === undefined) delete process.env.GROQ_API_KEY;
    else process.env.GROQ_API_KEY = previousGroq;
  }
});

test("model items are coerced before they reach the app", () => {
  const items = normalizeScanItems([
    { name: "  Lait  demi  ", quantity: 2, unit: null, category: "Fridge", location: "Fridge" },
    { name: " ", quantity: "1" },
    { name: "Beurre", quantity: null, unit: "g" },
    { name: "Sel", quantity: "null", unit: "g" },
  ]);
  assert.deepEqual(items.map((item) => item.name), ["Lait demi", "Beurre", "Sel"]);
  assert.equal(items[0].quantity, "2");
  assert.equal(items[1].quantity, "1");
  assert.equal(items[2].quantity, "1");
  assert.equal(items[0].unit, "piece");
});
