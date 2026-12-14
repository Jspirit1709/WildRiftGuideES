package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.ItemCategory
import com.riftwise.app.data.model.ItemCounterTag
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.ThreatTag


internal object SmartItemAdapters {
  fun buildTier3BootEntry(
    recommendedBoots: ItemRecommendationEntry,
    itemMap: Map<String, ItemData>,
  ): ItemRecommendationEntry? =
    com.riftwise.app.data.model.tier3BootUpgradeId(recommendedBoots.item.id)?.let { t3Id ->
      itemMap[t3Id]?.let { t3Item ->
        ItemRecommendationEntry(
          item = t3Item,
          priorityLabelEn = "10:00+ Tier 3 Boot",
          priorityLabelTh = "อัปเกรดรองเท้า 10:00+",
          isAdapted = recommendedBoots.isAdapted,
          replacedStandardItemName = null,
          reasonEn =
            "Unlocks at 10:00+ (+1000g from ${recommendedBoots.item.nameEn}). Upgrades stats and adds ${t3Item.passiveNameEn}.",
          reasonTh =
            "ปลดล็อกนาทีที่ 10:00+ (อัปจาก ${recommendedBoots.item.nameTh} +1000g) เพิ่มค่าพลังและได้ความสามารถ ${t3Item.passiveNameTh}",
          targetThreatEn = recommendedBoots.targetThreatEn,
          targetThreatTh = recommendedBoots.targetThreatTh,
          buyTimingEn = "After 10:00 in-game (+1000g, typically after 2–3 Core items)",
          buyTimingTh = "หลังนาทีที่ 10:00+ ในเกม (+1000g มักอัปหลังครบ 2–3 ชิ้นหลัก)",
          tacticalBenefitEn = t3Item.passiveDescEn,
          tacticalBenefitTh = t3Item.passiveDescTh,
        )
      }
    }

  fun maybeAddAntiHeal(
    myChampion: ChampionData,
    myLane: Lane,
    enemies: List<ChampionData>,
    profile: EnemyTeamThreatProfile,
    itemMap: Map<String, ItemData>,
    isTankOrFrontline: Boolean,
    isApChampion: Boolean,
    isMarksman: Boolean,
    isSupportEnchanter: Boolean,
    counterInjections: MutableList<ItemRecommendationEntry>,
    alreadyChosenIds: MutableSet<String>,
  ) {
    if (profile.healingScore < 34) return
    val names = profile.healingThreats.joinToString(", ") { it.nameEn }
    val antiHealItem =
      when {
        isTankOrFrontline -> itemMap["thornmail"]
        isApChampion || isSupportEnchanter -> itemMap["morellonomicon"]
        isMarksman || myChampion.damageType == DamageType.TRUE -> itemMap["mortal_reminder"]
        else -> itemMap["chempunk_chainsword"]
      }
    if (antiHealItem != null && alreadyChosenIds.add(antiHealItem.id)) {
      val urgent =
        profile.healingScore >= 60 ||
          profile.healingThreats.any { it.id in enemies.filter { e -> myLane in e.lanes }.map { e -> e.id } }
      counterInjections.add(
        ItemRecommendationEntry(
          item = antiHealItem,
          priorityLabelEn = if (urgent) "Rush Counter" else "Situational Counter",
          priorityLabelTh = if (urgent) "ออกแก้ทางด่วน" else "ไอเทมแก้ทาง",
          isAdapted = true,
          replacedStandardItemName = null,
          reasonEn = "Enemy composition packs heavy sustain/healing ($names). Applying Grievous Wounds cuts their effective health drastically.",
          reasonTh = "ศัตรูมีการฮีลและดูดเลือดสูง ($names) การติดตัดฮีลจะลดความอึดและโอกาสพลิกไฟต์ของศัตรูลงอย่างมาก",
          targetThreatEn = "Healing Threat: $names",
          targetThreatTh = "แก้ทางตัวฮีล: $names",
          buyTimingEn = if (urgent) "Buy component after Boots / 1st Core" else "2nd or 3rd Full Item",
          buyTimingTh = if (urgent) "ขึ้นชิ้นส่วนตัดฮีลหลังรองเท้าหรือชิ้น 1" else "ออกเป็นชิ้นที่ 2-3",
          tacticalBenefitEn = "Reduces enemy healing by 40–60% in lane duels and Dragon skirmishes.",
          tacticalBenefitTh = "ลดพลังฮีลศัตรู 40–60% ทำให้ปิดคิลในเลนและทีมไฟต์ง่ายขึ้นมาก",
        )
      )
    }
  }

