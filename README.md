# Garde-Manger — Android

Garde-Manger is a native Android app to help people track food at home, reduce waste, manage expiry dates, maintain a shopping list, and discover recipes from ingredients they already have.

## Product principles
- Native Android: Kotlin + Jetpack Compose + Material 3
- Offline-first, no mandatory account
- Warm, premium visual identity: sage green, cream, clear typography
- Helpful, calm UX; no shame or guilt about food waste
- Hosted AI recipes through a backend proxy; never ship provider API keys in the APK
- Free at launch; premium capabilities may be introduced later

## Current status (0.7.0)
MVP plus dark mode (system night switch), an in-app language switch (auto /
English / French), inventory location chips, quick-expiry chips (+3 days / +1
week / +1 month), a bulk "add missing" button for out-of-stock items, and a
recipe detail action that pushes missing ingredients to the shopping list with
dedupe. Persistent inventory with expiry tracking (Room, migrations tested to
schema v7), shopping list with a catalog picker, optional quantities, dedup and
clear-checked, receipt and product photo scanning (user reviews every suggestion
before it lands), AI recipe generation with favorites, daily expiry reminder
notifications via WorkManager, and bilingual English/French copy. A debug APK is
published on the Pages site; CI runs unit tests, API tests, debug and release
builds on every push.

The AI features need the API below to be running and configured. Without it, the app shows a clear error on the Recipes and Scan tabs; inventory, shopping list and favorites keep working fully offline.

## Technology
- Kotlin
- Jetpack Compose and Material 3
- Android Gradle Plugin 8.13.2
- Kotlin 2.2.20
- JDK 17
- minSdk 26, compile/target SDK 36
- Room for local persistence (schema v7, hand-written migrations with SQL tests)
- WorkManager for the daily expiry reminder
- Manual tab navigation (no NavHost yet)

## Build
The GitHub Actions workflow runs a debug APK build and unit tests on pushes and pull requests. A second job builds a signed release Android App Bundle when the upload keystore secrets are configured, and skips signing without failing CI when they are absent. Release builds use R8 and resource shrinking. See [RELEASE.md](RELEASE.md) for the upload keystore, GitHub secrets, and Play App Signing.

For a local build, open this folder in Android Studio and sync Gradle. `gradle assembleRelease` produces a minified release APK; it is signed only when the keystore settings from RELEASE.md are set.

## Play listing

- Adaptive launcher icon: a vector foreground (fridge, leaf and spark) on a fresh green background, plus a monochrome layer for themed icons. The manifest points `android:icon` and `android:roundIcon` at `@mipmap/ic_launcher`.
- 512×512 Play Store icon: `docs/store/play-store-icon-512.png`.
- Privacy policy, in English and French: `docs/privacy-policy.md`, and the HTML page `docs/privacy.html`. The Pages site is published from the `gh-pages` branch: landing page with the test APK at the root, this policy at `privacy.html`. The in-app notice opens `https://pierreospro.github.io/fridgemind/privacy.html`.
- The contact email in the policy is a **TODO** placeholder. Replace it before the Play submission.
- `android:allowBackup` is `false`. The on-device inventory and shopping list are not copied into Android cloud backup.

## Crash reporting

The Sentry Android SDK is included and stays disabled until a DSN is injected at build time. No DSN or auth token is committed.

Provide `SENTRY_DSN` in one of these ways. The first non-blank value wins:

