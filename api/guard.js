import { timingSafeEqual } from "node:crypto";

const buckets = {
  recipes: new Map(),
  scans: new Map(),
  images: new Map()
};

const MIN_BODY_BYTES = 1024;
const MAX_BODY_BYTES = 8 * 1024 * 1024;
const DEFAULT_BODY_BYTES = 8 * 1024 * 1024;
let missingTokenWarningLogged = false;

export function resetRateLimitBuckets() {
  buckets.recipes.clear();
  buckets.scans.clear();
  buckets.images.clear();
  missingTokenWarningLogged = false;
}

export function readBoundedInt(raw, fallback, min, max) {
  if (raw == null || String(raw).trim() === "") return fallback;
  const value = Number(raw);
  if (!Number.isInteger(value) || value < min || value > max) return fallback;
  return value;
}

export function jsonBodyLimitBytes() {
  const raw = String(process.env.FRIDGEMIND_JSON_BODY_LIMIT || "8mb").trim().toLowerCase();
  const match = raw.match(/^(\d+)(b|kb|mb)?$/);
  if (!match) return DEFAULT_BODY_BYTES;
  const amount = Number(match[1]);
  const unit = match[2] || "b";
  const multiplier = unit === "mb" ? 1024 * 1024 : unit === "kb" ? 1024 : 1;
  const bytes = amount * multiplier;
  if (!Number.isSafeInteger(bytes) || bytes < MIN_BODY_BYTES || bytes > MAX_BODY_BYTES) return DEFAULT_BODY_BYTES;
  return bytes;
}

export function imageGenerationEnabled() {
  const raw = String(process.env.FRIDGEMIND_IMAGE_GENERATION_ENABLED || "").trim().toLowerCase();
  return raw === "1" || raw === "true" || raw === "yes" || raw === "on";
}

export function trustProxyHops() {
  return readBoundedInt(process.env.TRUST_PROXY_HOPS, 1, 0, 5);
}

export function safeEqual(leftValue, rightValue) {
  const left = Buffer.from(String(leftValue));
  const right = Buffer.from(String(rightValue));
  if (left.length !== right.length) {
    const filler = Buffer.alloc(right.length);
    timingSafeEqual(right, filler);
    return false;
  }
  return timingSafeEqual(left, right);
}

export function clientAddress(req) {
  const ip = String(req.ip || req.socket?.remoteAddress || "").trim();
  return ip || "unknown";
}

function rateLimitSettings(route) {
  const windowMs = readBoundedInt(
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS,
    60 * 60 * 1000,
    1000,
    7 * 24 * 60 * 60 * 1000
  );
  const fallbackMax = route === "images" ? 8 : route === "scans" ? 10 : 15;
  const maxEnv = route === "images"
    ? process.env.FRIDGEMIND_IMAGES_PER_WINDOW
    : route === "scans"
      ? process.env.FRIDGEMIND_SCANS_PER_WINDOW
      : process.env.FRIDGEMIND_RECIPES_PER_WINDOW;
  const max = readBoundedInt(maxEnv, fallbackMax, 1, 1000);
  return { windowMs, max };
}

export function consumeQuota(route, ip, now = Date.now()) {
  const { windowMs, max } = rateLimitSettings(route);
  const map = buckets[route];
  if (!map) throw new Error(`Unknown rate limit route: ${route}`);
  const key = ip || "unknown";
  let bucket = map.get(key);
  if (!bucket || now - bucket.start >= windowMs) {
    bucket = { start: now, count: 0 };
    map.set(key, bucket);
  }
  bucket.count += 1;
  if (map.size > 5000) {
    for (const [storedKey, value] of map) {
      if (now - value.start >= windowMs) map.delete(storedKey);
    }
  }
  if (map.size > 5000) {
    const overflow = map.size - 4000;
    let removed = 0;
    for (const storedKey of map.keys()) {
      if (storedKey === key) continue;
      map.delete(storedKey);
      removed += 1;
      if (removed >= overflow) break;
    }
  }
  if (bucket.count > max) {
    return {
      allowed: false,
      retryAfterSeconds: Math.max(1, Math.ceil((bucket.start + windowMs - now) / 1000)),
      limit: max
    };
  }
  return { allowed: true, retryAfterSeconds: 0, limit: max };
}

