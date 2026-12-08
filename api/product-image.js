import { rejectIfOversized, rejectIfRateLimited, rejectIfUnauthenticated } from "./guard.js";

export default async function handler(req, res) {
  if (req.method !== "POST") {
    res.setHeader("Allow", "POST");
    return res.status(405).json({ error: "Method not allowed" });
  }
  if (rejectIfOversized(req, res)) return;
  if (rejectIfUnauthenticated(req, res)) return;
  if (!process.env.OPENROUTER_API_KEY) {
    return res.status(503).json({ error: "AI service is not configured yet. Add OPENROUTER_API_KEY in the backend environment." });
  }
  if (!process.env.OPENROUTER_IMAGE_MODEL) {
    return res.status(503).json({ error: "Food icon generation is not configured yet. Add an image-generation model to the backend environment after choosing a model and price." });
  }

  const { productName, category = "food" } = req.body || {};
  if (typeof productName !== "string" || !productName.trim()) {
    return res.status(400).json({ error: "Provide a product name." });
  }
  if (rejectIfRateLimited(req, res, "images")) return;

  const name = productName.trim().slice(0, 100);
  const safeCategory = String(category).slice(0, 50);
  try {
    const response = await fetch("https://openrouter.ai/api/v1/images", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${process.env.OPENROUTER_API_KEY}`,
        "Content-Type": "application/json",
        "X-OpenRouter-Title": "Garde-Manger"
      },
      body: JSON.stringify({
        model: process.env.OPENROUTER_IMAGE_MODEL,
        prompt: `Create one simple, polished food app ICON illustrating ${name} (category: ${safeCategory}). A single clearly recognizable item, centered, friendly modern editorial illustration, clean shapes, subtle natural texture, warm cream background matching a premium pantry app, no text, no labels, no logos, no extra objects, square icon composition.`,
        resolution: "1K",
        aspect_ratio: "1:1"
      })
    });

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      console.error("OpenRouter image request failed", response.status, data.error?.code || data.error?.message || "unknown");
      return res.status(502).json({ error: "Food icon generation failed. Check that the selected image model supports OpenRouter's image API and is available to your account." });
    }

    const image = data.data?.[0];
    if (!image?.b64_json && !image?.url) {
      console.error("OpenRouter image response contained no usable image data");
      return res.status(502).json({ error: "The image model did not return an image. Please check the selected model." });
    }
    return res.status(200).json({
      productName: name,
      imageUrl: image.url || null,
      imageBase64: image.b64_json || null
    });
  } catch (error) {
    console.error("Image endpoint error", error?.message || "unknown");
    return res.status(500).json({ error: "Unable to generate a food icon right now." });
  }
}
