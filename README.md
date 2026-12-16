# RiftWise

[![Android CI](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml)
[![Release Signed APK](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml)
[![Daily Stats Pack](https://github.com/yooyoo78/RiftWise/actions/workflows/daily-stats.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/daily-stats.yml)
[![Patch Watch](https://github.com/yooyoo78/RiftWise/actions/workflows/patch-watch.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/patch-watch.yml)

**RiftWise** คือแอปพลิเคชันผู้ช่วยเล่นเกม **League of Legends: Wild Rift** สไตล์ Modern Retro แบบ All-in-One ครอบคลุมระบบวิเคราะห์ Draft & Counter, Free Floating Overlay Hub, Hybrid AI Coach (Text & Screen Vision) และระบบ Standalone Signed OTA Data Pack สมบูรณ์แบบในตัวเอง

---

## 📌 เวอร์ชันปัจจุบัน: v1.2.2 (versionCode 5)
* **เป้าหมายข้อมูลเกม:** Wild Rift Official Patch 7.3h
* **ความต้องการระบบ:** Android 8.0 (API Level 26) ขึ้นไป, แนะนำ Android 10+

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.2.2 (Release Checklist)
- [x] fix(overlay): use preferencesFlow in OverlayFullAppWindow
- [x] feat(overlay): host Full App inside WindowManager floating window so game stays in foreground
- [x] Update version log for v1.2.1 release

### 📋 บันทึกการอัปเดตเวอร์ชัน v1.2.1 (Release Checklist)
- [x] fix(ui): bind meta sort and lane FilterChips to active theme palette
- [x] ci(release): auto-update README version and checklist on release

### 📋 บันทึกการอัปเดตเวอร์ชัน
- [x] **New Theme Palettes:** ออกแบบธีมใหม่ 4 สไตล์ **Earth-Tone Retro** สีน้อย เล่นความลึก เลเยอร์ และคอนทราสต์คมชัด สบายตา ไม่แสบตาเวลาเล่นเกมนานๆ (Vintage Terracotta, Sepia Espresso, Sage Olive, Basalt & Sandstone)
- [x] **Matching Bubble Icon:** ปรับเปลี่ยนไอคอนหน้าต่างลอย Bubble ให้เป็น **Crest Logo 'R'** ตราสัญลักษณ์เดียวกับ App Icon
- [x] **Dual AI Model Switcher:** เพิ่มการตั้งค่าและสลับโมเดล AI แยกอิสระระหว่าง **Text Coach** และ **Live Vision Scanner** รองรับทั้งจากหน้า Settings และแถบ Header ในหน้าต่างลอย
- [x] **Resilient Vision Auto-Fallback:** ระบบสแกนจออัจฉริยะ ตรวจจับคีย์อัตโนมัติ (Google AI Studio, Groq Llama 4, OpenRouter) และสลับโมเดลสำรองทันทีหากพบ Error
- [x] **Standalone Automation Pipeline:** ปรับปรุงระบบตรวจจับแพทช์ Riot และซิงค์ OTA Data Pack แบบ Standalone 100% พร้อมเปิด Issue ติดตามผลอัตโนมัติ
- [x] **Standardized Versioning:** รีเซ็ตระบบ Release สู่มาตรฐานแท็ก `v.*` และตั้งชื่อไฟล์ APK ทางการเป็น `RiftWise-v1.1.0.apk`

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

## 🚀 การติดตั้งและคอมไพล์ (Build & Run)

* **ความต้องการของระบบ:** JDK 21 (สำหรับ Android Target SDK 36) และ Android Studio Ladybug ขึ้นไป
* **คอมไพล์ Debug APK:**
  ```bash
  ./gradlew assembleDebug
  ```
* **รัน Unit Tests & Lint:**
  ```bash
  ./gradlew testDebugUnitTest lintDebug
  ```
* **สร้าง Signed Release APK (Local Keystore):**
  ```bash
  RIFTWISE_KEYSTORE_PATH=/path/to/keystore.jks \
  RIFTWISE_KEYSTORE_PASSWORD=your_pass \
  RIFTWISE_KEY_ALIAS=your_alias \
  RIFTWISE_KEY_PASSWORD=your_pass \
  ./gradlew assembleRelease
  ```

---

## 📜 เครดิตข้อมูลเกมและลิขสิทธิ์ (Game Data Credits)
* **Riot Games:** ข้อมูลอัปเดตแพทช์ทางการ สถิติสมดุลตัวละคร และภาพไอคอนทางการ ([wildrift.leagueoflegends.com](https://wildrift.leagueoflegends.com))
* **WrTrueMeta:** สถิติเทียร์ลิสต์ บิลด์แนะนำ และตัวแก้ทางจากสถิติชุมชนผู้เล่น ([wrtruemeta.com](https://wrtruemeta.com))
* **Tencent Official API:** ข้อมูลสถิติแรงก์ Diamond+ ของเซิร์ฟเวอร์ทางการ
* *RiftWise เป็นแอปพลิเคชัน Companion ที่พัฒนาขึ้นโดยไม่แสวงหาผลกำไร และไม่ได้มีส่วนเกี่ยวข้องอย่างเป็นทางการกับ Riot Games หรือ Tencent*