export function headerValue(req, name) {
  const raw = req.headers?.[name.toLowerCase()];
  const value = Array.isArray(raw) ? raw[0] : raw;
  if (value != null && String(value).trim() !== "") return String(value);
  return String(req.get?.(name) || "");
}

export function rejectIfUnauthenticated(req, res) {
  const expected = String(process.env.FRIDGEMIND_APP_TOKEN || "").trim();
  if (!expected) {
    if (!missingTokenWarningLogged) {
      missingTokenWarningLogged = true;
      console.warn("FRIDGEMIND_APP_TOKEN is not set. AI routes are accepting requests without an app token. Rate limits still apply.");
    }
    return false;
  }
  const provided = headerValue(req, "X-FridgeMind-Token").trim();
  if (!safeEqual(provided, expected)) {
    res.status(401).json({
      error: "Garde-Manger couldn't verify this request. Please update the app and try again.",
      code: "unauthorized"
    });
    return true;
  }
  return false;
}

export function rejectIfOversized(req, res) {
  const header = req.headers?.["content-length"];
  const raw = Array.isArray(header) ? header[0] : header;
  if (raw == null || raw === "") return false;
  const bytes = Number(raw);
  if (!Number.isFinite(bytes) || bytes < 0) return false;
  if (bytes <= jsonBodyLimitBytes()) return false;
  res.status(413).json({
    error: "That request is too large. Try fewer ingredients.",
    code: "payload_too_large"
  });
  return true;
}

export function hasValidTesterToken(req) {
  const expected = String(process.env.FRIDGEMIND_TESTER_TOKEN || "").trim();
  if (!expected) return false;
  const provided = headerValue(req, "X-FridgeMind-Tester-Token").trim();
  return safeEqual(provided, expected);
}

export function rejectIfRateLimited(req, res, route) {
  if (hasValidTesterToken(req)) return false;
  const result = consumeQuota(route, clientAddress(req));
  if (result.allowed) return false;
  res.setHeader("Retry-After", String(result.retryAfterSeconds));
  res.status(429).json({
    error: "You've made several requests recently. Please wait a little while and try again.",
    code: "rate_limited",
    retryAfterSeconds: result.retryAfterSeconds
  });
  return true;
}

function requestObject(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) return {};
  return body;
}

