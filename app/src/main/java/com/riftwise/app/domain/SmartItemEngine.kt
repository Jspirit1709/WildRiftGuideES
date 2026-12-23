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
            priorityLabelEn = "Núcleo antitanque",
            priorityLabelTh = "Perforar armadura/Fundir tanques",
            isAdapted = antiTankItem.id !in laneLoadout.coreItemIds,
            replacedStandardItemName = null,
            reasonEn = "La primera línea enemiga ($names) acumula muchos HP y resistencias. El porcentaje de HP o la penetración evitan que el daño se detenga.",
            reasonTh = "El frente enemigo ($names) acumula mucha vida y resistencias. El daño porcentual de vida o la penetración evitan que tu daño se estanque a mitad de partida.",
            targetThreatEn = "Primera línea del tanque: $names",
            targetThreatTh = "Fundir tanques: $names",
            buyTimingEn = "Segundo o tercer elemento antes de las principales peleas entre Dragón y Barón",
            buyTimingTh = "Compra como 2º o 3er objeto antes de las peleas grandes de Dragón/Barón",
            tacticalBenefitEn = "Rompe la acumulación de Heartsteel/Amaranth para que puedas ganar peleas de adelante hacia atrás.",
            tacticalBenefitTh = "Atraviesa la acumulación de Heartsteel y Amaranth para que ganes las peleas de frente a fondo.",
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
            priorityLabelEn = "Defensa Anti-AP",
            priorityLabelTh = "Defensa anti-burst AP",
            isAdapted = antiApItem.id !in laneLoadout.coreItemIds,
            replacedStandardItemName = null,
            reasonEn = "La alta ráfaga de AP del enemigo ($names) amenaza con combos de un solo disparo sin resistencia mágica ni protección de escudo contra hechizos.",
            reasonTh = "El burst AP enemigo ($names) amenaza combos de un solo golpe si no tienes resistencia mágica o escudo contra hechizos.",
            targetThreatEn = "Explosión AP: $names",
            targetThreatTh = "Anti-burst AP: $names",
            buyTimingEn = "El segundo o tercer elemento, ya que los acarreos AP alcanzan un pico de 2 elementos",
            buyTimingTh = "Compra como 2º o 3er objeto cuando los magos enemigos alcanzan su pico de 2 objetos",
            tacticalBenefitEn = "Absorbe la ráfaga mágica y preserva el tiempo de actividad para contraatacar.",
            tacticalBenefitTh = "Absorbe el burst mágico y conserva tu presencia para contraatacar.",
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
            priorityLabelEn = "Anti-AD/AS",
            priorityLabelTh = "Anti-AD / Velocidad de ataque / Crítico",
            isAdapted = antiAdItem.id !in laneLoadout.coreItemIds,
            replacedStandardItemName = null,
            reasonEn = "El DPS/Crit/AS físico del enemigo ($names) destrozará objetivos desarmados en combates sostenidos.",
            reasonTh = "El DPS físico/Crítico/Velocidad de ataque enemigo ($names) destroza objetivos sin armadura en peleas prolongadas.",
            targetThreatEn = "DPS físico: $names",
            targetThreatTh = "Contra físico/Crítico: $names",
            buyTimingEn = "Tercer o cuarto elemento antes de las peleas en equipo al final del juego",
            buyTimingTh = "Compra como 3er o 4to objeto antes de las peleas de equipo de fin de partida",
            tacticalBenefitEn = "Corta la salida de DPS del enemigo y evita reinicios físicos instantáneos.",
            tacticalBenefitTh = "Reduce el daño continuo de los carries y luchadores enemigos de forma notable.",
          )
        )
      }
    }

    // Merge Standard Core + Counter Injections into a crisp 5-item Full Core + Boots + Enchant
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
          priorityLabelEn = "Compra primero (adaptado)",
          priorityLabelTh = "Comprar 1º (Adaptado)",
          replacedStandardItemName = firstStandard?.nameEn,
          buyTimingEn = "Primer artículo completo (minuto 3 a 6)",
          buyTimingTh = "Primer objeto completo (Minutos 3–6)",
        )
      } else {
        ItemRecommendationEntry(
          item = rushItem,
          priorityLabelEn = "Compre primero (pico de potencia)",
          priorityLabelTh = "Comprar 1º (Pico de poder)",
          isAdapted = false,
          replacedStandardItemName = null,
          reasonEn = "${rushItem.nameEn} desbloquea la línea principal y el pico de escaramuza de ${myChampion.nameEn}.",
          reasonTh = "${rushItem.nameTh} es el núcleo que desbloquea el pico de ${myChampion.nameTh} en la fase de línea y escaramuzas tempranas-medias.",
          targetThreatEn = "Carril general y ritmo a mitad del juego",
          targetThreatTh = "Control de tempo de línea y fase media",
          buyTimingEn = "Primer artículo completo (minuto 3 a 6)",
          buyTimingTh = "Primer objeto completo (Minutos 3–6)",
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
            priorityLabelEn = "Núcleo #$slotNum",
            priorityLabelTh = "Objeto principal #$slotNum",
            isAdapted = false,
            replacedStandardItemName = null,
            reasonEn = "Hace sinergia directamente con el kit de ${myChampion.nameEn} y el primer pico de artículo.",
            reasonTh = "Potencia la sinergia del kit y el pico del 1er objeto de ${myChampion.nameTh}.",
            targetThreatEn = "Sinergia del kit básico",
            targetThreatTh = "Sinergia del kit principal del campeón",
            buyTimingEn = "Segundo artículo completo (minuto 7 a 10)",
            buyTimingTh = "2º objeto completo (Minutos 7–10)",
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
      if (adaptedCoreList.size < 5 && adaptedCoreList.none { it.id == counterEntry.item.id }) {
        val replaced = remainingStandard.getOrNull(slotNum - 1)
        adaptedCoreList.add(counterEntry.item)
        entries.add(
          counterEntry.copy(
            priorityLabelEn = "Adaptado #$slotNum",
            priorityLabelTh = "Adaptado #$slotNum",
            replacedStandardItemName = replaced?.nameEn,
          )
        )
        slotNum++
      }
    }

    // Fill remaining up to 5 core/situational items from standardCore
    remainingStandard.forEach { stdItem ->
      if (adaptedCoreList.size < 5 && adaptedCoreList.none { it.id == stdItem.id }) {
        adaptedCoreList.add(stdItem)
        entries.add(
          ItemRecommendationEntry(
            item = stdItem,
            priorityLabelEn = "Núcleo #$slotNum",
            priorityLabelTh = "Objeto principal #$slotNum",
            isAdapted = false,
            replacedStandardItemName = null,
            reasonEn = "Completa tu perfil de escalamiento tardío.",
            reasonTh = "Completa tu perfil de escalado de fase media-tardía según las fortalezas del campeón.",
            targetThreatEn = "Escalado tardío del juego",
            targetThreatTh = "Potencia de fase tardía",
            buyTimingEn = "Tragamonedas de juego tardío #$slotNum",
            buyTimingTh = "Fase tardía (Objeto #$slotNum)",
            tacticalBenefitEn = stdItem.passiveDescEn,
            tacticalBenefitTh = stdItem.passiveDescTh,
          )
        )
        slotNum++
      }
    }

    // If still less than 5 items (patch data only has 4), add a generic filler item
    if (adaptedCoreList.size < 5) {
      val fillerItem = when {
        isApChampion -> itemMap["rabadons_deathcap"] ?: itemMap["void_staff"] ?: itemMap["lich_bane"]
        isMarksman -> itemMap["infinity_edge"] ?: itemMap["rapidfire_cannon"] ?: itemMap["bloodthirster"]
        isTankOrFrontline -> itemMap["warmogs_armor"] ?: itemMap["spirit_visage"] ?: itemMap["randuins_omen"]
        myChampion.damageType == DamageType.AD -> itemMap["youmuus_ghostblade"] ?: itemMap["steraks_gage"] ?: itemMap["maw_of_malmortius"]
        else -> itemMap["rabadons_deathcap"]
      }
      if (fillerItem != null && adaptedCoreList.none { it.id == fillerItem.id }) {
        adaptedCoreList.add(fillerItem)
        entries.add(
          ItemRecommendationEntry(
            item = fillerItem,
            priorityLabelEn = "Objeto de juego tardío (relleno)",
            priorityLabelTh = "Objeto de fase tardía (extra)",
            isAdapted = false,
            replacedStandardItemName = null,
            reasonEn = "Objeto genérico de juego tardío para completar el inventario de 6 huecos.",
            reasonTh = "Objeto genérico de fase tardía para completar el inventario de 6 huecos.",
            targetThreatEn = "Escalado tardío del juego",
            targetThreatTh = "Potencia de fase tardía",
            buyTimingEn = "Último objeto del juego (minuto 25+)",
            buyTimingTh = "Último objeto (Minutos 25+)",
            tacticalBenefitEn = fillerItem.passiveDescEn,
            tacticalBenefitTh = fillerItem.passiveDescTh,
          )
        )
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
        "El build estándar sigue siendo óptimo — enfócate en el momento de ${recommendedBoots.item.nameTh} + ${recommendedEnchant.item.nameTh}."
      } else {
        "Se incorporaron ${swappedIn.joinToString { it.nameTh }} para contrarrestar las amenazas enemigas."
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
        " Cuidado con los picos tempranos de ${enemies.filter { it.earlyPower >= 9 }.joinToString { it.nameTh }} entre niveles 1–5"
      } else ""

    val midExtraEn =
      if (profile.healingScore >= 34) {
        " Prioritize Anti-Heal before contesting 2nd Dragon."
      } else if (profile.diveScore >= 35) {
        " Group around vision and complete ${recommendedEnchant.item.nameEn} before mid-game skirmishes."
      } else ""
    val midExtraTh =
      if (profile.healingScore >= 34) {
        " Consigue pronto el objeto anti-curación antes de pelear por el 2º Dragón."
      } else if (profile.diveScore >= 35) {
        " Agrupa alrededor de la visión y completa ${recommendedEnchant.item.nameTh} antes de las escaramuzas de media partida."
      } else ""

    val lateExtraEn =
      if (topThreat != null) {
        " Track #1 threat ${topThreat.nameEn}'s cooldowns before committing."
      } else ""
    val lateExtraTh =
      if (topThreat != null) {
        " Vigila los enfriamientos de ${topThreat.nameTh} (amenaza nº 1) antes de comprometerte."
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