1. Gradle property, for example `gradle -PSENTRY_DSN=https://examplePublicKey@o123.ingest.sentry.io/456 assembleRelease`, or the same `SENTRY_DSN=...` line in `~/.gradle/gradle.properties` (not in this repo's `gradle.properties`).
2. Environment variable `SENTRY_DSN`.
3. `SENTRY_DSN=...` in `local.properties`, which is already gitignored.

A debug build from a checkout without that value does not initialize Sentry. The app does not enable personal-data collection, performance tracing, automatic session tracking, or crash screenshots.

The Sentry Gradle plugin is not applied. Uploading ProGuard mapping files would need a `SENTRY_AUTH_TOKEN` kept in CI secrets, not in the repo. Add that plugin only when a minified release needs readable stack traces.

Firebase Crashlytics is an alternative. It needs a Firebase project and a `google-services.json` on the build machine. Do not commit that file if you treat the Firebase config as private, and it is a heavier setup than a DSN injected at build time. This project uses Sentry so the app still compiles and runs with crash reporting off when no DSN is present.

## AI stack and the check script
Provider priority in the API: **Groq** (when `GROQ_API_KEY` is set), then FreeLLMAPI, then OpenRouter. The phone only ever talks to the Garde-Manger API; provider keys stay server-side.

Groq is the simplest path: a hosted OpenAI-compatible API, one key from https://console.groq.com/keys, nothing to install. The built-in default for both recipes and vision scanning is `qwen/qwen3.8-27b`, verified 2026-12-02 against a live key (JSON mode and image inputs confirmed). Override with `GROQ_RECIPE_MODEL` / `GROQ_VISION_MODEL`.

Minimal setup on the machine that runs the API:

1. `cp .env.example .env`, fill `GROQ_API_KEY` (and `FRIDGEMIND_APP_TOKEN`, shared with the app build).
2. `npm ci && node server.js`
3. Verify everything in one pass: `node tools/check-ai-stack.mjs --api http://127.0.0.1:10000` — checks config, the provider (models list, text probe, vision probe), health, recipes and scan end to end.

Alternative: FreeLLMAPI, an open-source self-hosted router (github.com/tashfeenahmed/freellmapi). One Docker container exposes a single OpenAI-compatible endpoint and fails over between the free provider keys you add in its dashboard: `curl -fsSL https://freellmapi.co/install.sh | bash`, open `http://localhost:3001`, copy the unified key into `FREELLMAPI_API_KEY`. Vision there uses model `auto`: the router restricts image requests to vision-capable models and answers 422 when none is enabled.

The Android side reads the API host from `BuildConfig.FRIDGEMIND_AI_BASE_URL`. Move the backend without touching code: build with `-PFRIDGEMIND_AI_BASE_URL=https://new.host` or set `FRIDGEMIND_AI_BASE_URL` in `local.properties` / the environment (same precedence as the app token).

## Important implementation notes
- Do not treat expiry reminders as food-safety guarantees. The first recipe request says this in the app, and the privacy policy repeats it.
- Scanned items land without an expiry date (receipts rarely carry one); set it in the edit sheet to bring them into the expiry warnings.
- AI recipe responses must be validated and handled gracefully when the network is unavailable.
- `/api/recipes` re-checks every `fromInventory: true` claim against the real inventory before answering (word overlap is not a match: "pomme de terre" is not "pomme"), so the in-app "not in inventory" badge never lies.
- Keep secrets in server-side environment variables, not Android resources, source code or GitHub commits.

## API — protection du quota (V1)

Les routes `/api/recipes`, `/api/scan` et `/api/product-image` ont un plafond par adresse IP et une taille maximale de JSON. Le jeton partagé est facultatif : sans `FRIDGEMIND_APP_TOKEN`, le serveur journalise un avertissement, n'exige pas l'en-tête, et applique quand même le plafond.

- `FRIDGEMIND_APP_TOKEN` — secret partagé, dans le `.env` de la VM. L'app l'envoie dans `X-FridgeMind-Token` seulement s'il a été injecté à la compilation. S'il est défini des deux côtés, un jeton absent ou incorrect répond `401`.
- `FRIDGEMIND_TESTER_TOKEN` — jeton optionnel pour un build de test. S'il est défini et que la requête envoie le même secret dans `X-FridgeMind-Tester-Token`, le plafond par IP est ignoré. Le jeton d'application et la taille du JSON restent exigés. Sans cette variable, rien ne change. Le build release laisse ce champ vide ; seul un build debug le lit depuis Gradle, `local.properties` ou l'environnement.
- `FRIDGEMIND_RATE_LIMIT_WINDOW_MS` — fenêtre du plafond, en millisecondes (défaut `3600000`, soit 1 heure).
- `FRIDGEMIND_RECIPES_PER_WINDOW` — générations de recettes maximum par IP et par fenêtre (défaut `15`).
- `FRIDGEMIND_SCANS_PER_WINDOW` — analyses photo maximum par IP et par fenêtre (défaut `10`).
- `FRIDGEMIND_IMAGES_PER_WINDOW` — générations d'icônes maximum par IP et par fenêtre (défaut `8`).
- `FRIDGEMIND_JSON_BODY_LIMIT` — taille maximum du JSON (défaut `8mb`, pour les photos de scan ; de `1kb` à `8mb`). Au-delà, la réponse est `413`.
- `TRUST_PROXY_HOPS` — proxys de confiance pour l'IP client (défaut `1`).

Côté Android, le même nom se lit depuis la propriété Gradle, `local.properties`, ou la variable d'environnement, puis va dans `BuildConfig.FRIDGEMIND_APP_TOKEN`. Une valeur vide n'ajoute pas l'en-tête. Pour un build local : `FRIDGEMIND_APP_TOKEN=...` dans `local.properties`. Pour l'APK de GitHub Actions : le secret `FRIDGEMIND_APP_TOKEN`.

Le jeton dans l'APK n'empêche pas quelqu'un qui extrait l'application. Fixez aussi un plafond de dépense chez le fournisseur du modèle.
