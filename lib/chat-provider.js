const OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1";
const GROQ_BASE_URL = "https://api.groq.com/openai/v1";
// Verified against https://console.groq.com/docs/models and /docs/vision (2026-12-02):
// qwen/qwen3.8-27b does chat with JSON mode AND vision via image_url data URLs.
// llama-3.3-70b-versatile is 404 on this account's key despite the docs, so the
// default is the one model confirmed present on the live key for both paths.
const GROQ_RECIPE_MODEL_DEFAULT = "qwen/qwen3.8-27b";
const GROQ_VISION_MODEL_DEFAULT = "qwen/qwen3.8-27b";

function clean(value) {
  return typeof value === "string" ? value.trim() : "";
}

function chatProvider(id, baseUrl, apiKey, model) {
  return {
    id,
    model,
    url: `${baseUrl.replace(/\/$/, "")}/chat/completions`,
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json"
    }
  };
}

function resolveGroq(modelEnv, fallbackModel) {
  const apiKey = clean(process.env.GROQ_API_KEY);
  if (!apiKey) return null;
  const baseUrl = clean(process.env.GROQ_BASE_URL) || GROQ_BASE_URL;
  const model = clean(process.env[modelEnv]) || fallbackModel;
  return chatProvider("groq", baseUrl, apiKey, model);
}

// Provider priority for every endpoint: Groq, then FreeLLMAPI, then OpenRouter.
// Groq wins when GROQ_API_KEY is set so a Groq key alone is enough to run the app.

export function resolveChatProvider({
  freellmModel,
  openRouterModel,
  openRouterFallbackModel = ""
} = {}) {
  const groq = resolveGroq("GROQ_RECIPE_MODEL", GROQ_RECIPE_MODEL_DEFAULT);
  if (groq) return groq;

  const freellmBaseUrl = clean(process.env.FREELLMAPI_BASE_URL);
  const freellmApiKey = clean(process.env.FREELLMAPI_API_KEY);
  const preferredModel = clean(freellmModel);
  if (freellmBaseUrl && freellmApiKey && preferredModel) {
    return chatProvider("freellmapi", freellmBaseUrl, freellmApiKey, preferredModel);
  }

  const openRouterApiKey = clean(process.env.OPENROUTER_API_KEY);
  if (!openRouterApiKey) return null;
  const model = clean(openRouterModel) || clean(openRouterFallbackModel);
  if (!model) return null;
  return chatProvider("openrouter", OPENROUTER_BASE_URL, openRouterApiKey, model);
}

// Vision path (/api/scan). FreeLLMAPI and OpenRouter keep their previous
// behaviour: base URL from env, "auto" model for the router to pick.
export function resolveVisionProvider() {
  const groq = resolveGroq("GROQ_VISION_MODEL", GROQ_VISION_MODEL_DEFAULT);
  if (groq) return groq;

  const freellmBaseUrl = clean(process.env.FREELLMAPI_BASE_URL);
  const freellmApiKey = clean(process.env.FREELLMAPI_API_KEY);
  if (freellmBaseUrl && freellmApiKey) {
    return chatProvider("freellmapi", freellmBaseUrl, freellmApiKey, clean(process.env.FREELLMAPI_VISION_MODEL) || "auto");
  }

  const openRouterApiKey = clean(process.env.OPENROUTER_API_KEY);
  if (!openRouterApiKey) return null;
  return chatProvider("openrouter", OPENROUTER_BASE_URL, openRouterApiKey, "auto");
}
