package com.riftwise.app.domain

import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.ThreatTag

internal object TeamSynergyEngine {
  fun getTeamSynergies(
    champion: ChampionData,
    allChampions: List<ChampionData>,
    limit: Int = 5,
  ): List<TeamSynergyPartner> {
    if (allChampions.isEmpty()) return emptyList()
    val byId = allChampions.associateBy { it.id }

    val curated = ChampionComboSynergyEngine.curatedPartnersFor(champion, byId)
    val curatedIds = curated.map { it.champion.id }.toSet()

    val myPrimaryLane = champion.lanes.firstOrNull()
    val isAdc = ChampionRole.MARKSMAN in champion.roles || myPrimaryLane == Lane.DRAGON
    val isSupport = ChampionRole.SUPPORT in champion.roles || myPrimaryLane == Lane.SUPPORT
    val isEngageTank =
      (ChampionRole.TANK in champion.roles || champion.tankinessRating >= 7) && champion.ccRating >= 7
    val isAssassin = ChampionRole.ASSASSIN in champion.roles
    val isMage = ChampionRole.MAGE in champion.roles

    val dynamicCandidates =
      allChampions
        .asSequence()
        .filter { it.id != champion.id && it.id !in curatedIds }
        .mapNotNull { cand ->
          val candPrimaryLane = cand.lanes.firstOrNull()
          // Prefer distinct roles / non-overlapping main lane unless Jungler/Support flex
          if (candPrimaryLane == myPrimaryLane && candPrimaryLane != Lane.JUNGLE) {
            return@mapNotNull null
          }

          var score = 70
          var tagEn = "Balanced Comp"
          var tagTh = "Composición equilibrada"
          var seqLabel = "${cand.nameEn} CC → ${champion.nameEn} Burst"
          var reasonEn = ""
          var reasonTh = ""

          val candIsTankCc = (ChampionRole.TANK in cand.roles || cand.tankinessRating >= 7) && cand.ccRating >= 7
          val candIsEnchanter =
            ChampionRole.SUPPORT in cand.roles && cand.ccRating <= 6 && cand.tankinessRating <= 6
          val candIsAdc = ChampionRole.MARKSMAN in cand.roles
          val candIsDive = ChampionRole.ASSASSIN in cand.roles || (ChampionRole.FIGHTER in cand.roles && cand.mobilityRating >= 7)

          // Damage split bonus (AD + AP)
          if (champion.damageType != cand.damageType &&
            champion.damageType != DamageType.HYBRID &&
            cand.damageType != DamageType.HYBRID
          ) {
            score += 6
          }

          when {
            isAdc && (cand.id in listOf("lulu", "nami", "thresh", "nautilus", "leona", "braum", "milio", "yuumi", "rakan")) -> {
              score += 18
              if (cand.ccRating >= 7) {
                tagEn = "CC Peel & Setup"
                tagTh = "Tank con CC para fijar objetivos"
                seqLabel = "${cand.nameEn} CC → ${champion.nameEn} DPS"
                reasonEn = "${cand.nameEn} absorbs frontline threat and locks targets in place so ${champion.nameEn} deals safe sustained DPS."
                reasonTh = "${cand.nameTh} absorbe la amenaza del frente y fija los objetivos para que ${champion.nameTh} inflija DPS sostenido con seguridad."
              } else {
                tagEn = "Enchanter Peel & Buff"
                tagTh = "ซัพพอร์ตบัฟ+กันล้วง"
                seqLabel = "${cand.nameEn} Shield/Buff → ${champion.nameEn}"
                reasonEn = "${cand.nameEn} boosts attack speed/shields and disengages assassins trying to dive ${champion.nameEn}."
                reasonTh = "${cand.nameTh} ช่วยเสริมโล่ เร่งความเร็ว และปัดตัวล้วงให้ ${champion.nameTh} รอดพ้นทีมไฟต์"
              }
            }
            isAdc && candIsTankCc -> {
              score += 14
              tagEn = "Frontline Lock"
              tagTh = "แนวหน้าเปิด+กันให้"
              seqLabel = "${cand.nameEn} Engage → ${champion.nameEn}"
              reasonEn = "Strong frontline CC absorbs engage cooldowns while ${champion.nameEn} melts enemies front-to-back."
              reasonTh = "${cand.nameTh} ดึงความสนใจและจับล็อกแนวหน้า ให้ ${champion.nameTh} ละลายทีละตัว"
            }
            isSupport && candIsAdc -> {
              score += 15
              tagEn = "Dragon Lane Partner"
              tagTh = "คู่เลนดราก้อนเข้าขา"
              seqLabel = "${champion.nameEn} Setup → ${cand.nameEn} DPS"
              reasonEn = "${champion.nameEn}'s utility/CC directly covers ${cand.nameEn}'s positioning and amplifies 2v2 lane kills."
              reasonTh = "สกิลของ ${champion.nameTh} ช่วยปิดจุดอ่อนการยืนตำแหน่งและเร่งดาเมจ 2v2 คู่กับ ${cand.nameTh} ในเลนมังกร"
            }
            (isAssassin || isMage) && candIsTankCc -> {
              score += 16
              tagEn = "Wombo CC Setup"
              tagTh = "เปิดไฟต์ป้อนเบิร์ส"
              seqLabel = "${cand.nameEn} R/CC → ${champion.nameEn} Full Combo"
              reasonEn = "${cand.nameEn}'s crowd control eats enemy QSS/Stasis and holds carries inside ${champion.nameEn}'s full combo."
              reasonTh = "CC ของ ${cand.nameTh} บังคับให้อีกฝั่งเสีย QSS/Stasis ก่อน แล้วเปิดช่องให้ ${champion.nameTh} ยัดคอมโบเต็มชุด"
            }
            isEngageTank && (cand.burstRating >= 8 || cand.dpsRating >= 8) -> {
              score += 16
              tagEn = "AoE Follow-Up Carry"
              tagTh = "ตัวดาเมจตามไฟต์สุดแรง"
              seqLabel = "${champion.nameEn} Engage → ${cand.nameEn} R"
              reasonEn = "Your CC engage groups enemies tightly so ${champion.nameEn} lands massive AoE damage before targets recover."
              reasonTh = "จังหวะเปิด CC ของ ${champion.nameTh} ช่วยรวบศัตรูเป็นก้อนให้ ${champion.nameTh} ตามซ้ำปิดไฟต์ทันที"
            }
            isAssassin && (cand.id in listOf("shen", "galio", "tf", "yuumi", "ori", "orianna", "lulu")) -> {
              score += 17
              tagEn = "Global Dive Cover"
              tagTh = "อัลติซ้อนจังหวะล้วง"
              seqLabel = "${champion.nameEn} Dive → ${cand.nameEn} R"
              reasonEn = "${cand.nameEn} shields and follows ${champion.nameEn}'s deep backline dive for unstoppable 2-man assassinations."
              reasonTh = "${cand.nameTh} ซ้อนโล่หรือกระโดดอัลติตามจังหวะพุ่งล้วงของ ${champion.nameTh} ปิดแครี่แบบ 2v1 ไร้ทางรอด"
            }
            cand.id == "yasuo" && champion.ccRating >= 7 -> {
              score += 18
              tagEn = "Knockup Ult Chain"
              tagTh = "งัดลอยเชื่อม Yasuo R"
              seqLabel = "${champion.nameEn} CC → Yasuo R"
              reasonEn = "${champion.nameEn}'s airborne/CC opens Last Breath instantly for double backline pressure."
              reasonTh = "สกิลงัดหรือเปิดของ ${champion.nameTh} ช่วยป้อนอัลติ Last Breath ให้ Yasuo ต่อคอมโบได้ทันที"
            }
            isMage && cand.ccRating >= 7 && cand.id in listOf("jarvan_iv", "amumu", "sejuani", "maokai", "vi", "maokai") -> {
              score += 15
              tagEn = "Lockdown Burst Chain"
              tagTh = "ล็อกเป้าต่อเบิร์สเวท"
              seqLabel = "${cand.nameEn} Lock → ${champion.nameEn} Combo"
              reasonEn = "Guaranteed Jungle/Frontline CC ensures ${champion.nameEn}'s skillshots hit cleanly."
              reasonTh = "ตัวเปิดอย่าง ${cand.nameTh} ช่วยหยุดศัตรูให้นิ่ง ทำให้สกิลช็อตของ ${champion.nameTh} ยัดโดน 100%"
            }
            isSupport && candIsDive && cand.burstRating >= 7 -> {
              score += 13
              tagEn = "Skirmish Roam Duo"
              tagTh = "เดินแก๊งโรมคู่ป่า/มิด"
              seqLabel = "${champion.nameEn} + ${cand.nameEn} Roam"
              reasonEn = "Strong river/objective skirmish duo; roam mid or jungle together on timing."
              reasonTh = "เดินแก๊งแม่น้ำและคุมมังกรคู่กับ ${cand.nameTh} ได้ดุดัน ปิดเกมเร็วได้ตั้งแต่ต้นเกม"
            }
            else -> {
              if (cand.ccRating >= 7 && champion.burstRating >= 7) {
                score += 8
                tagEn = "CC + Burst Pairing"
                tagTh = "คอมโบ CC + เบิร์ส"
                seqLabel = "${cand.nameEn} CC → ${champion.nameEn}"
                reasonEn = "${cand.nameEn} provides reliable setup to convert ${champion.nameEn}'s burst reliably."
                reasonTh = "${cand.nameTh} ช่วยเปิดจังหวะ CC ให้ ${champion.nameTh} ปิดคิลในทีมไฟต์ง่ายขึ้น"
              } else {
                return@mapNotNull null
              }
            }
          }

          // Bonus for strong meta tier synergy
          score += when (cand.tierRank.sortOrder) {
            0 -> 4
            1 -> 2
            else -> 0
          }
          val boundedScore = score.coerceIn(72, 97)
          TeamSynergyPartner(
            champion = cand,
            synergyScore = boundedScore,
            tagEn = tagEn,
            tagTh = tagTh,
            comboSequenceLabel = seqLabel,
            reasonEn = reasonEn,
            reasonTh = reasonTh,
          )
        }
        .sortedWith(
          compareByDescending<TeamSynergyPartner> { it.synergyScore }
            .thenBy { it.champion.tierRank.sortOrder }
        )
        .toList()

    val combined = (curated + dynamicCandidates).distinctBy { it.champion.id }.take(limit)
    if (combined.size >= 3) return combined

    // Safety fallback if pool is small (e.g. partial unit test list)
    val fallback =
      allChampions
        .filter { it.id != champion.id && it.id !in combined.map { c -> c.champion.id } }
        .sortedBy { it.tierRank.sortOrder }
        .take(limit - combined.size)
        .map { cand ->
          val dmgBalance =
            if (champion.damageType != cand.damageType) 86 else 80
          TeamSynergyPartner(
            champion = cand,
            synergyScore = dmgBalance.roundToIntOrZero(),
            tagEn = "Team Balance",
            tagTh = "เสริมสมดุลทีม",
            comboSequenceLabel = "${champion.nameEn} + ${cand.nameEn}",
            reasonEn = "Complements ${champion.nameEn}'s ${champion.damageType.labelEn} output in skirmishes and objective fights.",
            reasonTh = "ช่วยเสริมจังหวะทีมไฟต์และสมดุลดาเมจคู่กับ ${champion.nameTh} ในช่วงชิงมังกร-บารอน",
          )
        }
    return combined + fallback
  }

  private fun Int.roundToIntOrZero(): Int = this
}
