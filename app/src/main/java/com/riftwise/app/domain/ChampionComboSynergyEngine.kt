package com.riftwise.app.domain

import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.ThreatTag

object ChampionComboSynergyEngine {
  private val CURATED_COMBOS: Map<String, List<ChampionComboEntry>> by lazy {
    CuratedCombosPart1.entries +
      CuratedCombosPart2.entries +
      CuratedCombosPart3.entries +
      CuratedCombosPart4.entries
  }

  fun getCombosForChampion(champion: ChampionData): List<ChampionComboEntry> {
    CURATED_COMBOS[champion.id]?.let { curated ->
      if (curated.isNotEmpty()) return curated
    }
    return synthesizeCombosFromKit(champion)
  }

  private fun synthesizeCombosFromKit(champion: ChampionData): List<ChampionComboEntry> {
    val qNameEn = champion.abilities.firstOrNull { it.slot.equals("Q", true) }?.nameEn ?: "Skill 1 (Q)"
    val qNameTh = champion.abilities.firstOrNull { it.slot.equals("Q", true) }?.nameTh ?: "สกิล 1 (Q)"
    val wNameEn = champion.abilities.firstOrNull { it.slot.equals("W", true) }?.nameEn ?: "Skill 2 (W)"
    val wNameTh = champion.abilities.firstOrNull { it.slot.equals("W", true) }?.nameTh ?: "สกิล 2 (W)"
    val eNameEn = champion.abilities.firstOrNull { it.slot.equals("E", true) }?.nameEn ?: "Skill 3 (E)"
    val eNameTh = champion.abilities.firstOrNull { it.slot.equals("E", true) }?.nameTh ?: "สกิล 3 (E)"
    val rNameEn = champion.abilities.firstOrNull { it.slot.equals("R", true) }?.nameEn ?: "Ultimate (R)"
    val rNameTh = champion.abilities.firstOrNull { it.slot.equals("R", true) }?.nameTh ?: "อัลติเมท (R)"

    val isMarksman = ChampionRole.MARKSMAN in champion.roles
    val isSupport = ChampionRole.SUPPORT in champion.roles
    val isTank = ChampionRole.TANK in champion.roles || champion.tankinessRating >= 8
    val isAssassin = ChampionRole.ASSASSIN in champion.roles
    val isMage = ChampionRole.MAGE in champion.roles
    val hasMobility = champion.mobilityRating >= 6
    val hasHighCc = champion.ccRating >= 6

    val basicWaveClear =
      when {
        isMarksman ->
          combo(
            "${champion.id}_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Wave Shove & Last-Hit Loop",
            "ดันเวฟและลาสช็อตเร็ว",
            listOf("Q", "AA", "W", "AA"),
            "Sweep the wave with $qNameEn, weave AAs to trim melees first, and drop $wNameEn on casters for fast lane priority.",
            "ใช้ $qNameTh กวาดเวฟแล้วสลับตีธรรมดามิเนียนแถวหน้า ตามด้วย $wNameTh เก็บแถวหลังเพื่อชิงจังหวะดัน",
            "Track enemy support threat before stepping past river mid-line.",
            "เช็คตำแหน่งซัพพอร์ตอีกฝั่งก่อนเดินข้ามกลางเลนไปดันเวฟ",
          )
        isSupport && !isMage ->
          combo(
            "${champion.id}_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Support Quest & Wave Help",
            "ช่วยเคลียร์เวฟ + เก็บเควสซัพพอร์ต",
            listOf("Q", "W", "AA"),
            "Help trim caster minions to low HP with $qNameEn/$wNameEn without stealing last-hits, freeing your ADC to recall or rotate.",
            "ช่วยตอดเลือดมิเนียนด้วย $qNameTh / $wNameTh ให้ง่ายต่อการลาสช็อตของแครี่ แล้วเดินคุมวิชั่นแม่น้ำ",
            "Use Support Quest stacks on cannon minions for maximum shared gold.",
            "เก็บสแต็กไอเทมซัพพอร์ตไว้ตีรถถังเสมอเพื่อแบ่งทองคุ้มที่สุด",
          )
        else ->
          combo(
            "${champion.id}_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Standard AoE Wave Clear",
            "คอมโบเคลียร์เวฟมาตรฐาน",
            listOf("Q", "W", "AA"),
            "Line up $qNameEn through both front and back creeps, then follow with $wNameEn to finish the wave quickly before roaming.",
            "วาง $qNameTh ให้โดนมิเนียนทั้งแถวหน้า-หลัง ตามด้วย $wNameTh เพื่อดันเวฟเข้าป้อมไวก่อนเดินแก๊ง",
            "Save $eNameEn whenever possible so you still have safety or counter-engage if ganked.",
            "พยายามเก็บ $eNameTh ไว้เสมอเผื่อป่าฝั่งตรงข้ามโผล่มาแก๊งระหว่างดันเวฟ",
          )
      }

    val basicTrade =
      when {
        isMarksman ->
          combo(
            "${champion.id}_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "Space & Burst Poke",
            "เทรดรักษาระยะในเลน",
            listOf("AA", "Q", "AA", "W"),
            "Punish last-hits with AA -> $qNameEn -> AA animation weave, layering $wNameEn before backing out of counter range.",
            "ดักยิงตอนอีกฝั่งลาสช็อตด้วย AA -> $qNameTh -> AA แล้วกด $wNameTh ทิ้งท้ายก่อนถอยรักษาระยะ",
            "Keep maximum auto range; step back during ability recovery animations.",
            "รักษาระยะตีไกลสุดเสมอ อย่าเดินชิดเกินจังหวะสกิลกำลังร่าย",
          )
        isTank || hasHighCc ->
          combo(
            "${champion.id}_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "CC Lock & Short Trade",
            "เปิด CC เทรดสั้นแล้วถอย",
            listOf("E", "Q", "W", "AA"),
            "Trigger engage/CC with $eNameEn into guaranteed $qNameEn + $wNameEn + AA, then disengage before extended DPS kicks in.",
            "เปิดด้วย $eNameTh จับจังหวะ แล้วยัด $qNameTh + $wNameTh + AA เสร็จแล้วถอยออกก่อนอีกฝั่งได้ยิงสวนยาว",
            "Trade around Bone Plating / Passive shield cooldowns for zero-loss skirmishes.",
            "เข้าเทรดเฉพาะตอนรูน Bone Plating หรือโล่พร้อมใช้ จะได้เปรียบแทบทุกรอบ",
          )
        else ->
          combo(
            "${champion.id}_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "Core 3-Hit Keystone Trade",
            "คอมโบเทรด 3 ฮิตปิดรูนหลัก",
            listOf("Q", "W", "AA"),
            "Poke with $qNameEn, confirm follow-up with $wNameEn, and weave 1 Auto Attack to trigger Electrocute/Conqueror stacks.",
            "เปิดด้วย $qNameTh ต่อด้วย $wNameTh และตบธรรมดา 1 ทีเพื่อปิดดาเมจรูนหลักหรือสะสมสแต็ก",
            "Clip the wave simultaneously to build lane priority while harassing.",
            "เล็งให้สกิลโดนทั้งมิเนียนและศัตรูพร้อมกัน จะคุมเลนได้ง่ายขึ้น",
          )
      }

    val mediumSoloKill =
      when {
        isAssassin || champion.burstRating >= 7 ->
          combo(
            "${champion.id}_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "Full All-In Burst Execution",
            "คอมโบเบิร์สปิดคิลเดี่ยว 100-0",
            listOf("E", "Q", "R", "W", "AA"),
            "Close distance with $eNameEn, weave $qNameEn into $rNameEn burst, and finish with $wNameEn + AA before they reach tower.",
            "เข้าประชิดด้วย $eNameTh ต่อด้วย $qNameTh + $rNameTh เบิร์สชุดใหญ่ แล้วย้ำด้วย $wNameTh + AA ปิดคิล",
            "Confirm enemy Stasis / Flash cooldown first so your $rNameEn isn't negated.",
            "เช็ค Stasis หรือ Flash ศัตรูก่อนทุ่ม $rNameTh จะได้ปิดคิลแบบชัวร์ไม่เสียอัลติฟรี",
          )
        isTank ->
          combo(
            "${champion.id}_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "CC Chain Lockdown Kill",
            "คอมโบจับล็อกต่อเนื่องให้เพื่อนปิด",
            listOf("R", "AA", "Q", "E", "W"),
            "Initiate with $rNameEn, weave AA + $qNameEn during knockup/stun window, then chain $eNameEn + $wNameEn to prevent any escape.",
            "เปิดฉากด้วย $rNameTh ต่อด้วยตีธรรมดาและ $qNameTh ก่อนหมดสถานะ CC แล้วต่อ $eNameTh + $wNameTh ล็อกยาว",
            "Wait 0.2s between CCs so durations don't overlap needlessly.",
            "เว้นจังหวะต่อ CC ประมาณ 0.2 วินาทีไม่ให้ทับกัน จะจับศัตรูนิ่งอยู่กับที่ได้นานสุด",
          )
        else ->
          combo(
            "${champion.id}_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "Ult Spike Duel Combo",
            "คอมโบปิดคิลจังหวะอัลติ",
            listOf("Q", "W", "R", "E", "AA"),
            "Whittle enemy to ~65% HP, lock in with $qNameEn -> $wNameEn -> $rNameEn, then use $eNameEn + AA to chase their retreat.",
            "ตอดเลือดลงราว 65% แล้วจัดชุด $qNameTh -> $wNameTh -> $rNameTh ก่อนใช้ $eNameTh + AA ไล่ปิด",
            "Hold $eNameEn slightly after $rNameEn to track enemy Flash or dash direction.",
            "เก็บ $eNameTh ไว้ตามจังหวะที่ศัตรู Flash หรือพุ่งหนีหลังโดน $rNameTh",
          )
      }

    val mediumEscape =
      when {
        hasMobility ->
          combo(
            "${champion.id}_m_escape",
            ComboDifficulty.MEDIUM,
            ComboSituation.ESCAPE_SURVIVAL,
            "Terrain Kite & Escape",
            "สโลว์ตัดจังหวะ + พุ่งหนีข้ามมุม",
            listOf("Q", "W", "E", "Flash"),
            "Slow or zone pursuers with $qNameEn/$wNameEn, then angle $eNameEn across walls or toward your turret.",
            "ปล่อย $qNameTh / $wNameTh สกัดจังหวะคนไล่ แล้วหันมุมใช้ $eNameTh พุ่งข้ามกำแพงหรือถอยเข้าป้อม",
            "Wait for enemy gap-closers to be spent before burning Flash.",
            "อดทนให้ตัวไล่ใช้สกิลพุ่งมาก่อนค่อยสวน Flash จะรอดได้แน่นอนกว่า",
          )
        else ->
          combo(
            "${champion.id}_m_escape",
            ComboDifficulty.MEDIUM,
            ComboSituation.ESCAPE_SURVIVAL,
            "Defensive Self-Peel Kite",
            "สกัดตัวล้วงเอาตัวรอดในไฟต์",
            listOf("E", "W", "Q", "Flash"),
            "Drop $eNameEn/$wNameEn directly between yourself and divers, counter with $qNameEn, and Flash laterally over terrain if trapped.",
            "วาง $eNameTh / $wNameTh กันหน้าตัวเองจากตัวล้วง ต่อด้วย $qNameTh แล้ว Flash ออกด้านข้างหรือข้ามกำแพงหากจวนตัว",
            "Buy Stasis or Quicksilver Enchant against heavy dive/pick comps.",
            "ออก Stasis หรือ QSS ไว้กดรับจังหวะล้วง จะช่วยให้รอดและปั้นดาเมจสวนได้",
          )
      }

    val hardTeamfight =
      combo(
        "${champion.id}_h_tf",
        ComboDifficulty.HARD,
        ComboSituation.TEAMFIGHT,
        "Flash-Engage Teamfight Peak",
        "คอมโบเปิด/ปิดเกม Teamfight",
        if (isMarksman) listOf("W", "Q", "AA", "R", "E", "Flash")
        else listOf("Flash", "R", "Q", "W", "E", "AA"),
        if (isMarksman) {
          "Hold $eNameEn/Flash purely to dodge primary engage, melt front-to-back with $qNameEn/$wNameEn + AA, and snipe low carries with $rNameEn."
        } else {
          "Wait for grouped targets in objective fights, chain Flash into $rNameEn -> $qNameEn -> $wNameEn across multiple threats, and reposition with $eNameEn."
        },
        if (isMarksman) {
          "เก็บ $eNameTh และ Flash ไว้หลบตัวล้วงเท่านั้น ยิงละลายแนวหน้าด้วย $qNameTh/$wNameTh + AA แล้วใช้ $rNameTh เก็บตัวหลัง"
        } else {
          "ดักจังหวะศัตรูยืนรวมกันหน้ามังกร/บารอน กด Flash ต่อ $rNameTh -> $qNameTh -> $wNameTh รวบหลายเป้าหมายแล้วใช้ $eNameTh จัดระยะ"
        },
        "Coordinate with your frontline CC timer so your burst/CC hits without overlap.",
        "ซิงค์จังหวะกับ CC ของแนวหน้าในทีมให้ดี เพื่อไม่ให้สกิลทับกันและปิดแครี่ให้ตายในชุดเดียว",
      )

    return listOf(basicWaveClear, basicTrade, mediumSoloKill, mediumEscape, hardTeamfight)
  }

