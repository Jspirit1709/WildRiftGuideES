# Security Policy & Architecture

La seguridad y la protección de los datos de los usuarios son el corazón de **RiftWise**. Esta política de seguridad detalla las prácticas de cifrado, la gestión de claves secretas y el cumplimiento de las reglas de Riot Games y Google Play Policy

---

## 1. Gestión de claves secretas y privacidad (BYOK & Keystore)

- **Hardware-Backed Keystore (AES-256-GCM):**
  - Las claves API de los usuarios para los servicios de IA (Google AI Studio, Groq, OpenRouter, OpenAI, Custom Endpoints) se almacenan y cifran con medidas de seguridad a nivel de hardware (`AndroidKeyStore`) mediante el algoritmo `AES/GCM/NoPadding`
  - La clave solo se descifra en memoria RAM temporal mientras se envía la solicitud directamente al AI Endpoint
- **Zero Cloud Leak & No Automatic Backup:**
  - El sistema de respaldo externo está desactivado (`android:allowBackup="false"`)
  - Existen reglas explícitas `backup_rules.xml` y `data_extraction_rules.xml` para evitar que las Private Preferences y las claves API se filtren a través de las copias de seguridad del sistema operativo
- **Local-First Processing:**
  - La mayoría de los datos (cálculos de counters, builds de items, estadísticas de partidas, Rollback Snapshots) se procesan y almacenan íntegramente en la base de datos local Room SQLite

---

## 2. Verificación de seguridad del paquete OTA (Signed OTA Verification)

- **Digital Signature (ECDSA P-256 / SHA-256):**
  - Cada conjunto de datos de parches del juego y estadísticas (`data-pack`) debe firmarse digitalmente con una clave secreta ECDSA P-256 siempre antes
  - La app tiene una Public Key incrustada para verificar la firma digital y el SHA-256 Checksum de cada archivo. Si un archivo está manipulado, incompleto o la firma no coincide, el sistema rechaza la instalación de inmediato (Fail-Closed)
- **Strict Private Key Protection:**
  - La Private Key para firmar los datos OTA nunca se almacena en la app, el código fuente ni el repositorio Git
- **Database Rollback Protection:**
  - Existe un sistema que guarda un State Snapshot del original antes de cada actualización, para que el usuario pueda restaurar los datos anteriores de inmediato si detecta una anomalía

---

## 3. Cumplimiento de las normas (Riot Anti-Cheat & Google Play Compliance)

- **Zero AccessibilityService Abuse:**
  - No se utiliza `AccessibilityService` para interceptar mensajes, teclas o simular pulsaciones en pantalla sin autorización, lo cual podría considerarse trampas o ilegal
- **Explicit MediaProjection:**
  - La captura de pantalla (Screen Capture) para detectar campeones solo funciona cuando el usuario confirma el permiso mediante el diálogo del sistema Android manualmente
  - No hay captura de pantalla oculta en segundo plano
- **Zero Firebase & Zero Invasive Trackers:**
  - La app no incluye Firebase SDK, Google Analytics ni Telemetry Trackers ocultos, para preservar al máximo la privacidad de los jugadores

---

## 4. Versiones con soporte de seguridad (Supported Versions)

| Version | Supported | Notes |
| :--- | :--- | :--- |
| **v1.1.x** | ✅ Soportada | Versión actual, se recomienda actualizar |
| **v1.0.x** | ⚠️ Fin de soporte | Actualiza a v1.1.0 o superior |

---

## 5. Reporte de vulnerabilidades de seguridad (Vulnerability Reporting)

Si descubres una vulnerabilidad de seguridad o un defecto que pueda afectar la seguridad de los datos:
1. Informa a través de [GitHub Security Advisories](https://github.com/yooyoo78/RiftWise/security/advisories) del repositorio
2. Evita revelar la vulnerabilidad públicamente antes de que el equipo tenga la oportunidad de revisarla y corregirla
3. El equipo revisará y publicará un parche correctivo lo antes posible
