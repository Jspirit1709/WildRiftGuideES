# Security Policy

## 1. Key Storage & Privacy (BYOK)
- **Android Keystore AES-256-GCM**: API Keys ของผู้ใช้ (Gemini, Groq, OpenRouter, OpenAI) ถูกเข้ารหัสผ่าน Hardware-backed Keystore ในเครื่องผู้ใช้เท่านั้น
- **Zero Cloud Leak**: ปิดการสำรองข้อมูลขึ้น Cloud (`backup_rules.xml` และ `data_extraction_rules.xml`) ข้อมูลคีย์ไม่ถูกส่งออกภายนอก

## 2. Signed OTA Patch Verification
- **ECDSA P-256 (`SHA256withECDSA`)**: ข้อมูลแพตช์เกม (`data-pack`) ทุกชุดต้องผ่านการตรวจสอบลายเซ็นดิจิทัลและ SHA-256 checksum ก่อนนำเข้าฐานข้อมูล Room
- Private Key สำหรับ Sign ข้อมูลจะไม่ถูกจัดเก็บไว้ในแอปพลิเคชันเด็ดขาด

## 3. Riot Anti-Cheat & Google Play Compliance
- **Zero AccessibilityService**: ไม่มี Background Keylogging, Gesture Injection หรือ Hooking ใดๆ ที่ผิดกฎ Riot Games Anti-Cheat
- **Zero Firebase**: ไม่มีการเก็บข้อมูล Telemetry ส่วนตัวที่ไม่จำเป็น
- **Explicit MediaProjection**: การตรวจจับหน้าจอเกิดขึ้นเฉพาะเมื่อผู้ใช้กดยืนยันด้วยตนเองเท่านั้น

## 4. Vulnerability Reporting
หากพบช่องโหว่ด้านความปลอดภัย กรุณาแจ้งผ่าน [GitHub Security Advisories](https://github.com/yooyoo78/RiftWise/security/advisories) ของ Repository