  private data class CuratedSynergyRule(
    val partnerId: String,
    val score: Int,
    val tagEn: String,
    val tagTh: String,
    val comboLabel: String,
    val reasonEn: String,
    val reasonTh: String,
  )

  private val CURATED_SYNERGIES: Map<String, List<CuratedSynergyRule>> =
    mapOf(
      "yasuo" to
        listOf(
          CuratedSynergyRule("malphite", 99, "Instant Knockup", "งัดหมู่การันตี R", "Malphite R → Yasuo R", "Malphite's Unstoppable Force guarantees multi-target R for Yasuo from fog.", "อัลติ Malphite งัดลอยหมู่ทันที เปิดโอกาสให้ Yasuo ต่อ R เข้าแนวหลังแบบหลบไม่ได้"),
          CuratedSynergyRule("yone", 96, "Wind Brothers Chain", "พี่น้องสายลมต่อ CC", "Yone R/Q3 → Yasuo R", "Double AoE knockups + mixed crit/true burst melts front-to-back.", "งัดลอยต่อกันได้ 2 ต่อทั้ง Yone Q3/R และ Yasuo R ละลายทีมไฟต์ไวสุด"),
          CuratedSynergyRule("alistar", 95, "Frontline Knockup", "ชนงัด Q+W ต่อ R", "Alistar W-Q → Yasuo R", "Alistar W-Q engages reliably every 12s to feed Yasuo Ult resets.", "Alistar คอมโบ W-Q งัดเปิดได้บ่อยมาก ช่วยป้อนอัลติให้ Yasuo ทุกไฟต์"),
          CuratedSynergyRule("wukong", 95, "Double Cyclone", "หมุนงัดหมู่ 2 รอบ", "Wukong R → Yasuo R", "Wukong clone + Cyclone spins lift entire backlines for easy Ult chains.", "Wukong แยกร่างปั่น R ยกลอย 2 รอบให้ Yasuo เลือกต่อ R ได้ง่าย"),
          CuratedSynergyRule("nautilus", 93, "Point-Click Knockup", "ล็อก R งัดการันตี", "Nautilus R → Yasuo R", "Point-and-click Depth Charge removes all juking against carry targets.", "อัลติ Nautilus ล็อกเป้าวิ่งงัดแครี่แน่นอน ทำให้ Yasuo กด R ถึงตัวชัวร์"),
        ),
      "xayah" to
        listOf(
          CuratedSynergyRule("rakan", 99, "Lovers Duo Bonus", "คู่รักบัฟสกิลเฉพาะ", "Rakan R-W → Xayah W+E", "Shared recall, extended E dash range, and dual W attack-speed buffs in Dragon Lane.", "ได้บัฟพิเศษคู่รัก: Rakan พุ่ง E ไกลขึ้น, W Xayah บัฟสปีดให้ทั้งคู่ และวาร์ปกลับพร้อมกันได้"),
          CuratedSynergyRule("nautilus", 94, "Lineup Snare Setup", "ดึงหยุดให้วางขนนก", "Nautilus Q/R → Xayah Q-E", "Long CC locks targets directly inside Xayah's feather recall line.", "Nautilus ดึงแล้วจับขาอยู่กับที่ ทำให้ Xayah ปักขนนกแล้วกระชาก E รวบแม่น 100%"),
          CuratedSynergyRule("thresh", 93, "Lantern + Hook", "โคมไฟช่วยหนี + ดึง", "Thresh Q/E → Xayah Q-E", "Lantern saves Xayah between R cooldowns while Flay sets up 3-feather roots.", "โคมไฟ Thresh ช่วยดึง Xayah หนีช่วงไม่มีอัลติ และ E กวาดช่วยให้จับขาต่อได้ง่าย"),
          CuratedSynergyRule("braum", 92, "Wall + Feather Lockdown", "โล่ตั้งรับ + สตั๊น 2 ต่อ", "Xayah W → Braum P → E", "Fast W autos stack Braum Passive instantaneously to trap divers.", "สปีดตีจาก W ของ Xayah ปิดสแต็ก Passive Braum ได้ในพริบตาแล้วตาม E จับซ้ำ"),
        ),
      "rakan" to
        listOf(
          CuratedSynergyRule("xayah", 99, "Lovers Duo Bonus", "คู่รักบัฟสกิลเฉพาะ", "Rakan E-W → Xayah W+E", "Massive E range extension to Xayah plus shared W Attack Speed & recall.", "E พุ่งหา Xayah ได้ไกลขึ้นเกือบเท่าตัว พร้อมแชร์บัฟ W ตีไวและวาร์ปกลับบ้านคู่กัน"),
          CuratedSynergyRule("samira", 95, "All-In Dive Buddy", "พุ่งเปิดคู่สายโถม", "Rakan R-W → Samira E-R", "Rakan clusters enemies with R-W so Samira hits 5-man Inferno Trigger safely.", "Rakan ลากรวบศัตรูเป็นก้อนด้วย R-W ให้ Samira พุ่งเข้าไปปั่น R เก็บเรียบ"),
          CuratedSynergyRule("kaisa", 94, "Instant Plasma Dive", "ซ้อนสแต็กพลาสมาให้ R", "Rakan W → Kai'Sa R", "Rakan's W+Q adds Plasma stacks immediately so Kai'Sa Ults straight onto the carry.", "Rakan เปิด W ใส่แครี่เพิ่มสแต็กให้ Kai'Sa กดอัลติตามมาล้วงพร้อมกันได้ทันที"),
          CuratedSynergyRule("yasuo", 94, "W Knockup → Ult", "W งัดหมู่ต่อ Yasuo R", "Rakan R-W → Yasuo R", "Grand Entrance sets up grouped knockups for Yasuo Ult & Windwall cover.", "Rakan ใช้ R-W รวบงัดให้ Yasuo ต่ออัลติทันทีกลางวงไฟต์"),
        ),
      "lucian" to
        listOf(
          CuratedSynergyRule("nami", 98, "Iconic Electrocute Lane", "คู่หูบัฟน้ำเบิร์สโหด", "Nami E → Lucian E-AA-Q", "Nami Tidecaller's Blessing (E) procs instantly on Lucian's passive double-shot for burst & slow.", "Nami ใส่บัฟ E ให้ Lucian ยิงเบิ้ล 2 นัดกระตุกดาเมจ+สโลว์ในเสี้ยววินาที ชนะเลนขาด"),
          CuratedSynergyRule("braum", 95, "Instant Passive Stun", "ยิงเบิ้ลปิดสตั๊นทันที", "Braum Q → Lucian E-AA-Q-AA", "Lucian double-shots stack Braum's Concussive Blows faster than any ADC.", "ยิงเบิ้ล Passive ของ Lucian ปั่นสแต็กสตั๊น Braum ครบ 4 ชั้นเร็วที่สุดในเกม"),
          CuratedSynergyRule("lulu", 93, "Hyper Skirmisher", "เร่งสปีด-โล่โถมเลน", "Lulu W/E → Lucian E-R", "Lulu shields & speeds Lucian during Culling so he kites and melts cleanly.", "Lulu กางโล่และเร่งสปีดช่วยให้ Lucian พุ่งไล่ยิงและสาด R ได้เต็มแม็กซ์"),
          CuratedSynergyRule("thresh", 91, "Aggressive 2v2 Pick", "ดึงเปิด + โคมไฟ", "Thresh Q → Lucian E-Q-R", "Early hook catches let Lucian unleash full passive burst at level 2–3.", "Thresh เกี่ยวเปิดเลเวล 2–3 ป้อนให้ Lucian ยิงคอมโบเบิร์สเก็บคิลต้นเกม"),
        ),
      "samira" to
        listOf(
          CuratedSynergyRule("nautilus", 98, "Zero-Escape CC Chain", "ล็อก CC ให้ปั่นเกรด S", "Nautilus Q-R → Samira P-R", "Every Nautilus CC extends via Samira's knockup Passive, feeding free Style & Ult.", "CC ของ Nautilus ทุกสกิลเชื่อม Passive ยิงต่อของ Samira ทำให้ขึ้นเกรด S แบบไม่ต้องเสี่ยง"),
          CuratedSynergyRule("leona", 97, "Sunlight Dive Duo", "สายพุ่ง 2 ต่อปั่นอัลติ", "Leona E-Q-R → Samira E-R", "Leona tanks turret and chains 3 stuns while Samira dives in with Inferno Trigger.", "Leona ชนป้อมล็อกยาว 3 วินาที เปิดทางให้ Samira พุ่งเข้าไปหมุน R ฟรีๆ"),
          CuratedSynergyRule("alistar", 96, "Tower-Dive Tank", "งัดลอย+แทงค์ป้อมสบาย", "Alistar W-Q → Samira P-E-R", "Knockup triggers Samira Passive and Alistar's Ult soaks focus during R.", "งัด W-Q กระตุก Passive Samira ได้ทันที และ Alistar อัลติรับตีนในวงไฟต์ให้"),
          CuratedSynergyRule("rakan", 94, "Grouped Backline R", "รวบเป็นก้อนให้ R เต็มวง", "Rakan R-W → Samira E-R", "Rakan's fast Charm pulls carries tight together for maximum Samira Ult hits.", "Rakan ลากรวบแครี่ให้ยืนชิดกัน ช่วยให้ Samira ปั่น R โดนครบทุกคน"),
        ),
      "jinx" to
        listOf(
          CuratedSynergyRule("lulu", 98, "Hypercarry Peel & Polymorph", "ซัพพอร์ตปั้นไฮเปอร์แครี่", "Lulu R/W → Jinx W-Q", "Lulu Polymorph stops assassins while Wild Growth + Pix let Jinx trigger Get Excited!.", "Lulu เสกแอดซาซินเป็นกระต่าย + R ขยายร่าง ให้ Jinx ยืนสาดปืนใหญ่เก็บรีเซ็ตสบาย"),
          CuratedSynergyRule("thresh", 96, "Lantern Safety Net", "โคมไฟชุบชีวิตตัวไม่มีพุ่ง", "Thresh W/E → Jinx E-Q", "Lantern solves Jinx's lack of dashes, and Flay/Hook hold targets inside Flame Chompers.", "โคมไฟช่วยเติมช่องว่างที่ Jinx ไม่มีสกิลหนี และ Q/E ดึงศัตรูเข้ากับดัก E"),
          CuratedSynergyRule("braum", 94, "Shield Wall + AoE Rockets", "กำแพงโล่+ยิงจรวดหลังป้อม", "Braum E/R → Jinx Q-E", "Braum blocks burst projectiles and slows whole teams for Jinx's splash rockets.", "Braum กางโล่บังสกิลให้ Jinx ยืนยิงปืนใหญ่สาด Splash ใส่แนวหน้า-หลังพร้อมกัน"),
          CuratedSynergyRule("milio", 94, "Extreme Rocket Range", "เพิ่มระยะปืนใหญ่สุดขอบจอ", "Milio W/R → Jinx Q+AA", "Extra attack range + AoE cleanse let Jinx shred from off-screen safety.", "Milio เพิ่มระยะโจมตีให้ปืนใหญ่ Jinx ยิงไกลสุดจอ พร้อม R ล้าง CC ให้ทั้งทีม"),
        ),
      "miss_fortune" to
        listOf(
          CuratedSynergyRule("amumu", 98, "Curse + Bullet Time", "พันธนาการหมู่ป้อน Bullet Time", "Amumu R → MF E-R", "Amumu's huge AoE stun traps 4–5 enemies inside the entire Bullet Time cone.", "อัลติ Amumu มัดทั้งทีมให้อยู่เฉยๆ รับกระสุน Bullet Time ของ MF เต็มๆ 3 วินาที"),
          CuratedSynergyRule("leona", 96, "Solar Flare Lock", "R แสงอาทิตย์หยุดหมู่", "Leona R → MF E-R", "Long-range Solar Flare sets up instant E slow + R wave-melt.", "Leona ปา R สตั๊นระยะไกลเปิดให้ MF วาง E-R สาดกระสุนละลายจากแนวหลังทันที"),
          CuratedSynergyRule("jarvan_iv", 95, "Cataclysm Cage Combo", "ขังกรงดินสาดกระสุน", "J4 R → MF E-R", "Jarvan's Cataclysm traps dashless carries inside the exact width of Bullet Time.", "กรงอัลติของ Jarvan ขังศัตรูให้อยู่ในกรวยกระสุน R ของ MF พอดีเป๊ะ"),
          CuratedSynergyRule("seraphine", 94, "Encore + Double Slow", "สโลว์ต่อ R Charm เต็มหลอด", "MF E → Seraphine R → MF R", "MF's Make It Rain guarantees Seraphine E root, chaining Encore into Bullet Time.", "MF ปา E สโลว์ช่วยให้ Seraphine จับ+R เสน่ห์แม่น แล้วปิดด้วย Bullet Time"),
        ),
      "katarina" to
        listOf(
          CuratedSynergyRule("amumu", 97, "CC Absorb + Reset", "รับสกิลล็อก+มัดให้หมุน R", "Amumu R → Katarina E-W-Q-R", "Amumu forces enemy stuns on himself and locks the backline so Katarina spins undisturbed.", "Amumu ล่อสกิลสตั๊นและมัดทีมตรงข้ามให้นิ่ง ให้ Katarina โดดเข้าไปปั่น R เก็บรีเซ็ตสบาย"),
          CuratedSynergyRule("malphite", 95, "Engage Distraction", "ชนงัดเปิดให้โดดตามเก็บ", "Malphite R → Katarina E-R", "Malphite bursts squishies to reset threshold immediately for Katarina.", "Malphite อัลติตัดเลือดแครี่ให้ต่ำพอ ทำให้ Katarina โดด E ปิดคิลรีเซ็ตแรกได้ทันที"),
          CuratedSynergyRule("galio", 95, "Hero's Entrance Dive Cover", "กระโดด R กันดาเมจ+ยั่วยุ", "Katarina E-W → Galio R → Kat R", "Galio Ults onto Katarina mid-dive for magic shield + AoE Taunt.", "Galio กระโดด R ลงหัว Katarina กางโล่กันตายพร้อม Taunt ให้ Katarina ปั่นอัลติฟรี"),
          CuratedSynergyRule("yuumi", 93, "Speed + Heal Reset", "เกาะติดฮีล+เร่งสปีดรีเซ็ต", "Yuumi R/E → Katarina E-R", "Yuumi anchors onto Katarina with movespeed, heal, and root waves during resets.", "Yuumi เกาะหัวเร่งสปีด+ฮีล+ปล่อยคลื่นล็อก ทำให้ Katarina รำรีเซ็ตไม่ตายกลางวง"),
        ),
      "ori" to emptyList(),
    )

