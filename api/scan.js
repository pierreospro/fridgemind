import { rejectIfOversized, rejectIfRateLimited, rejectIfUnauthenticated } from "./guard.js";

export function normalizeScanItems(items) {
  if (!Array.isArray(items)) return [];
  const cleaned = [];
  for (const item of items) {
    if (!item || typeof item !== "object") continue;
    const name = String(item.name ?? "").trim().replace(/\s+/g, " ").slice(0, 120);
    if (!name) continue;
    let quantity = item.quantity;
    if (quantity === null || quantity === undefined || String(quantity).trim() === "" || String(quantity).trim().toLowerCase() === "null") {
      quantity = "1";
    } else {
      quantity = String(quantity).trim().slice(0, 40);
    }
    const unit = String(item.unit ?? "piece").trim().slice(0, 20) || "piece";
    const category = String(item.category ?? "").trim().slice(0, 40);
    const location = String(item.location ?? "").trim().slice(0, 40);
    cleaned.push({ name, quantity, unit, category, location });
    if (cleaned.length >= 40) break;
  }
  return cleaned;
}

export default async function handler(req, res) {
  if (req.method !== "POST") { res.setHeader("Allow", "POST"); return res.status(405).json({ error: "Method not allowed" }); }
  if (rejectIfOversized(req, res)) return;
  if (rejectIfUnauthenticated(req, res)) return;
  let { imageBase64, mode = "receipt" } = req.body || {};
  if (typeof imageBase64 === "string" && imageBase64.startsWith("data:")) {
    const comma = imageBase64.indexOf(",");
    imageBase64 = comma >= 0 ? imageBase64.slice(comma + 1) : "";
  }
  if (typeof imageBase64 !== "string" || imageBase64.length < 100) return res.status(400).json({ error: "Provide a valid image." });
  if (imageBase64.length > 7000000) return res.status(413).json({ error: "Image is too large. Take a closer photo." });
  const apiKey = process.env.FREELLMAPI_API_KEY || process.env.OPENROUTER_API_KEY;
  const baseUrl = process.env.FREELLMAPI_BASE_URL || "https://openrouter.ai/api/v1";
  if (!apiKey) return res.status(503).json({ error: "AI service is not configured." });
  if (rejectIfRateLimited(req, res, "scans")) return;
  const scanMode = mode === "products" ? "products" : "receipt";
  const task = scanMode === "receipt"
    ? "Read this shopping receipt. Extract only food and drink products for a home kitchen inventory. Ignore totals, discounts, loyalty lines, bags and non-food items."
    : "Identify visible food products and infer package quantity or size only when readable. Use 1 piece when uncertain.";
  const system = `You are FridgeMind's inventory scanner. ${task} Return ONLY valid JSON: {"items":[{"name":"string","quantity":"string","unit":"piece|kg|g|litre|ml|pack|dozen","category":"Fruit|Vegetables|Dairy|Eggs|Meat|Fish|Bakery|Pantry|Spices|Frozen|Drinks|Other","location":"Fridge|Freezer|Pantry"}]}. Accept French, English and Spanish. Never invent products that are not visible. Quantity 0 only when a package is visibly empty. The user reviews every item before it is saved.`;
  try {
    const response = await fetch(`${baseUrl.replace(/\/$/, "")}/chat/completions`, {
      method: "POST",
      headers: { Authorization: `Bearer ${apiKey}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        model: process.env.FREELLMAPI_VISION_MODEL || "auto",
        messages: [
          { role: "system", content: system },
          { role: "user", content: [
            { type: "text", text: scanMode === "receipt" ? "Read this receipt." : "Identify these products." },
            { type: "image_url", image_url: { url: `data:image/jpeg;base64,${imageBase64}` } }
          ] }
        ],
        temperature: 0.1,
        max_tokens: 1800
      }),
      signal: AbortSignal.timeout(90000)
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      console.error("Scan provider failed", response.status, data?.error?.message || "unknown");
      return res.status(502).json({ error: "The image AI could not analyze this photo. Please try again." });
    }
    const raw = data?.choices?.[0]?.message?.content;
    const text = typeof raw === "string" ? raw : Array.isArray(raw) ? raw.map(x => x?.text || x || "").join("") : "";
    const clean = text.replace(/^\s*\`\`\`(?:json)?\s*/i, "").replace(/\s*\`\`\`\s*$/, "").trim();
    const first = clean.indexOf("{"), last = clean.lastIndexOf("}");
    const result = JSON.parse(first >= 0 && last > first ? clean.slice(first, last + 1) : clean);
    return res.status(200).json({ items: normalizeScanItems(result?.items) });
  } catch (error) {
    console.error("Scan endpoint error", error?.message || error);
    return res.status(500).json({ error: "Could not analyze the photo. Please try again." });
  }
}
