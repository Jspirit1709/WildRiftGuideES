# RiftWise (All-in-One Wild Rift Companion & Data Pack Monorepo)

RiftWise unifies the clean, lightweight architecture of **Drakewise**, the rich Hextech UI, Room database, Analyzer, and BYOK Multi-AI Coach of **WR-AI-studio-**, and the signed OTA data pipeline of **wr-patch** into a single repository and Android application.

## Structure
- `app/` — Native Android application (`com.riftwise.app`, Kotlin + Jetpack Compose + Material 3 + Room + DataStore + Moshi + OkHttp + Coil).
  - **Zero Firebase**, **Zero AccessibilityService** — strictly Play Store & Riot compliant.
  - **BYOK AI** — Supports Gemini, OpenAI, OpenRouter, Groq, and custom endpoints using user-supplied keys.
  - **MediaProjection Scan** — User-initiated screen capture only.
- `data-pack/` — Signed OTA game data (`core/`, `wrai/`, `icons/`).
- `tools/` — Python & Bash data-pack builders, Riot official overrides, and ECDSA sign/validate scripts.
- `docs/` — [ARCHITECTURE.md](docs/ARCHITECTURE.md) and [AUTOMATION.md](docs/AUTOMATION.md).
- `.github/workflows/` — Unified CI, signed release, daily stats, and Riot patch watcher.
