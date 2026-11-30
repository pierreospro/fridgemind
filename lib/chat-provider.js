const OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1";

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

// Prefer FreeLLMAPI when its base URL, API key, and model are all set.
// Otherwise use OpenRouter. The chat URL and headers match api/scan.js.
export function resolveChatProvider({
  freellmModel,
  openRouterModel,
  openRouterFallbackModel = ""
} = {}) {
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
