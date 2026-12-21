# RiftWise Architecture

## Package Map (`com.riftwise.app`)
- `core/` — Dependency container, bilingual `I18n.kt` (`tr(th, en)`), `SecureStore` for BYOK API keys.
- `data/` — `local/` (Room DB + DataStore), `remote/` (OTA Pack fetcher, ECDSA verifier, DDragon icon fallback, Riot patch checker), `repository/`.
- `domain/` — Pure JVM Kotlin engines (`DraftAdvisor`, `InGameAdvisor`, `SmartItemEngine`, `ChampionComboSynergyEngine`, `BuildAccuracyEngine`, `JournalStats`, `PackCompat`).
- `ai/` — `ExternalAiProvidersClient` (BYOK), `GeminiCoachService`, `LiveCoachVisionService`, `PostGameVisionService`, `CoachSpeechController` (TTS).
- `capture/` — User-initiated `MediaProjection` (`QuickCaptureService`, `QuickCaptureActivity`, `RiftQuickScanTileService`).
- `overlay/` — `OverlayHubService`, `OverlayPanelController`, reactive `OverlayColors` (`StateFlow`), `OverlayDraftView`, `OverlayGameView`.
- `ui/` — Hextech Material 3 theme, Spanish fonts (`Kanit`, `Sarabun`, `System Default`), Compose screens & components (all `<= 400` lines).
