# Security Policy & Architecture

ความปลอดภัยและการปกป้องข้อมูลของผู้ใช้เป็นหัวใจสำคัญของ **RiftWise** นโยบายความปลอดภัยนี้ระบุแนวปฏิบัติการเข้ารหัส การจัดการกุญแจลับ และการปฏิบัติตามกฎของ Riot Games และ Google Play Policy

---

## 1. การจัดการกุญแจลับและความเป็นส่วนตัว (BYOK & Keystore)

- **Hardware-Backed Keystore (AES-256-GCM):**
  - กุญแจ API ของผู้ใช้สำหรับบริการ AI (Google AI Studio, Groq, OpenRouter, OpenAI, Custom Endpoints) ถูกจัดเก็บและเข้ารหัสด้วยมาตรการความปลอดภัยระดับฮาร์ดแวร์ (`AndroidKeyStore`) ผ่านอัลกอริทึม `AES/GCM/NoPadding`
  - คีย์จะถูกถอดรหัสเฉพาะในหน่วยความจำ RAM ชั่วคราวขณะส่งคำขอไปยัง AI Endpoint โดยตรงเท่านั้น
- **Zero Cloud Leak & No Automatic Backup:**
  - ปิดการทำงานของระบบสำรองข้อมูลภายนอก (`android:allowBackup="false"`)
  - มีการกำหนดกฎ `backup_rules.xml` และ `data_extraction_rules.xml` ชัดเจนเพื่อป้องกันไม่ให้ Private Preferences และกุญแจ API หลุดรอดผ่านการสำรองข้อมูลของระบบปฏิบัติการ
- **Local-First Processing:**
  - ข้อมูลส่วนใหญ่ (การคำนวณเคาน์เตอร์, บิลด์ไอเทม, สถิติการเล่น, Rollback Snapshots) ประมวลผลและจัดเก็บบนฐานข้อมูล Room SQLite ในเครื่องทั้งหมด

---

## 2. การตรวจสอบความปลอดภัยแพ็กเกจ OTA (Signed OTA Verification)

- **Digital Signature (ECDSA P-256 / SHA-256):**
  - ข้อมูลแพตช์เกมและสถิติ (`data-pack`) ทุกชุดต้องได้รับการลงลายเซ็นดิจิทัลผ่านกุญแจลับ ECDSA P-256 ก่อนเสมอ
  - ตัวแอปมี Public Key ฝังอยู่ในตัวสำหรับตรวจสอบลายเซ็นดิจิทัลและ SHA-256 Checksum ของทุกไฟล์ หากไฟล์ถูกดัดแปลง มีความไม่สมบูรณ์ หรือลายเซ็นไม่ตรง ระบบจะปฏิเสธการติดตั้งทันที (Fail-Closed)
- **Strict Private Key Protection:**
  - Private Key สำหรับเซ็นข้อมูล OTA จะไม่ถูกจัดเก็บไว้ในตัวแอป ซอร์สโค้ด หรือ Git Repository เป็นอันขาด
- **Database Rollback Protection:**
  - มีระบบบันทึก State Snapshot เดิมก่อนการอัปเดตทุกครั้ง เพื่อให้ผู้ใช้สามารถย้อนกลับข้อมูลเดิมได้ทันทีหากพบความผิดปกติ

---

## 3. การปฏิบัติตามกฎเกณฑ์ (Riot Anti-Cheat & Google Play Compliance)

- **Zero AccessibilityService Abuse:**
  - ไม่มีการใช้งาน `AccessibilityService` ในการดักจับข้อความ แป้นพิมพ์ หรือจำลองการกดหน้าจอโดยไม่ได้รับอนุญาต ซึ่งอาจเข้าข่ายการโกงเกมหรือผิดกฎหมาย
- **Explicit MediaProjection:**
  - การจับภาพหน้าจอ (Screen Capture) เพื่อตรวจจับแชมเปียนจะทำงานเฉพาะเมื่อผู้ใช้กดยืนยันให้สิทธิ์ผ่าน Dialog ของระบบ Android ด้วยตนเองเท่านั้น
  - ไม่มีการแอบจับภาพหน้าจอในเบื้องหลัง
- **Zero Firebase & Zero Invasive Trackers:**
  - ตัวแอปไม่มีการติดตั้ง Firebase SDK, Google Analytics หรือ Telemetry Trackers แอบแฝง เพื่อรักษาความเป็นส่วนตัวสูงสุดของผู้เล่น

---

## 4. เวอร์ชันที่รองรับความปลอดภัย (Supported Versions)

| Version | Supported | Notes |
| :--- | :--- | :--- |
| **v1.1.x** | ✅ รองรับ | เวอร์ชันปัจจุบัน แนะนำให้อัปเดต |
| **v1.0.x** | ⚠️ ยุติการสนับสนุน | กรุณาอัปเดตเป็น v1.1.0 ขึ้นไป |

---

## 5. การรายงานช่องโหว่ความปลอดภัย (Vulnerability Reporting)

หากท่านค้นพบช่องโหว่ด้านความปลอดภัย หรือข้อบกพร่องที่อาจส่งผลกระทบต่อความปลอดภัยของข้อมูล:
1. กรุณาแจ้งผ่าน [GitHub Security Advisories](https://github.com/yooyoo78/RiftWise/security/advisories) ของ Repository
2. กรุณาหลีกเลี่ยงการเปิดเผยช่องโหว่สู่สาธารณะก่อนที่ทีมงานจะมีโอกาสตรวจสอบและแก้ไข
3. ทีมงานจะดำเนินการตรวจสอบและออกแพตช์แก้ไขอย่างเร่งด่วนที่สุด
