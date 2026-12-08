import assert from "node:assert/strict";
import { afterEach, beforeEach, describe, it } from "node:test";
import recipesHandler from "../api/recipes.js";
import scanHandler from "../api/scan.js";
import healthHandler from "../api/health.js";

const ENV_KEYS = [
  "GROQ_API_KEY",
  "GROQ_BASE_URL",
  "GROQ_RECIPE_MODEL",
  "GROQ_VISION_MODEL",
  "FREELLMAPI_BASE_URL",
  "FREELLMAPI_API_KEY",
  "FREELLMAPI_RECIPE_MODEL",
  "FREELLMAPI_VISION_MODEL",
  "OPENROUTER_API_KEY",
  "OPENROUTER_RECIPE_MODEL",
  "FRIDGEMIND_APP_TOKEN"
];

const savedEnv = new Map();

beforeEach(() => {
  for (const key of ENV_KEYS) {
    savedEnv.set(key, process.env[key]);
    delete process.env[key];
  }
});

afterEach(() => {
  for (const key of ENV_KEYS) {
    const value = savedEnv.get(key);
    if (value === undefined) delete process.env[key];
    else process.env[key] = value;
  }
});

function createRes() {
  return {
    statusCode: 200,
    headers: {},
    payload: undefined,
    setHeader(name, value) {
      this.headers[name] = value;
    },
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(body) {
      this.payload = body;
      return this;
    }
  };
}

async function call(handler, req) {
  const res = createRes();
  await handler(req, res);
  return res;
}

function completion(content, status = 200) {
  return new Response(JSON.stringify({
    choices: [{ finish_reason: "stop", message: { content } }]
  }), {
    status,
    headers: { "Content-Type": "application/json" }
  });
}

const recipeBody = {
  recipes: [{
    title: "Eggs on toast",
    description: "Fast",
    prepMinutes: 5,
    cookMinutes: 5,
    servings: 2,
    ingredients: [{ name: "eggs", quantity: "2", unit: "piece", fromInventory: true }],
    steps: ["Crack", "Cook", "Toast", "Serve"],
    usesExpiringSoon: false
  }]
};

const recipeJson = JSON.stringify(recipeBody);

function recipeRequest() {
  return {
    method: "POST",
    body: {
      ingredients: [{ name: "eggs", quantity: "2", unit: "piece", expiryDate: "2026-11-20" }],
      servings: 2,
      dietaryPreferences: "none",
      language: "English"
    }
  };
}

function installFetch(t, responder) {
  const calls = [];
  const timeouts = [];
  t.mock.method(console, "error", () => {});
  t.mock.method(AbortSignal, "timeout", (ms) => {
    timeouts.push(ms);
    return new AbortController().signal;
  });
  const fetchMock = t.mock.method(globalThis, "fetch", async (url, init) => {
    calls.push({ url, init });
    return responder(calls.length);
  });
  return { calls, timeouts, fetchMock };
}

function forbidFetch(t) {
  return t.mock.method(globalThis, "fetch", async () => {
    throw new Error("unexpected network call");
  });
}

function assertChatCall(callInfo, { url, apiKey, model }) {
  assert.equal(callInfo.url, url);
  assert.equal(callInfo.init.method, "POST");
  assert.deepEqual(callInfo.init.headers, {
    Authorization: `Bearer ${apiKey}`,
    "Content-Type": "application/json"
  });
  const body = JSON.parse(callInfo.init.body);
  assert.equal(body.model, model);
  return body;
}

describe("GET /health (Vercel serverless entry)", () => {
  it("answers ok without auth or provider configuration", async (t) => {
    forbidFetch(t);
    const res = await call(healthHandler, { method: "GET" });
    assert.equal(res.statusCode, 200);
    assert.deepEqual(res.payload, { status: "ok", service: "gardemanger-ai-api" });
  });
});