export function normalizeFoodName(raw) {
  const replaced = String(raw || "")
    .toLowerCase()
    .replace(/œ/g, "oe")
    .replace(/æ/g, "ae")
    .replace(/['’‘]/g, " ");
  return replaced
    .normalize("NFD")
    .replace(/\p{M}/gu, "")
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

function depluralWord(word) {
  if (word.length > 4 && /(oes|ches|shes|ses|xes|zes)$/.test(word)) return word.slice(0, -2);
  if (word.length > 3 && word.endsWith("s") && !word.endsWith("ss")) return word.slice(0, -1);
  return word;
}

function deplural(name) {
  return name.split(" ").map(depluralWord).join(" ");
}

/**
 * True when two strings name the same food, ignoring case, accents and
 * regular plurals. Word overlap is NOT a match: "pomme" is apples, while
 * "pomme de terre" is potatoes, and claiming otherwise invents food.
 */
export function sameFoodName(left, right) {
  const a = normalizeFoodName(left);
  const b = normalizeFoodName(right);
  if (!a || !b) return false;
  return a === b || deplural(a) === deplural(b);
}

/**
 * Models claim fromInventory=true for foods that merely share a word with an
 * inventory item ("pomme de terre" for an inventory of "pomme"). Clear those
 * claims against the real inventory; the recipe stays, the badge stops lying.
 */
export function correctFromInventoryFlags(result, inventory) {
  const names = (inventory || []).map((item) => item?.name).filter(Boolean);
  let corrected = 0;
  for (const recipe of Array.isArray(result?.recipes) ? result.recipes : []) {
    for (const ingredient of Array.isArray(recipe?.ingredients) ? recipe.ingredients : []) {
      if (!ingredient || ingredient.fromInventory !== true) continue;
      if (!names.some((name) => sameFoodName(ingredient.name, name))) {
        ingredient.fromInventory = false;
        corrected += 1;
      }
    }
  }
  return corrected;
}

function clampServings(value) {
  const parsed = Number(value);
  if (!Number.isFinite(parsed)) return 2;
  return Math.min(12, Math.max(1, Math.round(parsed)));
}

export function sanitizeRecipeRequest(body) {
  const source = requestObject(body);
  const ingredients = source.ingredients;
  if (!Array.isArray(ingredients) || ingredients.length === 0) {
    return { ok: false, status: 400, error: "Provide at least one inventory ingredient." };
  }
  const maxIngredients = readBoundedInt(process.env.FRIDGEMIND_MAX_INGREDIENTS, 100, 1, 500);
  if (ingredients.length > maxIngredients) {
    return { ok: false, status: 400, error: `Provide at most ${maxIngredients} ingredients.` };
  }
  const maxDietary = readBoundedInt(process.env.FRIDGEMIND_MAX_DIETARY_CHARS, 500, 1, 5000);
  const dietaryPreferences = source.dietaryPreferences == null ? "" : String(source.dietaryPreferences);
  if (dietaryPreferences.length > maxDietary) {
    return { ok: false, status: 400, error: "Preferences are too long." };
  }
  const language = source.language == null || source.language === "" ? "English" : String(source.language);
  if (language.length > 40) {
    return { ok: false, status: 400, error: "Language is too long." };
  }

  const inventory = [];
  for (const item of ingredients) {
    if (!item || typeof item !== "object" || Array.isArray(item)) continue;
    const name = String(item.name || "").slice(0, 100);
    if (!name.trim()) continue;
    inventory.push({
      name,
      quantity: String(item.quantity || "unknown").slice(0, 40),
      unit: String(item.unit || "piece").slice(0, 20),
      expiryDate: item.expiryDate ? String(item.expiryDate).slice(0, 20) : null
    });
  }
  if (inventory.length === 0) {
    return { ok: false, status: 400, error: "Provide at least one inventory ingredient." };
  }

  return {
    ok: true,
    value: {
      inventory,
      servings: clampServings(source.servings),
      dietaryPreferences,
      language
    }
  };
}

export function sanitizeImageRequest(body) {
  const source = requestObject(body);
  const productName = source.productName;
  const category = source.category === undefined ? "food" : source.category;
  if (typeof productName !== "string" || !productName.trim()) {
    return { ok: false, status: 400, error: "Provide a product name." };
  }
  const name = productName.trim();
  if (name.length > 100) {
    return { ok: false, status: 400, error: "Product name is too long." };
  }
  return { ok: true, value: { productName: name, category: String(category).slice(0, 50) } };
}

export function apiErrorHandler(err, req, res, next) {
  if (res.headersSent) {
    next(err);
    return;
  }
  const status = Number(err?.status || err?.statusCode || 500);
  if (status === 413 || err?.type === "entity.too.large" || err?.type === "payload.too.large") {
    res.status(413).json({
      error: "That request is too large. Try fewer ingredients.",
      code: "payload_too_large"
    });
    return;
  }
  if (status === 400 && (err instanceof SyntaxError || err?.type === "entity.parse.failed")) {
    res.status(400).json({ error: "Request body must be valid JSON." });
    return;
  }
  console.error("Unhandled API error", err?.message || "unknown");
  res.status(500).json({ error: "Unexpected server error." });
}

export function logGuardConfig() {
  const recipes = rateLimitSettings("recipes");
  const scans = rateLimitSettings("scans");
  const images = rateLimitSettings("images");
  if (!String(process.env.FRIDGEMIND_APP_TOKEN || "").trim()) {
    console.warn("FRIDGEMIND_APP_TOKEN is not set. AI routes are accepting requests without an app token. Rate limits still apply.");
  }
  console.log(
    `Garde-Manger AI guards: recipes ${recipes.max}/${recipes.windowMs}ms, scans ${scans.max}/${scans.windowMs}ms, images ${images.max}/${images.windowMs}ms, json limit ${jsonBodyLimitBytes()} bytes`
  );
}
