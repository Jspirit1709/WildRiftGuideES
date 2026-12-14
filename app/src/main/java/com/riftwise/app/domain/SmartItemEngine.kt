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


class SmartItemEngine {
  fun buildRecommendation(
    myChampion: ChampionData,
    myLane: Lane,
    enemies: List<ChampionData>,
    matchups: List<EnemyMatchupAnalysis>,
    profile: EnemyTeamThreatProfile,
    allItems: List<ItemData>,
    allRunes: List<RuneData>,
    allSpells: List<SpellData>,
  ): SmartBuildRecommendation {
    val itemMap = allItems.associateBy { it.id }
    val runeMap = allRunes.associateBy { it.id }
    val spellMap = allSpells.associateBy { it.id }

    val laneLoadout = myChampion.resolveForLane(myLane)
    val starterItem = itemMap[laneLoadout.starterItemId] ?: itemMap[myChampion.starterItemId]
    val standardCore = laneLoadout.coreItemIds.mapNotNull { itemMap[it] }
    val isTankOrFrontline =
      ChampionRole.TANK in myChampion.roles && myChampion.damageType != DamageType.AD
    val isApChampion = myChampion.damageType == DamageType.AP && !isTankOrFrontline
    val isMarksman = ChampionRole.MARKSMAN in myChampion.roles
    val isSupportEnchanter =
      myLane == Lane.SUPPORT && ChampionRole.TANK !in myChampion.roles

    // 1. Evaluate Boots adaptation (Tier 2 + 10:00+ Tier 3 Upgrade)
    val recommendedBoots =
      SmartItemAdapters.selectAdaptiveBoots(myChampion, laneLoadout.bootsId, profile, itemMap)
    val recommendedTier3Boots =
      SmartItemAdapters.buildTier3BootEntry(recommendedBoots, itemMap)

    // 2. Evaluate Enchantment adaptation
    val recommendedEnchant =
      SmartItemAdapters.selectAdaptiveEnchant(myChampion, laneLoadout.enchantId, myLane, enemies, profile, itemMap)

    // 3. Evaluate Situational Counter Injections (multi-threat aware!)
    val counterInjections = mutableListOf<ItemRecommendationEntry>()
    val alreadyChosenIds = mutableSetOf<String>()

    // Anti-Heal Rule
    SmartItemAdapters.maybeAddAntiHeal(
      myChampion = myChampion,
      myLane = myLane,
      enemies = enemies,
      profile = profile,
      itemMap = itemMap,
      isTankOrFrontline = isTankOrFrontline,
      isApChampion = isApChampion,
      isMarksman = isMarksman,
      isSupportEnchanter = isSupportEnchanter,
      counterInjections = counterInjections,
      alreadyChosenIds = alreadyChosenIds,
    )

    // High-HP Tank / Armor-Stacking Rule
    if (profile.tankinessScore >= 40) {
      val names = profile.tankThreats.joinToString(", ") { it.nameEn }
      val antiTankItem =
        when {
          isApChampion -> itemMap["liandrys_torment"] ?: itemMap["riftmaker"] ?: itemMap["oceanids_trident"]
          isMarksman -> itemMap["terminus"] ?: itemMap["botrk"] ?: itemMap["mortal_reminder"]
          isTankOrFrontline -> null
          myChampion.damageType == DamageType.AD ->
            itemMap["divine_sunderer"] ?: itemMap["black_cleaver"] ?: itemMap["sundered_sky"] ?: itemMap["seryldas_grudge"]
          else -> itemMap["riftmaker"]
        }
      if (antiTankItem != null && alreadyChosenIds.add(antiTankItem.id)) {
        counterInjections.add(
          ItemRecommendationEntry(
            item = antiTankItem,
            priorityLabelEn = "Anti-Tank Core",
            priorityLabelTh = "เจาะเกราะ/ละลายแทงค์",
            isAdapted = antiTankItem.id !in laneLoadout.coreItemIds,
            replacedStandardItemName = null,
            reasonEn = "Enemy frontline ($names) stacks high HP and resistances. Percentage-HP or penetration prevents your damage from stalling.",
            reasonTh = "แนวหน้าศัตรู ($names) เลือดและเกราะหนา ต้องใช้ดาเมจ % เลือดหรือเจาะเกราะเพื่อไม่ให้ดาเมจตันกลางเกม",
            targetThreatEn = "Tank Frontline: $names",
            targetThreatTh = "ละลายแทงค์: $names",
            buyTimingEn = "2nd or 3rd Item before major Dragon/Baron fights",
            buyTimingTh = "ออกเป็นชิ้นที่ 2-3 ก่อนไฟต์ชิงมังกร/บารอนใหญ่",
            tacticalBenefitEn = "Breaks through Heartsteel/Amaranth stacking so you win front-to-back fights.",
            tacticalBenefitTh = "เจาะทะลุ Heartsteel และ Amaranth ช่วยให้ทีมชนะไฟต์ปะทะตรงหน้า",
          )
        )
      }
    }

    // High AP Burst Rule
    if (profile.apBurstScore >= 45) {
      val names = profile.apThreats.joinToString(", ") { it.nameEn }
      val antiApItem =
        when {
          isTankOrFrontline ->
            if (profile.apBurstScore >= 60) {
              itemMap["kaenic_rookern"] ?: itemMap["force_of_nature"] ?: itemMap["amaranths_twinguard"]
            } else {
              itemMap["force_of_nature"] ?: itemMap["kaenic_rookern"] ?: itemMap["abyssal_mask"]
            }
          isApChampion || isSupportEnchanter -> itemMap["banshees_veil"]
          isMarksman -> itemMap["wits_end"] ?: itemMap["maw_of_malmortius"]
          else -> itemMap["maw_of_malmortius"]
        }
      if (antiApItem != null && alreadyChosenIds.add(antiApItem.id)) {
        counterInjections.add(
          ItemRecommendationEntry(
            item = antiApItem,
            priorityLabelEn = "Anti-AP Defense",
            priorityLabelTh = "กันเบิร์สเวท",
            isAdapted = antiApItem.id !in laneLoadout.coreItemIds,
            replacedStandardItemName = null,
            reasonEn = "High enemy AP burst ($names) threatens one-shot combos without Magic Resist or spell-shield protection.",
            reasonTh = "ฝั่งศัตรูมีเบิร์สเวทแรง ($names) เสี่ยงโดนคอมโบชุดเดียวหายหากไม่มีต้านเวทหรือโล่กันสกิล",
            targetThreatEn = "AP Burst: $names",
            targetThreatTh = "กันเบิร์สเวท: $names",
            buyTimingEn = "2nd or 3rd Item as AP carries hit 2-item spike",
            buyTimingTh = "ออกช่วงชิ้นที่ 2-3 เมื่อเมจศัตรูเริ่มมีดาเมจ",
            tacticalBenefitEn = "Absorbs magic burst and preserves uptime to counter-attack.",
            tacticalBenefitTh = "รอดจากชุดเบิร์สเวทและมีโอกาสรอดกลับมาทำดาเมจต่อ",
          )
        )
      }
    }

    // High AD / Crit / Attack Speed Rule
    if (profile.adDpsScore >= 55 || profile.critScore >= 38 || profile.attackSpeedScore >= 60) {
      val names =
        (profile.critThreats + profile.attackSpeedThreats + profile.adThreats)
          .distinctBy { it.id }
          .take(3)
          .joinToString(", ") { it.nameEn }
      val antiAdItem =
        when {
          isTankOrFrontline && profile.critScore >= 38 -> itemMap["randuins_omen"]
          isTankOrFrontline && profile.attackSpeedScore >= 32 -> itemMap["frozen_heart"]
          isTankOrFrontline -> itemMap["thornmail"]
          isMarksman -> itemMap["guardian_angel"]
          !isApChampion -> itemMap["deaths_dance"]
          else -> itemMap["stasis_enchant"] ?: itemMap["banshees_veil"]
        }
      if (antiAdItem != null && alreadyChosenIds.add(antiAdItem.id)) {
        counterInjections.add(
          ItemRecommendationEntry(
            item = antiAdItem,
            priorityLabelEn = "Anti-AD / AS",
            priorityLabelTh = "กัน AD / ตีไว / คริ",
            isAdapted = antiAdItem.id !in laneLoadout.coreItemIds,
            replacedStandardItemName = null,
            reasonEn = "Enemy physical DPS/Crit/AS ($names) will shred unarmored targets in sustained fights.",
            reasonTh = "ศัตรูมีดาเมจกายภาพ/ตีไว/คริสูง ($names) ต้องลดความเร็วโจมตีหรือหน่วงดาเมจกายภาพ",
            targetThreatEn = "Physical DPS: $names",
            targetThreatTh = "แก้ทางกายภาพ/คริ: $names",
            buyTimingEn = "3rd or 4th Item before late-game teamfights",
            buyTimingTh = "ออกเป็นชิ้นที่ 3-4 ก่อนเข้าสู่ทีมไฟต์ท้ายเกม",
            tacticalBenefitEn = "Cuts enemy DPS output and prevents instant physical resets.",
            tacticalBenefitTh = "ลดดาเมจต่อเนื่องของแครี่และไฟต์เตอร์ฝั่งศัตรูอย่างชัดเจน",
          )
        )
      }
    }

    // Merge Standard Core + Counter Injections into a crisp 4-item Full Core + Boots + Enchant
    val adaptedCoreList = mutableListOf<ItemData>()
    val entries = mutableListOf<ItemRecommendationEntry>()

    // Choose 1st Rush item: either an urgent lane counter (like Divine Sunderer vs Mundo/Malphite or Frozen Heart vs full AD) or standard core[0]
    val firstStandard = standardCore.firstOrNull()
    val urgentFirst =
      counterInjections.firstOrNull {
        it.item.category == ItemCategory.CORE ||
          (isTankOrFrontline && it.item.id in listOf("frozen_heart", "thornmail", "kaenic_rookern", "force_of_nature"))
      }

    val rushItem =
      if (urgentFirst != null && urgentFirst.item.id != firstStandard?.id) {
        urgentFirst.item
      } else {
        firstStandard ?: counterInjections.firstOrNull()?.item ?: allItems.first()
      }

    val rushIsAdapted = rushItem.id != firstStandard?.id
    val rushEntry =
      if (rushIsAdapted && urgentFirst != null) {
        urgentFirst.copy(
          priorityLabelEn = "Buy 1st (Adapted)",
          priorityLabelTh = "ออกชิ้นแรก (ปรับแก้ทาง)",
          replacedStandardItemName = firstStandard?.nameEn,
          buyTimingEn = "First Full Item (Minute 3–6)",
          buyTimingTh = "ออกเป็นไอเทมใหญ่ชิ้นแรก (นาที 3–6)",
        )
      } else {
        ItemRecommendationEntry(
          item = rushItem,
          priorityLabelEn = "Buy 1st (Power Spike)",
          priorityLabelTh = "ออกชิ้นแรก (Core Spike)",
          isAdapted = false,
          replacedStandardItemName = null,
          reasonEn = "${rushItem.nameEn} unlocks ${myChampion.nameEn}'s primary laning and skirmish spike.",
          reasonTh = "${rushItem.nameTh} คือแกนหลักที่ปลดล็อกเพาเวอร์สไปก์ช่วงต้น-กลางเกมของ ${myChampion.nameTh}",
          targetThreatEn = "General Lane & Mid-Game Tempo",
          targetThreatTh = "คุมจังหวะเลนและกลางเกม",
          buyTimingEn = "First Full Item (Minute 3–6)",
          buyTimingTh = "ออกเป็นไอเทมใหญ่ชิ้นแรก (นาที 3–6)",
          tacticalBenefitEn = rushItem.passiveDescEn,
          tacticalBenefitTh = rushItem.passiveDescTh,
        )
      }

    adaptedCoreList.add(rushItem)
    entries.add(rushEntry)

    // Add Boots right after or alongside 1st item
    entries.add(recommendedBoots)

    // Fill slots 2, 3, 4 by prioritizing counterInjections (not yet added) then remaining standardCore
    val remainingCounters = counterInjections.filter { it.item.id != rushItem.id }
    val remainingStandard = standardCore.filter { it.id != rushItem.id }

    var slotNum = 2
    remainingStandard.take(1).forEach { stdItem ->
      if (adaptedCoreList.none { it.id == stdItem.id }) {
        adaptedCoreList.add(stdItem)
        entries.add(
          ItemRecommendationEntry(
            item = stdItem,
            priorityLabelEn = "Core #$slotNum",
            priorityLabelTh = "ไอเทมหลัก #$slotNum",
            isAdapted = false,
            replacedStandardItemName = null,
            reasonEn = "Synergizes directly with ${myChampion.nameEn}'s kit and 1st item spike.",
            reasonTh = "เสริมคอมโบสกิลและพลังต่อเนื่องจากไอเทมชิ้นแรกของ ${myChampion.nameTh}",
            targetThreatEn = "Core Kit Synergy",
            targetThreatTh = "เสริมพลังหลักของแชมเปี้ยน",
            buyTimingEn = "2nd Full Item (Minute 7–10)",
            buyTimingTh = "ไอเทมชิ้นที่ 2 (นาที 7–10)",
            tacticalBenefitEn = stdItem.passiveDescEn,
            tacticalBenefitTh = stdItem.passiveDescTh,
          )
        )
        slotNum++
      }
    }

    // Add Enchantment timing
    entries.add(recommendedEnchant)

    // Inject adapted counter items
    remainingCounters.forEach { counterEntry ->
      if (adaptedCoreList.size < 4 && adaptedCoreList.none { it.id == counterEntry.item.id }) {
        val replaced = remainingStandard.getOrNull(slotNum - 1)
        adaptedCoreList.add(counterEntry.item)
        entries.add(
          counterEntry.copy(
            priorityLabelEn = "Adapted #$slotNum",
            priorityLabelTh = "ปรับแก้ทาง #$slotNum",
            replacedStandardItemName = replaced?.nameEn,
          )
        )
        slotNum++
      }
    }

    // Fill remaining up to 4 core/situational items from standardCore
    remainingStandard.forEach { stdItem ->
      if (adaptedCoreList.size < 4 && adaptedCoreList.none { it.id == stdItem.id }) {
        adaptedCoreList.add(stdItem)
        entries.add(
          ItemRecommendationEntry(
            item = stdItem,
            priorityLabelEn = "Core #$slotNum",
            priorityLabelTh = "ไอเทมหลัก #$slotNum",
            isAdapted = false,
            replacedStandardItemName = null,
            reasonEn = "Completes your late-game scaling profile.",
            reasonTh = "เติมเต็มพลังช่วงกลาง-ท้ายเกมตามจุดเด่นของแชมเปี้ยน",
            targetThreatEn = "Late-Game Scaling",
            targetThreatTh = "เสริมพลังท้ายเกม",
            buyTimingEn = "Late-Game Slot #$slotNum",
            buyTimingTh = "ช่วงท้ายเกม (ชิ้นที่ $slotNum)",
            tacticalBenefitEn = stdItem.passiveDescEn,
            tacticalBenefitTh = stdItem.passiveDescTh,
          )
        )
        slotNum++
      }
    }

    recommendedTier3Boots?.let { entries.add(it) }

    val swappedIn = adaptedCoreList.filter { item -> standardCore.none { it.id == item.id } }
    val swappedOut = standardCore.filter { item -> adaptedCoreList.none { it.id == item.id } }

    val headlineEn =
      if (swappedIn.isEmpty()) {
        "Standard build remains optimal — focus on ${recommendedBoots.item.nameEn} + ${recommendedEnchant.item.nameEn} timing."
      } else {
        "Swapped in ${swappedIn.joinToString { it.nameEn }} to counter enemy threats."
      }
    val headlineTh =
      if (swappedIn.isEmpty()) {
        "บิลด์มาตรฐานเหมาะสมแล้ว เน้นปรับรองเท้าเป็น ${recommendedBoots.item.nameTh} และ ${recommendedEnchant.item.nameTh}"
      } else {
        "ปรับเพิ่ม ${swappedIn.joinToString { it.nameTh }} จากบิลด์มาตรฐานเพื่อแก้ทางภัยคุกคามศัตรู"
      }

    // 4. Adaptive Runes & Summoner Spells
    val (keystone, minors, spells, runeReasonEn, runeReasonTh) =
      SmartItemAdapters.selectAdaptiveRunesAndSpells(myChampion, myLane, laneLoadout, profile, runeMap, spellMap)

    // 5. Early / Mid / Late Game Plan tailored to enemies
    val topThreat = matchups.firstOrNull()?.enemy
    val earlyExtraEn =
      if (enemies.any { it.earlyPower >= 9 }) {
        " Respect early spikes from ${enemies.filter { it.earlyPower >= 9 }.joinToString { it.nameEn }} before level 5."
      } else ""
    val earlyExtraTh =
      if (enemies.any { it.earlyPower >= 9 }) {
        " ระวังแรงกดดันต้นเกมจาก ${enemies.filter { it.earlyPower >= 9 }.joinToString { it.nameTh }} ช่วงเลเวล 1–5"
      } else ""

    val midExtraEn =
      if (profile.healingScore >= 34) {
        " Prioritize Anti-Heal before contesting 2nd Dragon."
      } else if (profile.diveScore >= 35) {
        " Group around vision and complete ${recommendedEnchant.item.nameEn} before mid-game skirmishes."
      } else ""
    val midExtraTh =
      if (profile.healingScore >= 34) {
        " รีบทำไอเทมตัดฮีลให้พร้อมก่อนไฟต์มังกรตัวที่ 2"
      } else if (profile.diveScore >= 35) {
        " เกาะกลุ่มคุมวิชั่นและขึ้น ${recommendedEnchant.item.nameTh} ก่อนไฟต์กลางเกม"
      } else ""

    val lateExtraEn =
      if (topThreat != null) {
        " Track #1 threat ${topThreat.nameEn}'s cooldowns before committing."
      } else ""
    val lateExtraTh =
      if (topThreat != null) {
        " จับตาคูลดาวน์ของ ${topThreat.nameTh} (ภัยคุกคามอันดับ 1) ก่อนตัดสินใจเปิดไฟต์"
      } else ""

    return SmartBuildRecommendation(
      starterItem = starterItem,
      firstRushRecommendation = rushEntry,
      prioritizedItems = entries,
      recommendedBoots = recommendedBoots,
      recommendedTier3Boots = recommendedTier3Boots,
      recommendedEnchant = recommendedEnchant,
      buildDiff =
        BuildDiffSummary(
          standardCoreItems = standardCore,
          adaptedCoreItems = adaptedCoreList,
          swappedInItems = swappedIn,
          swappedOutItems = swappedOut,
          adaptationHeadlineEn = headlineEn,
          adaptationHeadlineTh = headlineTh,
        ),
      keystone = keystone,
      minorRunes = minors,
      spells = spells,
      runeSpellReasonEn = runeReasonEn,
      runeSpellReasonTh = runeReasonTh,
      earlyGamePlanEn = myChampion.earlyPlanEn + earlyExtraEn,
      earlyGamePlanTh = myChampion.earlyPlanTh + earlyExtraTh,
      midGamePlanEn = myChampion.midPlanEn + midExtraEn,
      midGamePlanTh = myChampion.midPlanTh + midExtraTh,
      lateGamePlanEn = myChampion.latePlanEn + lateExtraEn,
      lateGamePlanTh = myChampion.latePlanTh + lateExtraTh,
      skillOrder = laneLoadout.skillOrder,
      laneConditionNoteEn = laneLoadout.conditionNoteEn,
      laneConditionNoteTh = laneLoadout.conditionNoteTh,
    )
  }
}
