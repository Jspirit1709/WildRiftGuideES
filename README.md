# RiftWise

[![Android CI](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/android-ci.yml)
[![Release Signed APK](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml/badge.svg)](https://github.com/yooyoo78/RiftWise/actions/workflows/release-signed.yml)

**RiftWise** คือแอปคู่ใจผู้เล่น League of Legends: Wild Rift (Patch 7.3f) แบบ All-in-One รวมระบบแนะนำ Draft & Counter, Free Floating Overlay Hub, Hybrid AI Coach และ Signed OTA Data Pack ไว้ในที่เดียว

---

## ⚡ ฟีเจอร์หลัก (Key Features)

- **Free Floating Overlay & Bubble**: หน้าต่างลอยเชื่อมติดกับ Bubble เคลื่อนย้ายได้อย่างอิสระขณะกาง, แตะเพื่อพับเก็บ, และกดปิดถาวรจาก Notification ได้ทันทีในคำสั่งเดียว
- **Counter & Draft Pick**: แนะนำตัวแก้ทางตรงเลน (Lane Counters) และตัวเลือกเติมเต็มทีมไฟต์ (Teamfight & Synergy Fillers)
- **Hybrid AI Coach**: ให้คำแนะนำด่วนแบบ Local-First ทันที (0 วินาที) พร้อมรองรับ Dynamic BYOK AI (Gemini, Groq, OpenRouter, OpenAI, Custom Endpoints)
- **Signed OTA Data Updates**: อัปเดตข้อมูลแพตช์เกมผ่าน OTA ปลอดภัยด้วยการตรวจสอบลายเซ็นดิจิทัล ECDSA P-256
- **Play Store & Riot Compliant**: ไร้ Firebase (Zero Firebase), ไร้ AccessibilityService, ใช้เฉพาะ MediaProjection ที่ผู้ใช้กดยินยอม ปลอดภัยจากการโดนแบน

---

## 🛠️ โครงสร้างโปรเจกต์ (Structure)

```text
RiftWise/
├── app/          # Native Android App (Kotlin, Compose M3, Room, Moshi, Coroutines)
├── data-pack/    # ข้อมูลแพตช์เกมและไอคอนสำหรับ OTA (ECDSA Signed)
├── tools/        # สคริปต์ Python/Bash สร้าง Data Pack และ Sign OTA
└── docs/         # เอกสาร Architecture และ Automation
```

---

## 🚀 การติดตั้งและคอมไพล์ (Build & Run)

- **ความต้องการระบบ**: JDK 21 (สำหรับ Android SDK 36) และ Android Studio Ladybug หรือใหม่กว่า
- **คอมไพล์ Debug APK**:
  ```bash
  ./gradlew assembleDebug
  ```
- **รัน Unit Tests & Lint**:
  ```bash
  ./gradlew testDebugUnitTest lintDebug
  ```
