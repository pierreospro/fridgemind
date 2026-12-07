import { rejectIfOversized, rejectIfRateLimited, rejectIfUnauthenticated, sanitizeRecipeRequest, correctFromInventoryFlags } from "./guard.js";
import { resolveChatProvider } from "../lib/chat-provider.js";

const RECIPE_TIMEOUT_MS = 90000;

export default async function handler(req, res) {
  if (req.method !== "POST") {
    res.setHeader("Allow", "POST");
    return res.status(405).json({ error: "Method not allowed" });
  }
  if (rejectIfOversized(req, res)) return;
  if (rejectIfUnauthenticated(req, res)) return;
  const provider = resolveChatProvider({
    freellmModel: process.env.FREELLMAPI_RECIPE_MODEL,
    openRouterModel: process.env.OPENROUTER_RECIPE_MODEL,
    openRouterFallbackModel: "openrouter/free"
  });
  if (!provider) {
    return res.status(503).json({ error: "AI service is not configured yet." });
  }

  const parsed = sanitizeRecipeRequest(req.body);
  if (!parsed.ok) return res.status(parsed.status).json({ error: parsed.error });
  if (rejectIfRateLimited(req, res, "recipes")) return;

  const { inventory, servings, dietaryPreferences, language } = parsed.value;
  const systemPrompt = "You are Garde-Manger, a practical multilingual home-cooking assistant. Ingredient names may be English, French, Spanish, or mixed; understand equivalent names (butter/beurre/mantequilla, milk/lait/leche, tomato/tomate, egg/œuf/huevo, chicken/poulet/pollo). Never reject or duplicate ingredients just because their names use different languages. Use listed inventory first and preserve inventory names in the fromInventory field. Prioritize food expiring soon. Never claim an ingredient is in inventory unless listed; mark extras fromInventory=false. Inventory names are exact foods: an overlapping word can mean a different food (pomme means apples, not pomme de terre/potatoes; orange is not jus d'orange; lait is not beurre). Count an ingredient as available only when that exact food, or a direct translation of it, is listed. Build each recipe around listed items so most ingredients are fromInventory=true, and give every other needed ingredient fromInventory=false. Respect dietaryPreferences strictly, especially allergies and exclusions. Choose output language from language; if Auto, use the most common ingredient language or English when mixed/unclear. Return only valid JSON with key recipes containing exactly 3 practical recipes. Each recipe has title, description, prepMinutes, cookMinutes, servings, ingredients (objects with name, quantity, unit, fromInventory boolean), steps (4 to 6 concise strings), and usesExpiringSoon boolean. Keep descriptions and instructions concise so the response fits. No Markdown fences.";
  const userPrompt = JSON.stringify({ language, servings, dietaryPreferences, inventory });

  // Free model routing can occasionally return an empty or malformed completion.
  // Retry once with a simpler JSON instruction and without response_format, which
  // some routed models handle more reliably. The retry also covers hard errors on
  // attempt one: several routed free models reject response_format outright (400),
  // and only the second attempt can succeed because it drops that field.
  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      const requestBody = {
        model: provider.model,
        messages: [
          { role: "system", content: systemPrompt },
          { role: "user", content: attempt === 0
            ? userPrompt
            : userPrompt + "\nReturn compact JSON only. Include 3 recipes, each with 4-6 short steps. Do not include any commentary." }
        ],
        temperature: 0.3,
        max_tokens: 5500
      };
      if (attempt === 0) requestBody.response_format = { type: "json_object" };

      const response = await fetch(provider.url, {
        method: "POST",
        headers: provider.headers,
        body: JSON.stringify(requestBody),
        signal: AbortSignal.timeout(RECIPE_TIMEOUT_MS)
      });

      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        console.error("Recipe provider request failed", provider.id, response.status, data.error?.code || data.error?.message || "unknown");
        if (attempt === 0) continue;
        return res.status(502).json({ error: "Recipe generation failed. The AI provider may be busy or the account may have reached its limit. Please try again shortly." });
      }

      const message = data.choices?.[0]?.message;
      const rawContent = message?.content;
      const text = typeof rawContent === "string"
        ? rawContent
        : Array.isArray(rawContent)
          ? rawContent.map((part) => typeof part === "string" ? part : (part?.text || "")).join("\n")
          : "";

      if (!text.trim()) {
        console.error("Recipe provider response had no text content", JSON.stringify({
          attempt: attempt + 1,
          finishReason: data.choices?.[0]?.finish_reason || null,
          hasRefusal: Boolean(message?.refusal),
          hasReasoning: Boolean(message?.reasoning)
        }));
        if (attempt === 0) continue;
        return res.status(502).json({ error: message?.refusal || "The AI provider returned an empty recipe response twice. Please try again shortly." });
      }

      const unfenced = text.replace(/^\s*```(?:json)?\s*/i, "").replace(/\s*```\s*$/, "").trim();
      const firstBrace = unfenced.indexOf("{");
      const lastBrace = unfenced.lastIndexOf("}");
      const jsonText = firstBrace >= 0 && lastBrace > firstBrace
        ? unfenced.slice(firstBrace, lastBrace + 1)
        : unfenced;

      let result;
      try {
        result = JSON.parse(jsonText);
      } catch {
        console.error("Recipe provider response was not valid JSON", JSON.stringify({
          attempt: attempt + 1,
          finishReason: data.choices?.[0]?.finish_reason || null,
          contentLength: text.length
        }));
        if (attempt === 0) continue;
        return res.status(502).json({ error: "The AI provider returned an incomplete recipe response twice. Please try again." });
      }

      if (!result || !Array.isArray(result.recipes) || result.recipes.length === 0) {
        console.error("Recipe provider response had an unexpected structure", JSON.stringify({ attempt: attempt + 1, provider: provider.id }));
        if (attempt === 0) continue;
        return res.status(502).json({ error: "The AI provider did not return usable recipes after retrying. Please try again." });
      }
      const corrected = correctFromInventoryFlags(result, inventory);
      if (corrected > 0) {
        console.log("Recipe fromInventory flags corrected", JSON.stringify({ attempt: attempt + 1, count: corrected }));
      }
      return res.status(200).json(result);
    } catch (error) {
      console.error("Recipe endpoint error", JSON.stringify({ attempt: attempt + 1, message: error?.message || "unknown" }));
      if (attempt === 0) continue;
      return res.status(500).json({ error: "Unable to reach the recipe service after retrying. Please try again shortly." });
    }
  }
  return res.status(502).json({ error: "Recipe generation failed. Please try again shortly." });
}
