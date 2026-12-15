package com.riftwise.app.data

data class DataSourceAttribution(
  val badge: String,
  val titleTh: String,
  val titleEn: String,
  val detailTh: String,
  val detailEn: String,
)

/** Centralized constants for all data source badges, attributions, and notices shown in AboutScreen. */
object DataSources {
  const val BADGE_OFFICIAL = "OFFICIAL"
  const val BADGE_COMMUNITY = "COMMUNITY"
  const val BADGE_WRTRUEMETA = "WRTRUEMETA"
  const val BADGE_CHINA_CHALLENGER = "CN CHALLENGER"

  const val RIOT_DISCLAIMER_EN =
    "RiftWise is a fan-made utility and isn't endorsed by Riot Games. It doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games, League of Legends, and Wild Rift are trademarks or registered trademarks of Riot Games, Inc."

  const val RIOT_DISCLAIMER_TH =
    "RiftWise เป็นแอปช่วยเล่นที่แฟนเกมสร้างขึ้น ไม่ได้รับการรับรองจาก Riot Games และไม่ได้สะท้อนความเห็นของ Riot Games หรือผู้เกี่ยวข้องอย่างเป็นทางการ"

  const val ESTIMATES_NOTE_TH =
    "ค่าความคุ้มทอง (Gold Efficiency), Effective HP, คะแนนดราฟต์ และช่วงพลัง (Power Spike) คำนวณจากข้อมูลชุดในแอปและมีป้ายกำกับค่าประมาณไว้ในหน้าจอที่เกี่ยวข้อง"

  const val ESTIMATES_NOTE_EN =
    "Gold efficiency, Effective HP, draft scores, and power spike indicators are computed from bundled game data and labeled as estimates where shown."

  val ALL: List<DataSourceAttribution> =
    listOf(
      DataSourceAttribution(
        badge = BADGE_OFFICIAL,
        titleTh = "บันทึกแพตช์ Riot Wild Rift (ทางการ)",
        titleEn = "Riot Wild Rift Official Patch Notes",
        detailTh = "รายละเอียดแพตช์ ตัวเลขฐานแชมเปี้ยน และคำอธิบายไอเทม/รูนจากบันทึกแพตช์ทางการ",
        detailEn = "Official patch changes, champion base stats, and item/rune descriptions.",
      ),
      DataSourceAttribution(
        badge = BADGE_COMMUNITY,
        titleTh = "คู่มือและข้อมูลจากชุมชนผู้เล่น",
        titleEn = "Community Guides & Matchup References",
        detailTh = "บิลด์แนะนำ แนวทางรับมือ (Counters) และทิปการยืนเลนที่รวบรวมและปรับปรุงสำหรับแอป",
        detailEn = "Recommended builds, counter notes, and lane tips curated from Wild Rift community guides.",
      ),
      DataSourceAttribution(
        badge = BADGE_WRTRUEMETA,
        titleTh = "WrTrueMeta (กระดานผู้นำ)",
        titleEn = "WrTrueMeta Leaderboard Stats",
        detailTh = "อัตราชนะและอันดับเทียร์จากผู้เล่นอันดับต้นๆ ของแต่ละแชมเปี้ยนในเกม (เซิร์ฟ EU)",
        detailEn = "Top leaderboard player win rates and tier rankings captured in-game.",
      ),
      DataSourceAttribution(
        badge = BADGE_CHINA_CHALLENGER,
        titleTh = "สถิติ Challenger เซิร์ฟจีน (Patch Movers)",
        titleEn = "China Challenger Stats (Patch Movers)",
        detailTh = "ส่วนต่างอัตราชนะและอัตราหยิบ (Win/Pick delta) ก่อนและหลังแพตช์สำหรับหน้า Patch Movers",
        detailEn = "Pre- vs. post-patch win rate and pick rate deltas for Patch Movers.",
      ),
    )
}