describe("POST /api/recipes provider selection", () => {
  it("returns 503 and does not call the network when neither provider is configured", async (t) => {
    const fetchMock = forbidFetch(t);
    const res = await call(recipesHandler, recipeRequest());
    assert.equal(res.statusCode, 503);
    assert.equal(res.payload.error, "AI service is not configured yet.");
    assert.equal(fetchMock.mock.calls.length, 0);
  });

  it("returns 503 when FreeLLMAPI is only partly configured and OpenRouter is absent", async (t) => {
    const fetchMock = forbidFetch(t);
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    const res = await call(recipesHandler, recipeRequest());
    assert.equal(res.statusCode, 503);
    assert.equal(res.payload.error, "AI service is not configured yet.");
    assert.equal(fetchMock.mock.calls.length, 0);
  });

  it("returns 503 before ingredient validation when nothing is configured", async (t) => {
    const fetchMock = forbidFetch(t);
    const res = await call(recipesHandler, { method: "POST", body: {} });
    assert.equal(res.statusCode, 503);
    assert.equal(fetchMock.mock.calls.length, 0);
  });

  it("returns 400 for an empty inventory once a provider is configured", async (t) => {
    const fetchMock = forbidFetch(t);
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    const res = await call(recipesHandler, { method: "POST", body: {} });
    assert.equal(res.statusCode, 400);
    assert.equal(res.payload.error, "Provide at least one inventory ingredient.");
    assert.equal(fetchMock.mock.calls.length, 0);
  });

  it("rejects non-POST methods", async (t) => {
    const fetchMock = forbidFetch(t);
    const res = await call(recipesHandler, { method: "GET", body: {} });
    assert.equal(res.statusCode, 405);
    assert.equal(res.headers.Allow, "POST");
    assert.equal(res.payload.error, "Method not allowed");
    assert.equal(fetchMock.mock.calls.length, 0);
  });

  it("prefers FreeLLMAPI chat completions and allows 90s", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1/";
    process.env.FREELLMAPI_API_KEY = "  freellm-key  ";
    process.env.FREELLMAPI_RECIPE_MODEL = " local-chef ";
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    process.env.OPENROUTER_RECIPE_MODEL = "openrouter/free";
    const { calls, timeouts } = installFetch(t, () => completion(recipeJson));

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assert.equal(res.payload.recipes[0].title, "Eggs on toast");
    assert.equal(calls.length, 1);
    const body = assertChatCall(calls[0], {
      url: "https://llm.example/v1/chat/completions",
      apiKey: "freellm-key",
      model: "local-chef"
    });
    assert.deepEqual(body.response_format, { type: "json_object" });
    assert.equal(body.temperature, 0.3);
    assert.equal(body.messages[0].role, "system");
    assert.match(body.messages[1].content, /eggs/);
    assert.deepEqual(timeouts, [90000]);
  });

  it("prefers Groq with its default model when GROQ_API_KEY is set", async (t) => {
    process.env.GROQ_API_KEY = "groq-key";
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_RECIPE_MODEL = "local-chef";
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    const { calls } = installFetch(t, () => completion(recipeJson));

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assertChatCall(calls[0], {
      url: "https://api.groq.com/openai/v1/chat/completions",
      apiKey: "groq-key",
      model: "qwen/qwen3.8-27b"
    });
  });

  it("honours GROQ_RECIPE_MODEL and GROQ_BASE_URL overrides", async (t) => {
    process.env.GROQ_API_KEY = "groq-key";
    process.env.GROQ_BASE_URL = "https://groq.example/v1/";
    process.env.GROQ_RECIPE_MODEL = " custom-model ";
    const { calls } = installFetch(t, () => completion(recipeJson));

    await call(recipesHandler, recipeRequest());

    assertChatCall(calls[0], {
      url: "https://groq.example/v1/chat/completions",
      apiKey: "groq-key",
      model: "custom-model"
    });
  });

  it("falls back to OpenRouter when FreeLLMAPI is not set", async (t) => {
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    const { calls, timeouts } = installFetch(t, () => completion(recipeJson));

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assertChatCall(calls[0], {
      url: "https://openrouter.ai/api/v1/chat/completions",
      apiKey: "openrouter-key",
      model: "openrouter/free"
    });
    assert.deepEqual(timeouts, [90000]);
  });

  it("uses OPENROUTER_RECIPE_MODEL for the OpenRouter fallback", async (t) => {
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    process.env.OPENROUTER_RECIPE_MODEL = "meta-llama/llama-3.1-8b-instruct:free";
    const { calls } = installFetch(t, () => completion(recipeJson));

    await call(recipesHandler, recipeRequest());

    assert.equal(JSON.parse(calls[0].init.body).model, "meta-llama/llama-3.1-8b-instruct:free");
  });

  it("does not send a FreeLLMAPI request when the recipe model is missing", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    process.env.OPENROUTER_RECIPE_MODEL = "openrouter/free";
    const { calls } = installFetch(t, () => completion(recipeJson));

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assertChatCall(calls[0], {
      url: "https://openrouter.ai/api/v1/chat/completions",
      apiKey: "openrouter-key",
      model: "openrouter/free"
    });
  });

  it("repairs fenced and multipart JSON before returning recipes", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_RECIPE_MODEL = "local-chef";
    const fenced = [{ type: "text", text: `Note:\n\`\`\`json\n${recipeJson}\n\`\`\`` }];
    const { calls } = installFetch(t, () => completion(fenced));

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assert.equal(res.payload.recipes.length, 1);
    assert.equal(calls.length, 1);
  });

  it("retries a malformed completion against the same provider", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_RECIPE_MODEL = "local-chef";
    const { calls, timeouts } = installFetch(t, (attempt) => {
      if (attempt === 1) return completion("not json");
      return completion(recipeJson);
    });

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assert.equal(res.payload.recipes[0].title, "Eggs on toast");
    assert.equal(calls.length, 2);
    assert.equal(calls[0].url, "https://llm.example/v1/chat/completions");
    assert.equal(calls[1].url, calls[0].url);
    assert.deepEqual(calls[0].init.headers, calls[1].init.headers);
    const first = JSON.parse(calls[0].init.body);
    const second = JSON.parse(calls[1].init.body);
    assert.equal(first.model, "local-chef");
    assert.equal(second.model, "local-chef");
    assert.deepEqual(first.response_format, { type: "json_object" });
    assert.equal(second.response_format, undefined);
    assert.match(second.messages[1].content, /compact JSON only/);
    assert.deepEqual(timeouts, [90000, 90000]);
  });

  it("retries when the routed model rejects response_format with a 400", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_RECIPE_MODEL = "strict-model";
    const { calls } = installFetch(t, (attempt) => {
      if (attempt === 1) {
        return new Response(JSON.stringify({ error: { code: "unsupported_parameter", message: "response_format not supported" } }), {
          status: 400,
          headers: { "Content-Type": "application/json" }
        });
      }
      return completion(recipeJson);
    });

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 200);
    assert.equal(calls.length, 2);
    const first = JSON.parse(calls[0].init.body);
    const second = JSON.parse(calls[1].init.body);
    assert.deepEqual(first.response_format, { type: "json_object" });
    assert.equal(second.response_format, undefined);
  });

  it("clears fromInventory claims the inventory cannot support before answering", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_RECIPE_MODEL = "local-chef";
    t.mock.method(console, "log", () => {});
    const completionBody = JSON.stringify({
      recipes: [{
        title: "Gratin",
        ingredients: [
          { name: "Pommes", quantity: "4", unit: "piece", fromInventory: true },
          { name: "Pommes de terre", quantity: "500", unit: "g", fromInventory: true }
        ],
        steps: ["Peel", "Cut", "Bake", "Serve"]
      }]
    });
    installFetch(t, () => completion(completionBody));

    const res = await call(recipesHandler, {
      method: "POST",
      body: { ingredients: [{ name: "Pomme", quantity: "4", unit: "piece" }], servings: 2 }
    });

    assert.equal(res.statusCode, 200);
    const flags = res.payload.recipes[0].ingredients.map((i) => i.fromInventory);
    assert.deepEqual(flags, [true, false]);
  });

  it("gives up with 502 after both attempts fail", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_RECIPE_MODEL = "broken-model";
    const { calls } = installFetch(t, () => new Response(JSON.stringify({ error: { message: "down" } }), {
      status: 400,
      headers: { "Content-Type": "application/json" }
    }));

    const res = await call(recipesHandler, recipeRequest());

    assert.equal(res.statusCode, 502);
    assert.equal(calls.length, 2);
    assert.equal(typeof res.payload.error, "string");
  });
});