  fun selectAdaptiveBoots(
    myChamp: ChampionData,
    laneBootsId: String,
    profile: EnemyTeamThreatProfile,
    itemMap: Map<String, ItemData>,
  ): ItemRecommendationEntry {
    val defaultBoots = itemMap[laneBootsId] ?: itemMap[myChamp.defaultBootsId] ?: itemMap["plated_steelcaps"]!!
    val isTankOrFighter =
      ChampionRole.TANK in myChamp.roles || ChampionRole.FIGHTER in myChamp.roles

    val chosen: ItemData
    val reasonEn: String
    val reasonTh: String
    val targetEn: String
    val targetTh: String

    when {
      profile.ccScore >= 60 || (profile.apBurstScore >= 65 && isTankOrFighter) -> {
        chosen = itemMap["mercurys_treads"] ?: defaultBoots
        reasonEn = "Enemy team packs heavy Crowd Control and/or Magic Burst—Mercury's Treads grants +150 HP, +25 MR, and +30% Tenacity."
        reasonTh = "ฝั่งศัตรูมี CC ล็อกและดาเมจเวทสูง Mercury's Treads เพิ่ม +150 เลือด, +25 ต้านเวท และลดเวลาติด CC 30%"
        targetEn = (profile.ccThreats + profile.apThreats).distinctBy { it.id }.take(3).joinToString { it.nameEn }.ifBlank { "Heavy CC & AP" }
        targetTh = (profile.ccThreats + profile.apThreats).distinctBy { it.id }.take(3).joinToString { it.nameTh }.ifBlank { "CC และเวท" }
      }
      profile.adDpsScore >= 65 && (isTankOrFighter || profile.diveScore >= 35) -> {
        chosen = itemMap["plated_steelcaps"] ?: defaultBoots
        reasonEn = "Strong physical DPS & auto-attackers on enemy team—Plated Steelcaps grants +150 HP, +25 Armor, and cuts champion basic attacks by 10%."
        reasonTh = "ศัตรูเน้นการโจมตีปกติและดาเมจกายภาพสูง Plated Steelcaps เพิ่ม +150 เลือด, +25 เกราะ และลดดาเมจตีปกติจากแชมเปี้ยน 10%"
        targetEn = profile.adThreats.take(3).joinToString { it.nameEn }.ifBlank { "Heavy AD" }
        targetTh = profile.adThreats.take(3).joinToString { it.nameTh }.ifBlank { "AD หนัก" }
      }
      else -> {
        chosen = defaultBoots
        reasonEn = "Optimal offensive/tempo boots matching ${myChamp.nameEn}'s power curve."
        reasonTh = "รองเท้ามาตรฐานที่เข้ากับจังหวะทำดาเมจและการเดินเกมของ ${myChamp.nameTh}"
        targetEn = "Lane Tempo & Kit Synergy"
        targetTh = "เร่งสไปก์ตามชุดสกิล"
      }
    }

    return ItemRecommendationEntry(
      item = chosen,
      priorityLabelEn = if (chosen.id != defaultBoots.id) "Boots (Adapted)" else "Boots",
      priorityLabelTh = if (chosen.id != defaultBoots.id) "รองเท้า (ปรับแก้ทาง)" else "รองเท้าแนะนำ",
      isAdapted = chosen.id != defaultBoots.id,
      replacedStandardItemName = if (chosen.id != defaultBoots.id) defaultBoots.nameEn else null,
      reasonEn = reasonEn,
      reasonTh = reasonTh,
      targetThreatEn = targetEn,
      targetThreatTh = targetTh,
      buyTimingEn = "Complete Tier-2 Boots right after or before 1st Core",
      buyTimingTh = "อัปรองเท้าขั้น 2 ช่วงก่อนหรือหลังไอเทมชิ้นแรก",
      tacticalBenefitEn = chosen.passiveDescEn,
      tacticalBenefitTh = chosen.passiveDescTh,
    )
  }

