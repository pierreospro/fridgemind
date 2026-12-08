import express from "express";
import path from "node:path";
import { pathToFileURL } from "node:url";
import recipesHandler from "./api/recipes.js";
import productImageHandler from "./api/product-image.js";
import scanHandler from "./api/scan.js";
import { apiErrorHandler, jsonBodyLimitBytes, logGuardConfig, trustProxyHops } from "./api/guard.js";

export function createApp() {
  const app = express();
  app.disable("x-powered-by");
  const hops = trustProxyHops();
  app.set("trust proxy", hops > 0 ? hops : false);
  app.use(express.json({ limit: jsonBodyLimitBytes() }));

  app.get("/health", (_req, res) => res.status(200).json({ status: "ok", service: "gardemanger-ai-api" }));
  app.all("/api/recipes", recipesHandler);
  app.all("/api/product-image", productImageHandler);
  app.all("/api/scan", scanHandler);
  app.use(apiErrorHandler);
  return app;
}

function isDirectRun() {
  const entry = process.argv[1];
  if (!entry) return false;
  return import.meta.url === pathToFileURL(path.resolve(entry)).href;
}

const app = createApp();

if (isDirectRun()) {
  logGuardConfig();
  const port = Number(process.env.PORT || 10000);
  app.listen(port, "0.0.0.0", () => {
    console.log(`Garde-Manger AI API listening on port ${port}`);
  });
}

export default app;