describe("POST /api/scan provider selection", () => {
  const image = "a".repeat(120);

  it("returns 503 when neither provider is configured", async (t) => {
    const fetchMock = forbidFetch(t);
    const res = await call(scanHandler, { method: "POST", body: { imageBase64: image } });
    assert.equal(res.statusCode, 503);
    assert.equal(res.payload.error, "AI service is not configured.");
    assert.equal(fetchMock.mock.calls.length, 0);
  });

  it("uses FreeLLMAPI with the vision model and the same chat URL and headers", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1/";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    process.env.FREELLMAPI_VISION_MODEL = "vision-model";
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    const { calls, timeouts } = installFetch(t, () => completion(JSON.stringify({
      items: [{ name: "Milk", quantity: "1", unit: "L", category: "Fridge", location: "Fridge" }]
    })));

    const res = await call(scanHandler, { method: "POST", body: { imageBase64: image, mode: "receipt" } });

    assert.equal(res.statusCode, 200);
    assert.equal(res.payload.items[0].name, "Milk");
    assertChatCall(calls[0], {
      url: "https://llm.example/v1/chat/completions",
      apiKey: "freellm-key",
      model: "vision-model"
    });
    assert.deepEqual(timeouts, [90000]);
  });

  it("defaults the FreeLLMAPI vision model to auto", async (t) => {
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    const { calls } = installFetch(t, () => completion('{"items":[]}'));

    const res = await call(scanHandler, { method: "POST", body: { imageBase64: image } });

    assert.equal(res.statusCode, 200);
    assert.deepEqual(res.payload.items, []);
    assert.equal(JSON.parse(calls[0].init.body).model, "auto");
  });

  it("falls back to OpenRouter when FreeLLMAPI is not set", async (t) => {
    process.env.OPENROUTER_API_KEY = "openrouter-key";
    const { calls } = installFetch(t, () => completion('{"items":[]}'));

    await call(scanHandler, { method: "POST", body: { imageBase64: image } });

    assertChatCall(calls[0], {
      url: "https://openrouter.ai/api/v1/chat/completions",
      apiKey: "openrouter-key",
      model: "auto"
    });
  });

  it("prefers Groq vision when GROQ_API_KEY is set", async (t) => {
    process.env.GROQ_API_KEY = "groq-key";
    process.env.FREELLMAPI_BASE_URL = "https://llm.example/v1";
    process.env.FREELLMAPI_API_KEY = "freellm-key";
    const { calls } = installFetch(t, () => completion('{"items":[]}'));

    const res = await call(scanHandler, { method: "POST", body: { imageBase64: image } });

    assert.equal(res.statusCode, 200);
    assertChatCall(calls[0], {
      url: "https://api.groq.com/openai/v1/chat/completions",
      apiKey: "groq-key",
      model: "qwen/qwen3.8-27b"
    });
  });
});