  fun selectAdaptiveEnchant(
    myChamp: ChampionData,
    laneEnchantId: String,
    myLane: Lane,
    enemies: List<ChampionData>,
    profile: EnemyTeamThreatProfile,
    itemMap: Map<String, ItemData>,
  ): ItemRecommendationEntry {
    val defaultEnchant = itemMap[laneEnchantId] ?: itemMap[myChamp.defaultEnchantId] ?: itemMap["stasis_enchant"]!!
    val isSquishyCarry =
      ChampionRole.MARKSMAN in myChamp.roles ||
        ChampionRole.MAGE in myChamp.roles ||
        myChamp.tankinessRating <= 4

    val isEnchanterSupport =
      myLane == Lane.SUPPORT && ChampionRole.TANK !in myChamp.roles
    val hasPointClickBurst = enemies.any { it.id in listOf("zed", "evelynn", "syndra", "vi", "camille") }
    val hasCriticalLockdown =
      enemies.any { it.id in listOf("rammus", "leona", "nautilus", "thresh", "lux", "ahri") }

    val chosen: ItemData
    val reasonEn: String
    val reasonTh: String
    val targetEn: String
    val targetTh: String

    when {
      isSquishyCarry && hasPointClickBurst -> {
        chosen = itemMap["stasis_enchant"] ?: defaultEnchant
        reasonEn = "Zhonya's Stasis nullifies point-and-click assassin/burst ultimates (Zed (R), Syndra (R), Evelynn (R))."
        reasonTh = "Zhonya's (Stasis) กดเป็นอมตะ 2.5 วิ หลบอัลติล็อกเป้าสายเบิร์สอย่าง Zed, Syndra, Evelynn ได้ทันที"
        targetEn = enemies.filter { it.id in listOf("zed", "evelynn", "syndra", "vi", "camille") }.joinToString { it.nameEn }
        targetTh = enemies.filter { it.id in listOf("zed", "evelynn", "syndra", "vi", "camille") }.joinToString { it.nameTh }
      }
      isEnchanterSupport && profile.ccScore >= 55 && hasCriticalLockdown -> {
        chosen = itemMap["mikaels_blessing"] ?: itemMap["locket_enchant"] ?: defaultEnchant
        reasonEn = "Enemy team stacks lethal lockdown CC—Mikael's Blessing cleanses and heals your carry immediately."
        reasonTh = "ศัตรูมี CC จับตายหลายสกิล Mikael's Blessing ช่วยล้างสถานะและฮีลแครี่ให้รอดในทีมไฟต์"
        targetEn = profile.ccThreats.take(3).joinToString { it.nameEn }.ifBlank { "Hard CC" }
        targetTh = profile.ccThreats.take(3).joinToString { it.nameTh }.ifBlank { "CC หนัก" }
      }
      profile.ccScore >= 55 && hasCriticalLockdown && ChampionRole.TANK !in myChamp.roles -> {
        chosen = itemMap["quicksilver_enchant"] ?: defaultEnchant
        reasonEn = "Enemy team relies on lethal CC chains—Quicksilver Sash cleanses stuns/taunts immediately so you keep dealing DPS."
        reasonTh = "ศัตรูมี CC จับตายหลายสกิล Quicksilver Sash ล้างสตั๊น/ยั่วยุทันทีเพื่อไม่ให้โดนจับตาย"
        targetEn = profile.ccThreats.take(3).joinToString { it.nameEn }.ifBlank { "Hard CC" }
        targetTh = profile.ccThreats.take(3).joinToString { it.nameTh }.ifBlank { "CC หนัก" }
      }
      myChamp.id in listOf("darius", "sett", "rammus") && profile.diveScore == 0 -> {
        chosen = itemMap["glory_enchant"] ?: defaultEnchant
        reasonEn = "Shurelya's Battlesong closes the gap onto backline carries who want to kite you."
        reasonTh = "Shurelya's Battlesong เร่งความเร็วทีมเข้าประชิดตัวตีไกลที่พยายามไคท์หนี"
        targetEn = "Kiting Backline"
        targetTh = "ไล่จับตัวตีไกล"
      }
      else -> {
        chosen = defaultEnchant
        reasonEn = "Matches ${myChamp.nameEn}'s primary teamfight survivability or engage role."
        reasonTh = "เหมาะที่สุดกับบทบาทการเอาตัวรอดหรือเปิดไฟต์ของ ${myChamp.nameTh}"
        targetEn = "Teamfight Utility"
        targetTh = "จังหวะทีมไฟต์"
      }
    }

    return ItemRecommendationEntry(
      item = chosen,
      priorityLabelEn = if (chosen.id != defaultEnchant.id) "Active Item (Adapted)" else "Active Item",
      priorityLabelTh = if (chosen.id != defaultEnchant.id) "ไอเทมกดใช้ (ปรับแก้ทาง)" else "ไอเทมกดใช้แนะนำ",
      isAdapted = chosen.id != defaultEnchant.id,
      replacedStandardItemName = if (chosen.id != defaultEnchant.id) defaultEnchant.nameEn else null,
      reasonEn = reasonEn,
      reasonTh = reasonTh,
      targetThreatEn = targetEn,
      targetThreatTh = targetTh,
      buyTimingEn = "Dedicated Active Slot before 2nd Dragon / Teamfight phase",
      buyTimingTh = "ออกในช่อง Active ก่อนเข้าสู่ช่วงทีมไฟต์มังกรตัวที่ 2",
      tacticalBenefitEn = chosen.passiveDescEn,
      tacticalBenefitTh = chosen.passiveDescTh,
    )
  }

