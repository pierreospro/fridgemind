import assert from "node:assert/strict";
import { afterEach, describe, test } from "node:test";
import {
  consumeQuota,
  correctFromInventoryFlags,
  imageGenerationEnabled,
  jsonBodyLimitBytes,
  readBoundedInt,
  resetRateLimitBuckets,
  safeEqual,
  sameFoodName,
  sanitizeImageRequest,
  sanitizeRecipeRequest
} from "../api/guard.js";

const ORIGINAL = {
  FRIDGEMIND_RATE_LIMIT_WINDOW_MS: process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS,
  FRIDGEMIND_RECIPES_PER_WINDOW: process.env.FRIDGEMIND_RECIPES_PER_WINDOW,
  FRIDGEMIND_IMAGES_PER_WINDOW: process.env.FRIDGEMIND_IMAGES_PER_WINDOW,
  FRIDGEMIND_JSON_BODY_LIMIT: process.env.FRIDGEMIND_JSON_BODY_LIMIT,
  FRIDGEMIND_MAX_INGREDIENTS: process.env.FRIDGEMIND_MAX_INGREDIENTS,
  FRIDGEMIND_MAX_DIETARY_CHARS: process.env.FRIDGEMIND_MAX_DIETARY_CHARS,
  FRIDGEMIND_IMAGE_GENERATION_ENABLED: process.env.FRIDGEMIND_IMAGE_GENERATION_ENABLED
};

function restoreEnv() {
  for (const [key, value] of Object.entries(ORIGINAL)) {
    if (value == null) delete process.env[key];
    else process.env[key] = value;
  }
  resetRateLimitBuckets();
}

afterEach(restoreEnv);

describe("rate limit", () => {
  test("blocks one IP after the configured recipe quota and resets the window", () => {
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "60000";
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "2";
    resetRateLimitBuckets();
    const start = 1_700_000_000_000;
    assert.equal(consumeQuota("recipes", "203.0.113.5", start).allowed, true);
    assert.equal(consumeQuota("recipes", "203.0.113.5", start + 10).allowed, true);
    const blocked = consumeQuota("recipes", "203.0.113.5", start + 20);
    assert.equal(blocked.allowed, false);
    assert.equal(blocked.retryAfterSeconds, 60);
    assert.equal(consumeQuota("recipes", "203.0.113.9", start).allowed, true);
    assert.equal(consumeQuota("recipes", "203.0.113.5", start + 60_000).allowed, true);
  });

  test("keeps image and recipe quotas separate", () => {
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "60000";
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "1";
    process.env.FRIDGEMIND_IMAGES_PER_WINDOW = "1";
    resetRateLimitBuckets();
    const start = 1_700_000_000_000;
    assert.equal(consumeQuota("recipes", "203.0.113.5", start).allowed, true);
    assert.equal(consumeQuota("recipes", "203.0.113.5", start).allowed, false);
    assert.equal(consumeQuota("images", "203.0.113.5", start).allowed, true);
  });

  test("ignores invalid limit values and uses the defaults", () => {
    process.env.FRIDGEMIND_RECIPES_PER_WINDOW = "0";
    process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS = "nope";
    assert.equal(readBoundedInt(process.env.FRIDGEMIND_RECIPES_PER_WINDOW, 15, 1, 1000), 15);
    assert.equal(readBoundedInt(process.env.FRIDGEMIND_RATE_LIMIT_WINDOW_MS, 3_600_000, 1000, 86_400_000), 3_600_000);
  });
});

