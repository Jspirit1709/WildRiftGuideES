# RiftWise

[![Android CI](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml)
[![Release Signed APK](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml)
[![Daily Stats Pack](https://github.com/yooyoo78/RiftWise/actions/workflows/daily-stats.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/daily-stats.yml)
[![Patch Watch](https://github.com/yooyoo78/RiftWise/actions/workflows/patch-watch.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/patch-watch.yml)

**RiftWise** คือแอปพลิเคชันผู้ช่วยเล่นเกม **League of Legends: Wild Rift** สไตล์ Modern Retro แบบ All-in-One ครอบคลุมระบบวิเคราะห์ Draft & Counter, Free Floating Overlay Hub, Hybrid AI Coach (Text & Screen Vision) และระบบ Standalone Signed OTA Data Pack สมบูรณ์แบบในตัวเอง

---

## 📌 เวอร์ชันปัจจุบัน: v1.3.5 (versionCode 11)
* **เป้าหมายข้อมูลเกม:** Wild Rift Official Patch 7.3h
* **ความต้องการระบบ:** Android 8.0 (API Level 26) ขึ้นไป, แนะนำ Android 10+

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.3.5 (Release Checklist)
- [x] chore(gradle): upgrade Gradle wrapper from 9.3.1 to 9.9.4

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.3.4 (Release Checklist)
- [x] ci(release): run unit tests and build release APK before committing version bump and pushing tag
- [x] ci(release): split Gradle steps with --stacktrace for clearer failure diagnostics

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.3.3 (Release Checklist)
- [x] test(ai): import ExternalAiModelDiscoveryUtils in EngineModuleUnitTests
- [x] fix(ai): support OpenRouter vision json, handle empty responses gracefully, and clarify error messages
- [x] test(champions): wait for champions list to settle before scrolling to smolder
- [x] ci: upgrade GitHub Actions to Node 24 compatible versions

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.3.2 (Release Checklist)
- [x] Update README to remove old version log and instructions
- [x] feat(ai): update default Free Tier AI models from official provider catalogs

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.3.1 (Release Checklist)
- [x] test(journal): wait for journal_summary_card to eliminate async timing flake
- [x] feat(theme): replace Midnight and Pearl with Vintage Terracotta and Basalt & Sandstone

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.3.0 (Release Checklist)
- [x] test(ui): update settings_theme testTag to pearl
- [x] test(ui): update theme preset testTags to midnight and pearl
- [x] feat(ui): adopt Drakewise GUI style and Graphite/Midnight/Pearl themes across app and overlay
- [x] Clean up version log and feature descriptions
---

## ⚡ ฟีเจอร์หลัก (Key Features)

### 1. 🪟 Free Floating Overlay & Bubble Hub
- หน้าต่างลอยพร้อม Bubble ลอยบนหน้าจอเกม เคลื่อนย้ายได้อย่างอิสระ แตะเพื่อพับเก็บหรือขยาย
- ปรับขนาดหน้าต่างลอย (Small, Medium, Large) และอัตราส่วนหน้าจอ (Auto, 4:3, 16:9, Compact Phone)
- ปุ่มสแกนหน้าจอแบบ Zero-Occlusion ซ่อนหน้าต่างลอยชั่วคราวขณะแคปภาพ เพื่อไม่ให้มีอะไรบังข้อมูลในเกม
- ปิดหน้าต่างลอยถาวรได้ทันทีจาก Notification Bar เพียงแตะเดียว

### 2. 🎨 4 Earth-Tone Retro Minimalist Themes
- **Vintage Terracotta:** สีดินเผา แดดอุ่น และสีทรายนุ่มนวล บนพื้นหลังถ่านอุ่นลึก
- **Sepia Espresso:** กาแฟคั่วเข้ม ตัดกับสีทองกระดาษสา (Parchment Gold) สไตล์สมุดบันทึกนักวางแผน
- **Sage Olive:** เขียวเสจพฤกษศาสตร์และโอลีฟวินเทจ ผ่อนคลายสายตา
- **Basalt & Sandstone:** ดำสนิทหินบะซอลต์ ตัดกับสีหินทรายโบราณ มินิมอล คมกริบ สไตล์ OLED

### 3. 🧠 Hybrid AI Coach & Live Screen Vision
- **Local-First Zero Latency:** ให้คำแนะนำแก้ทางและบิลด์ไอเทมเบื้องต้นได้ทันที 0 วินาทีแบบออฟไลน์
- **Dynamic BYOK (Bring Your Own Key):** รองรับ Google AI Studio (Gemini 2.5 Flash), Groq, OpenRouter, OpenAI และ Custom Endpoint
- **Dual Engine Selection:** เลือกโมเดลที่ถนัดแยกตามงาน (เช่น โมเดลที่ตอบแชทเก่งสำหรับ Coach และโมเดลที่อ่านภาพเก่งสำหรับ Vision Scanner)
- **Safe Hardware Keystore:** API Key ถูกเข้ารหัสด้วย AES-256-GCM ผ่าน Hardware Keystore ในเครื่อง ไม่ถูกส่งออกสู่คลาวด์ภายนอก

### 4. 📦 Standalone Signed OTA Data Updates & Server Meta Sync
- **ECDSA P-256 Signature:** แพ็กเกจข้อมูลเกมผ่านการตรวจสอบลายเซ็นดิจิทัลและ SHA-256 Checksum ก่อนบันทึกลง SQLite เสมอ ป้องกันการดัดแปลงข้อมูล
- **Auto Rollback Snapshot:** สำรองฐานข้อมูลเดิมอัตโนมัติก่อนติดตั้งแพทช์ใหม่ สามารถกดกู้คืนย้อนกลับได้ทันทีใน 1 วินาที
- **Live CN Diamond+ Meta:** ซิงค์ข้อมูลอัตราชนะ (Win Rate), อัตราเลือก (Pick Rate), อัตราแบน (Ban Rate) และ Tier Rank สดๆ จากเซิร์ฟเวอร์ทางการของ Tencent

### 5. 🛡️ Play Store & Riot Games Compliance
- **Zero AccessibilityService:** ไม่มี Background Keylogging, Gesture Injection หรือ Hooking ใดๆ ที่ผิดกฎ Riot Anti-Cheat
- **Zero Firebase:** ไร้การเก็บข้อมูล Telemetry ส่วนตัวที่ไม่จำเป็น
- **Explicit MediaProjection:** ระบบสแกนจอทำงานเฉพาะเมื่อผู้ใช้กดยืนยันให้สิทธิ์ด้วยตนเองเท่านั้น

---

## 🛠️ โครงสร้างโปรเจกต์ (Structure)

```text
RiftWise/
├── app/                  # Native Android App (Kotlin 2.2, Jetpack Compose M3, Room, Moshi, Coroutines)
│   ├── src/main/java/    # Clean Architecture (ai, capture, data, domain, overlay, ui)
│   └── src/main/res/     # Resources, Adaptive Icons (Modern Retro Vector), Fonts
├── data-pack/            # ข้อมูลแพตช์เกมและไอคอนสำหรับ OTA (ECDSA Signed)
│   ├── core/             # Core game data (champions, items, runes, spells, patches)
│   └── wrai/             # Signed OTA bundle (manifest.json, patch_pack.json)
├── tools/                # Python & Bash Automation Tools (Standalone OTA sync, validator, patch watch)
└── .github/workflows/    # CI/CD Workflows (Android CI, Release Signed APK, Daily Stats, Patch Watch)
```

---