  private data class RuneSpellBundle(
    val keystone: RuneData?,
    val minors: List<RuneData>,
    val spells: List<SpellData>,
    val reasonEn: String,
    val reasonTh: String,
  )

  fun selectAdaptiveRunesAndSpells(
    myChamp: ChampionData,
    myLane: Lane,
    laneLoadout: com.riftwise.app.data.model.ResolvedLaneLoadout,
    profile: EnemyTeamThreatProfile,
    runeMap: Map<String, RuneData>,
    spellMap: Map<String, SpellData>,
  ): RuneSpellBundle {
    var keystone =
      runeMap[com.riftwise.app.data.model.resolveLegacyRuneId(laneLoadout.keystoneId)]
        ?: runeMap[com.riftwise.app.data.model.resolveLegacyRuneId(myChamp.defaultKeystoneId)]
    val minors =
      laneLoadout.minorRuneIds
        .mapNotNull { runeMap[com.riftwise.app.data.model.resolveLegacyRuneId(it)] }
        .toMutableList()
    val spells = laneLoadout.spellIds.mapNotNull { spellMap[it] }.toMutableList()
    val notesEn = mutableListOf<String>()
    val notesTh = mutableListOf<String>()
    if (!laneLoadout.isPrimaryOrListedLane || laneLoadout.lane != myChamp.lanes.firstOrNull()) {
      notesEn.add(laneLoadout.conditionNoteEn)
      notesTh.add(laneLoadout.conditionNoteTh)
    }

    val primaryTree = minors.firstOrNull()?.tree?.uppercase().orEmpty()

    fun applyAdaptiveMinor(rune: RuneData) {
      if (minors.any { it.id == rune.id } || minors.isEmpty()) return
      if (rune.tree.equals(primaryTree, ignoreCase = true) && minors.size >= 3) {
        val targetIdx =
          when (rune.slotType.uppercase()) {
            "MINOR_1" -> 0
            "MINOR_2" -> 1
            "MINOR_3" -> 2
            else -> 1
          }
        if (targetIdx < minors.size) minors[targetIdx] = rune
      } else if (minors.size >= 4) {
        minors[3] = rune
      } else {
        minors[minors.lastIndex] = rune
      }
    }

    // Adjust Keystone for tough poke lanes
    if (
      laneLoadout.keystoneId == "conqueror" &&
        profile.apBurstScore >= 70 &&
        myChamp.mobilityRating <= 5
    ) {
      runeMap["fleet_footwork"]?.let {
        keystone = it
        notesEn.add("Fleet Footwork helps sustain heavy enemy poke.")
        notesTh.add("เลือก Fleet Footwork เพื่อฮีลยืนเลนสู้สกิลตอด")
      }
    }

    // Adjust Minor Runes: Bone Plating vs Dive/Burst, Perseverance vs Heavy CC, Cut Down vs Tanks
    if (profile.diveScore >= 35 || profile.apBurstScore >= 60) {
      runeMap["bone_plating"]?.let { bp ->
        if (minors.none { it.id == "bone_plating" } && minors.isNotEmpty()) {
          applyAdaptiveMinor(bp)
          notesEn.add("Bone Plating reduces 3-hit assassin burst.")
          notesTh.add("ใส่ Bone Plating ลดเบิร์ส 3 ฮิตของตัวล้วง")
        }
      }
    }
    if (profile.ccScore >= 60) {
      runeMap["perseverance"]?.let { pers ->
        if (minors.none { it.id == "perseverance" } && minors.isNotEmpty()) {
          applyAdaptiveMinor(pers)
          notesEn.add("Perseverance adds Tenacity vs heavy CC.")
          notesTh.add("เสริม Perseverance เพิ่ม Tenacity ลดเวลาติด CC")
        }
      }
    }
    if (profile.tankinessScore >= 50 && myChamp.damageType != DamageType.AP) {
      runeMap["cut_down"]?.let { cd ->
        if (minors.none { it.id == "cut_down" } && minors.isNotEmpty()) {
          applyAdaptiveMinor(cd)
          notesEn.add("Cut Down deals bonus damage against high-HP tanks.")
          notesTh.add("เลือก Cut Down เพิ่มดาเมจใส่แชมเปี้ยนเลือดเยอะและแทงค์")
        }
      }
    }

    // Adjust Secondary Summoner Spell (keep Smite for Jungle!)
    if (myLane != Lane.JUNGLE && spells.size >= 2) {
      val secondary = spells[1].id
      if (profile.diveScore >= 35 && secondary in listOf("ignite", "heal") &&
        (ChampionRole.MARKSMAN in myChamp.roles || ChampionRole.SUPPORT in myChamp.roles || ChampionRole.MAGE in myChamp.roles)
      ) {
        spellMap["exhaust"]?.let { ex ->
          spells[1] = ex
          notesEn.add("Swapped to Exhaust to slash diver burst by 40%.")
          notesTh.add("เปลี่ยนเป็น Exhaust เพื่อลดดาเมจตัวล้วงลง 40%")
        }
      } else if (profile.healingScore >= 60 && secondary in listOf("barrier", "ghost")) {
        spellMap["ignite"]?.let { ign ->
          spells[1] = ign
          notesEn.add("Swapped to Ignite for extra Grievous Wounds anti-heal.")
          notesTh.add("เปลี่ยนเป็น Ignite เพื่อช่วยตัดฮีลศัตรูในจังหวะปะทะ")
        }
      }
    }

    val finalReasonEn =
      notesEn.joinToString(" ").ifBlank {
        "Standard ${myChamp.nameEn} rune & spell setup fits this matchup cleanly."
      }
    val finalReasonTh =
      notesTh.joinToString(" ").ifBlank {
        "รูนและ Spell มาตรฐานของ ${myChamp.nameTh} เหมาะสมกับไฟต์นี้อยู่แล้ว"
      }

    return RuneSpellBundle(keystone, minors.distinctBy { it.id }, spells, finalReasonEn, finalReasonTh)
  }
}
}