  internal fun curatedPartnersFor(
    champion: ChampionData,
    byId: Map<String, ChampionData>,
  ): List<TeamSynergyPartner> {
    val rules = CURATED_SYNERGIES[champion.id].orEmpty()
    if (rules.isNotEmpty()) {
      return rules.mapNotNull { rule ->
        val partner = byId[rule.partnerId] ?: return@mapNotNull null
        TeamSynergyPartner(
          champion = partner,
          synergyScore = rule.score,
          tagEn = rule.tagEn,
          tagTh = rule.tagTh,
          comboSequenceLabel = rule.comboLabel,
          reasonEn = rule.reasonEn,
          reasonTh = rule.reasonTh,
        )
      }
    }
    return emptyList()
  }

  fun getTeamSynergies(
    myChampion: ChampionData,
    allChampions: List<ChampionData>,
    limit: Int = 5,
  ): List<TeamSynergyPartner> = TeamSynergyEngine.getTeamSynergies(myChampion, allChampions, limit)

  fun getTeamSynergies(
    myChampion: ChampionData,
    myLane: Lane,
    allChampions: List<ChampionData>,
    limit: Int = 5,
  ): List<TeamSynergyPartner> = TeamSynergyEngine.getTeamSynergies(myChampion, allChampions, limit)
}