describe("request validation", () => {
  test("accepts a normal recipe body and clamps servings", () => {
    const parsed = sanitizeRecipeRequest({
      ingredients: [{ name: " Milk ", quantity: "1", unit: "L", expiryDate: "2026-11-02" }],
      servings: 99,
      dietaryPreferences: "no nuts",
      language: "Auto"
    });
    assert.equal(parsed.ok, true);
    assert.equal(parsed.value.servings, 12);
    assert.equal(parsed.value.language, "Auto");
    assert.equal(parsed.value.inventory[0].name, " Milk ");
    assert.equal(parsed.value.inventory[0].expiryDate, "2026-11-02");
  });

  test("rejects an empty inventory, too many ingredients, and oversized preferences", () => {
    assert.equal(sanitizeRecipeRequest({}).ok, false);
    assert.equal(sanitizeRecipeRequest({ ingredients: [] }).error, "Provide at least one inventory ingredient.");
    process.env.FRIDGEMIND_MAX_INGREDIENTS = "1";
    const tooMany = sanitizeRecipeRequest({
      ingredients: [{ name: "Egg" }, { name: "Milk" }]
    });
    assert.equal(tooMany.ok, false);
    assert.match(tooMany.error, /at most 1/);
    process.env.FRIDGEMIND_MAX_DIETARY_CHARS = "4";
    const longPrefs = sanitizeRecipeRequest({
      ingredients: [{ name: "Egg" }],
      dietaryPreferences: "vegan"
    });
    assert.equal(longPrefs.error, "Preferences are too long.");
  });

  test("rejects a missing or oversized product name", () => {
    assert.equal(sanitizeImageRequest({}).error, "Provide a product name.");
    assert.equal(sanitizeImageRequest({ productName: "  " }).ok, false);
    assert.equal(sanitizeImageRequest({ productName: "x".repeat(101) }).error, "Product name is too long.");
    const parsed = sanitizeImageRequest({ productName: " Tomato ", category: "produce" });
    assert.equal(parsed.ok, true);
    assert.equal(parsed.value.productName, "Tomato");
    assert.equal(parsed.value.category, "produce");
  });

  test("parses the JSON body limit and falls back when it is unsafe", () => {
    delete process.env.FRIDGEMIND_JSON_BODY_LIMIT;
    assert.equal(jsonBodyLimitBytes(), 8 * 1024 * 1024);
    process.env.FRIDGEMIND_JSON_BODY_LIMIT = "2kb";
    assert.equal(jsonBodyLimitBytes(), 2048);
    process.env.FRIDGEMIND_JSON_BODY_LIMIT = "50mb";
    assert.equal(jsonBodyLimitBytes(), 8 * 1024 * 1024);
  });
});

describe("app token and image flag", () => {
  test("compares tokens without throwing when lengths differ", () => {
    assert.equal(safeEqual("same-token", "same-token"), true);
    assert.equal(safeEqual("same-token", "other-token"), false);
    assert.equal(safeEqual("short", "much-longer-token"), false);
    assert.equal(safeEqual("", "x"), false);
  });

  test("keeps image generation disabled unless the flag is explicitly on", () => {
    delete process.env.FRIDGEMIND_IMAGE_GENERATION_ENABLED;
    assert.equal(imageGenerationEnabled(), false);
    for (const value of ["true", "TRUE", "1", "yes", "on"]) {
      process.env.FRIDGEMIND_IMAGE_GENERATION_ENABLED = value;
      assert.equal(imageGenerationEnabled(), true);
    }
    process.env.FRIDGEMIND_IMAGE_GENERATION_ENABLED = "false";
    assert.equal(imageGenerationEnabled(), false);
  });
});

describe("food name matching", () => {
  test("matches the same food across case, accents and plurals", () => {
    assert.equal(sameFoodName("Pomme", "pomme"), true);
    assert.equal(sameFoodName("pommes", "pomme"), true);
    assert.equal(sameFoodName("pommes de terre", "pomme de terre"), true);
    assert.equal(sameFoodName("Œufs", "oeufs"), true);
    assert.equal(sameFoodName("tomatoes", "tomato"), true);
    assert.equal(sameFoodName("Lait", "lait"), true);
  });

  test("treats overlapping words as different foods", () => {
    assert.equal(sameFoodName("pomme de terre", "pomme"), false);
    assert.equal(sameFoodName("jus d'orange", "orange"), false);
    assert.equal(sameFoodName("beurre", "lait"), false);
    assert.equal(sameFoodName("", "pomme"), false);
    assert.equal(sameFoodName("Pomme verte", "Pomme"), false);
  });

  test("clears fromInventory claims the inventory cannot support", () => {
    const inventory = [{ name: "Pomme" }];
    const result = {
      recipes: [{
        ingredients: [
          { name: "Pommes", fromInventory: true },
          { name: "Pommes de terre", fromInventory: true },
          { name: "Sel", fromInventory: true },
          { name: "Sucre", fromInventory: false }
        ]
      }]
    };
    const corrected = correctFromInventoryFlags(result, inventory);
    assert.equal(corrected, 2);
    const flags = result.recipes[0].ingredients.map((i) => i.fromInventory);
    assert.deepEqual(flags, [true, false, false, false]);
  });

  test("tolerates malformed provider payloads", () => {
    assert.equal(correctFromInventoryFlags(null, []), 0);
    assert.equal(correctFromInventoryFlags({ recipes: [null, {}] }, [{ name: "x" }]), 0);
  });
});
