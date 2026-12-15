package com.riftwise.app.domain

import com.riftwise.app.domain.CuratedCombosPart1.combo

internal object CuratedCombosPart4 {
  val entries: Map<String, List<ChampionComboEntry>> = mapOf(
        ),
      "jinx" to
        listOf(
          combo(
            "jnx_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Fishbones Rocket Shove",
            "เปิดปืนใหญ่ Q เคลียร์เวฟ",
            listOf("Q (Rocket)", "AA", "Q (Minigun)"),
            "Switch to Fishbones Rockets for splash clear on grouped minions, then swap back to Pow-Pow Minigun to save mana.",
            "สลับเป็นปืนใหญ่ Q ยิงกระจายใส่กลุ่มมิเนียน แล้วสลับกลับปืนกลประหยัดมานา",
            "One rocket splashes all 3 caster minions once you have Runaan's or IE.",
            "สลับยิงปืนใหญ่แค่ 2–3 นัดแล้วสลับกลับปืนกล จะดันไวโดยไม่เสียมานาฟรี",
          ),
          combo(
            "jnx_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "Range Poke & Zap",
            "ตอดระยะไกลด้วยปืนใหญ่ + W",
            listOf("Q (Rocket)", "AA", "W", "Q (Minigun)"),
            "Abuse rocket bonus range when enemy ADC steps up to last-hit, follow with Zap (W) only if minion line clears.",
            "แอบยิงปืนใหญ่ใส่จังหวะแครี่อีกฝั่งเดินมาลาสช็อต ถ้าทางโล่งปา W ซ้ำ",
            "Rockets get 110% AD scaling and longer range — harass freely out of short-range ADC reach.",
            "ปืนใหญ่ระยะไกลกว่าแครี่ส่วนใหญ่ ใช้ยิงฟรี 1 นัดทุกครั้งที่ศัตรูเดินเก็บเงิน",
          ),
          combo(
            "jnx_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "Chompers Snare & Mega Rocket",
            "ดัก E จับขา + ยิงอัลติปิด",
            listOf("E", "W", "AA", "R"),
            "Drop Flame Chompers (E) slightly behind the enemy's retreat path, hit W slow into rocket autos, and snipe with Super Mega Death Rocket (R).",
            "วางกับดัก E ดักทางถอย ยิง W สโลว์ต้อนเข้ากับดัก แล้วปิดด้วยจรวดใหญ่ R",
            "Layer E directly under CC'd targets from your support so Chompers arm in time.",
            "รอซัพพอร์ตเปิด CC ก่อนค่อยวาง E ใต้เท้าศัตรู กับดักจะงับทันพอดี",
          ),
          combo(
            "jnx_m_escape",
            ComboDifficulty.MEDIUM,
            ComboSituation.ESCAPE_SURVIVAL,
            "Self-Chompers & Zap Kite",
            "วาง E กันหน้าตัวเอง + หนี",
            listOf("E", "W", "Flash"),
            "Drop Chompers directly at your own feet between you and the assassin, shoot W behind to slow, and kite back.",
            "วาง E ลงตรงเท้าตัวเองขวางทางตัวล้วงที่วิ่งเข้ามา แล้วยิง W สโลว์พร้อมถอยออก",
            "Jinx E stops dashes like Lee Sin Q2, Leona E, and Vi Q mid-flight!",
            "กับดัก E หยุดสกิลพุ่งกลางอากาศได้หลายตัว วางดักหน้าตัวเองไว้เสมอ",
          ),
          combo(
            "jnx_h_tf",
            ComboDifficulty.HARD,
            ComboSituation.TEAMFIGHT,
            "Get Excited Reset Snowball",
            "ปั้น Passive วิ่งเร่งกวาดไฟต์",
            listOf("E", "W", "R", "AA", "Q (Rocket)"),
            "Stay max range behind tanks, fire R onto any sub-35% target or assist to trigger Get Excited!, then rocket-splash the entire team at warp speed.",
            "ยืนระยะไกลสุดหลังแทงค์ ปล่อย R เก็บตัวเลือดต่ำหรือแอสซิสต์เพื่อจุดติด Get Excited! แล้วสาดปืนใหญ่สปีดสูงกวาดทั้งทีม",
            "Get Excited! triggers on Epic Monster kills & Towers too — use Drake/Tower resets to chase!",
            "Passive ติดแม้ช่วยตีป้อมหรือมังกรแตก ใช้จังหวะเร่งสปีดนี้สลับไล่ยิงเก็บทั้งไฟต์",
          ),
  )
}
