# RiftWise

[![Android CI](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml)
[![Release Signed APK](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml)
[![Daily Stats Pack](https://github.com/yooyoo78/RiftWise/actions/workflows/daily-stats.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/daily-stats.yml)
[![Patch Watch](https://github.com/yooyoo78/RiftWise/actions/workflows/patch-watch.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/patch-watch.yml)

**RiftWise** es una aplicación de asistencia para **League of Legends: Wild Rift** estilo Modern Retro All-in-One que incluye análisis de Draft & Counter, Free Floating Overlay Hub, Hybrid AI Coach (Text & Screen Vision) y sistema Standalone Signed OTA Data Pack completamente autocontenido

---

## 📌 Versión actual: v1.3.5 (versionCode 11)
* **Objetivo de datos del juego:** Wild Rift Official Patch 7.3h
* **Requisitos del sistema:** Android 8.0 (API Level 26) o superior, se recomienda Android 10+

### 📋 Registro de actualización de versión v1.3.5 (Release Checklist)
- [x] chore(gradle): upgrade Gradle wrapper from 9.3.1 to 9.9.4

### 📋 Registro de actualización de versión v1.3.4 (Release Checklist)
- [x] ci(release): run unit tests and build release APK before committing version bump and pushing tag
- [x] ci(release): split Gradle steps with --stacktrace for clearer failure diagnostics

### 📋 Registro de actualización de versión v1.3.3 (Release Checklist)
- [x] test(ai): import ExternalAiModelDiscoveryUtils in EngineModuleUnitTests
- [x] fix(ai): support OpenRouter vision json, handle empty responses gracefully, and clarify error messages
- [x] test(champions): wait for champions list to settle before scrolling to smolder
- [x] ci: upgrade GitHub Actions to Node 24 compatible versions

### 📋 Registro de actualización de versión v1.3.2 (Release Checklist)
- [x] Update README to remove old version log and instructions
- [x] feat(ai): update default Free Tier AI models from official provider catalogs

### 📋 Registro de actualización de versión v1.3.1 (Release Checklist)
- [x] test(journal): wait for journal_summary_card to eliminate async timing flake
- [x] feat(theme): replace Midnight and Pearl with Vintage Terracotta and Basalt & Sandstone

### 📋 Registro de actualización de versión v1.3.0 (Release Checklist)
- [x] test(ui): update settings_theme testTag to pearl
- [x] test(ui): update theme preset testTags to midnight and pearl
- [x] feat(ui): adopt Drakewise GUI style and Graphite/Midnight/Pearl themes across app and overlay
- [x] Clean up version log and feature descriptions
---

## ⚡ Funciones principales (Key Features)

### 1. 🪟 Free Floating Overlay & Bubble Hub
- Ventana flotante con Bubble sobre la pantalla del juego, se puede mover libremente, tocar para plegar u expandir
- Ajusta el tamaño de la ventana flotante (Small, Medium, Large) y la relación de aspecto de pantalla (Auto, 4:3, 16:9, Compact Phone)
- Botón de escaneo de pantalla Zero-Occlusion que oculta la ventana flotante temporalmente al capturar la imagen, para que nada tape la información del juego
- Cierra la ventana flotante permanentemente desde la Notification Bar con un solo toque

### 2. 🎨 4 Earth-Tone Retro Minimalist Themes
- **Vintage Terracotta:** arcilla cocida, sol cálido y arena suave sobre fondo de carbón cálido profundo
- **Sepia Espresso:** café tostado intenso contrastado con oro pergamino (Parchment Gold), estilo cuaderno de planificador
- **Sage Olive:** verde salvia botánico y oliva vintage, relajante para la vista
- **Basalt & Sandstone:** negro profundo de basalto contrastado con piedra arenisca antigua, minimalista, afilado, estilo OLED

### 3. 🧠 Hybrid AI Coach & Live Screen Vision
- **Local-First Zero Latency:** ofrece sugerencias de lane e items básicos al instante, 0 segundos, sin conexión
- **Dynamic BYOK (Bring Your Own Key):** compatible con Google AI Studio (Gemini 2.5 Flash), Groq, OpenRouter, OpenAI y Custom Endpoint
- **Dual Engine Selection:** elige el modelo adecuado según la tarea (p. ej., un modelo bueno para chat como Coach y uno bueno leyendo imágenes como Vision Scanner)
- **Safe Hardware Keystore:** la API Key se cifra con AES-256-GCM mediante el Hardware Keystore del dispositivo, nunca se envía a la nube externa

### 4. 📦 Standalone Signed OTA Data Updates & Server Meta Sync
- **ECDSA P-256 Signature:** los paquetes de datos del juego siempre pasan por verificación de firma digital y SHA-256 Checksum antes de guardarse en SQLite, protegiendo contra manipulación de datos
- **Auto Rollback Snapshot:** respalda la base de datos anterior automáticamente antes de instalar un nuevo parche; puedes restaurarlo al instante en 1 segundo
- **Live CN Diamond+ Meta:** sincroniza Win Rate, Pick Rate, Ban Rate y Tier Rank en vivo desde el servidor oficial de Tencent

### 5. 🛡️ Play Store & Riot Games Compliance
- **Zero AccessibilityService:** sin Background Keylogging, Gesture Injection ni Hooking que infrinjan las reglas del Anti-Cheat de Riot
- **Zero Firebase:** sin recolección de Telemetry personal innecesaria
- **Explicit MediaProjection:** el escaneo de pantalla solo funciona cuando el usuario confirma el permiso manualmente

---

## 🛠️ Estructura del proyecto (Structure)

```text
RiftWise/
├── app/                  # Native Android App (Kotlin 2.2, Jetpack Compose M3, Room, Moshi, Coroutines)
│   ├── src/main/java/    # Clean Architecture (ai, capture, data, domain, overlay, ui)
│   └── src/main/res/     # Resources, Adaptive Icons (Modern Retro Vector), Fonts
├── data-pack/            # Datos de parches del juego e iconos para OTA (ECDSA Signed)
│   ├── core/             # Core game data (champions, items, runes, spells, patches)
│   └── wrai/             # Signed OTA bundle (manifest.json, patch_pack.json)
├── tools/                # Python & Bash Automation Tools (Standalone OTA sync, validator, patch watch)
└── .github/workflows/    # CI/CD Workflows (Android CI, Release Signed APK, Daily Stats, Patch Watch)
```

---
