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
          priorityLabelEn = "10:00+ Arranque de nivel 3",
          priorityLabelTh = "Bota Nivel 3 (10:00+)",
          isAdapted = recommendedBoots.isAdapted,
          replacedStandardItemName = null,
          reasonEn =
            "Se desbloquea a las 10:00+ (+1000 g de ${recommendedBoots.item.nameEn}). Actualiza las estadísticas y agrega ${t3Item.passiveNameEn}.",
          reasonTh =
            "Se desbloquea al 10:00+ (+1000g desde ${recommendedBoots.item.nameTh}). Mejora estadísticas y añade ${t3Item.passiveNameTh}.",
          targetThreatEn = recommendedBoots.targetThreatEn,
          targetThreatTh = recommendedBoots.targetThreatTh,
          buyTimingEn = "Después de las 10:00 en el juego (+1000 g, normalmente después de 2 o 3 elementos básicos)",
          buyTimingTh = "Después del 10:00 en partida (+1000g, normalmente tras 2–3 objetos núcleo)",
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
          priorityLabelEn = if (urgent) "Rush Counter" else "Contador situacional",
          priorityLabelTh = if (urgent) "Counter urgente" else "Contra situacional",
          isAdapted = true,
          replacedStandardItemName = null,
          reasonEn = "La composición enemiga contiene mucho mantenimiento/curación ($names). La aplicación de heridas graves reduce drásticamente su salud efectiva.",
          reasonTh = "La composición rival tiene mucha curación/sustain ($names). Aplicar Heridas graves reduce drásticamente su vida efectiva.",
          targetThreatEn = "Amenaza curativa: $names",
          targetThreatTh = "Amenaza de curación: $names",
          buyTimingEn = if (urgent) "Buy component after Boots / 1st Core" else "2do o 3er artículo completo",
          buyTimingTh = if (urgent) "Compra componente tras Botas / 1.er núcleo" else "2.º o 3.er objeto completo",
          tacticalBenefitEn = "Reduce la curación del enemigo entre un 40% y un 60% en duelos de carril y escaramuzas de dragones.",
          tacticalBenefitTh = "Reduce la curación rival entre un 40 y 60% en duelos de línea y peleas de Dragón.",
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
        reasonEn = "El equipo enemigo cuenta con un gran control de multitudes y/o Explosión mágica: los botines de Mercurio otorgan +150 HP, +25 MR y +30 % de tenacidad."
        reasonTh = "El equipo rival acumula mucho CC y/o ráfaga mágica: Botas de Mercurio otorga +150 de vida, +25 de resistencia mágica y +30% de Tenacidad."
        targetEn = (profile.ccThreats + profile.apThreats).distinctBy { it.id }.take(3).joinToString { it.nameEn }.ifBlank { "Heavy CC & AP" }
        targetTh = (profile.ccThreats + profile.apThreats).distinctBy { it.id }.take(3).joinToString { it.nameTh }.ifBlank { "CC y AP pesado" }
      }
      profile.adDpsScore >= 65 && (isTankOrFighter || profile.diveScore >= 35) -> {
        chosen = itemMap["plated_steelcaps"] ?: defaultBoots
        reasonEn = "Fuerte DPS físico y autoatacantes en el equipo enemigo: Plateado Steelcaps otorga +150 HP, +25 Armadura y reduce los ataques básicos de los campeones en un 10 %."
        reasonTh = "Fuerte DPS físico y ataques básicos rivales: Botas Blindadas otorga +150 de vida, +25 de armadura y reduce el daño de ataques básicos en un 10%."
        targetEn = profile.adThreats.take(3).joinToString { it.nameEn }.ifBlank { "Heavy AD" }
        targetTh = profile.adThreats.take(3).joinToString { it.nameTh }.ifBlank { "AD pesado" }
      }
      else -> {
        chosen = defaultBoots
        reasonEn = "Botas óptimas ofensivas y de tempo que coinciden con la curva de potencia de ${myChamp.nameEn}."
        reasonTh = "Botas ofensivas/de ritmo óptimas para la curva de poder de ${myChamp.nameTh}."
        targetEn = "Lane Tempo y sinergia del kit"
        targetTh = "Ritmo de línea y sinergia de kit"
      }
    }

    return ItemRecommendationEntry(
      item = chosen,
      priorityLabelEn = if (chosen.id != defaultBoots.id) "Boots (Adapted)" else "Botas",
      priorityLabelTh = if (chosen.id != defaultBoots.id) "Botas (Adaptadas)" else "Botas",
      isAdapted = chosen.id != defaultBoots.id,
      replacedStandardItemName = if (chosen.id != defaultBoots.id) defaultBoots.nameEn else null,
      reasonEn = reasonEn,
      reasonTh = reasonTh,
      targetThreatEn = targetEn,
      targetThreatTh = targetTh,
      buyTimingEn = "Completa las botas de nivel 2 justo después o antes del primer núcleo.",
      buyTimingTh = "Completa Botas Nivel 2 justo antes o después del 1.er objeto núcleo",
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
        reasonEn = "La estasis de Zhonya anula los asesinos de apuntar y hacer clic/explosiones definitivas (Zed (R), Syndra (R), Evelynn (R))."
        reasonTh = "La Estasis de Zhonya anula definitivas apuntadas de asesinos o ráfaga (Zed (R), Syndra (R), Evelynn (R))."
        targetEn = enemies.filter { it.id in listOf("zed", "evelynn", "syndra", "vi", "camille") }.joinToString { it.nameEn }
        targetTh = enemies.filter { it.id in listOf("zed", "evelynn", "syndra", "vi", "camille") }.joinToString { it.nameTh }
      }
      isEnchanterSupport && profile.ccScore >= 55 && hasCriticalLockdown -> {
        chosen = itemMap["mikaels_blessing"] ?: itemMap["locket_enchant"] ?: defaultEnchant
        reasonEn = "El equipo enemigo acumula CC de bloqueo letal: la Bendición de Mikael limpia y cura tu carry inmediatamente."
        reasonTh = "El equipo rival acumula CC letal: Bendición de Mikael limpia y cura a tu carry al instante."
        targetEn = profile.ccThreats.take(3).joinToString { it.nameEn }.ifBlank { "Hard CC" }
        targetTh = profile.ccThreats.take(3).joinToString { it.nameTh }.ifBlank { "CC duro" }
      }
      profile.ccScore >= 55 && hasCriticalLockdown && ChampionRole.TANK !in myChamp.roles -> {
        chosen = itemMap["quicksilver_enchant"] ?: defaultEnchant
        reasonEn = "El equipo enemigo depende de cadenas CC letales: Quicksilver Sash limpia los aturdimientos/burlas inmediatamente para que puedas seguir causando DPS."
        reasonTh = "El equipo rival depende de cadenas de CC letales: Fajín de Mercurio limpia aturdimientos y provocaciones para que sigas haciendo DPS."
        targetEn = profile.ccThreats.take(3).joinToString { it.nameEn }.ifBlank { "Hard CC" }
        targetTh = profile.ccThreats.take(3).joinToString { it.nameTh }.ifBlank { "CC duro" }
      }
      myChamp.id in listOf("darius", "sett", "rammus") && profile.diveScore == 0 -> {
        chosen = itemMap["glory_enchant"] ?: defaultEnchant
        reasonEn = "Battlesong de Shurelya cierra la brecha con los acarreos de la línea de fondo que quieren atacarte."
        reasonTh = "Ensueño de Shurelya cierra la distancia contra carries de línea trasera que intentan kitearte."
        targetEn = "Línea trasera de cometa"
        targetTh = "Línea trasera que kitea"
      }
      else -> {
        chosen = defaultEnchant
        reasonEn = "Coincide con la capacidad de supervivencia o participación principal en peleas en equipo de ${myChamp.nameEn}."
        reasonTh = "Coincide con el rol principal de supervivencia o iniciación de ${myChamp.nameTh} en teamfights."
        targetEn = "Utilidad de lucha en equipo"
        targetTh = "Utilidad en teamfight"
      }
    }

    return ItemRecommendationEntry(
      item = chosen,
      priorityLabelEn = if (chosen.id != defaultEnchant.id) "Active Item (Adapted)" else "Artículo activo",
      priorityLabelTh = if (chosen.id != defaultEnchant.id) "Objeto activo (Adaptado)" else "Objeto activo",
      isAdapted = chosen.id != defaultEnchant.id,
      replacedStandardItemName = if (chosen.id != defaultEnchant.id) defaultEnchant.nameEn else null,
      reasonEn = reasonEn,
      reasonTh = reasonTh,
      targetThreatEn = targetEn,
      targetThreatTh = targetTh,
      buyTimingEn = "Ranura activa dedicada antes de la segunda fase de Dragon/Teamfight",
      buyTimingTh = "Espacio activo dedicado antes del 2.º Dragón / fase de teamfights",
      tacticalBenefitEn = chosen.passiveDescEn,
      tacticalBenefitTh = chosen.passiveDescTh,
    )
  }

  internal data class RuneSpellBundle(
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
        notesTh.add("Pies Veloces ayuda a sostener el fuerte hostigamiento rival.")
      }
    }

    // Adjust Minor Runes: Bone Plating vs Dive/Burst, Perseverance vs Heavy CC, Cut Down vs Tanks
    if (profile.diveScore >= 35 || profile.apBurstScore >= 60) {
      runeMap["bone_plating"]?.let { bp ->
        if (minors.none { it.id == "bone_plating" } && minors.isNotEmpty()) {
          applyAdaptiveMinor(bp)
          notesEn.add("Bone Plating reduces 3-hit assassin burst.")
          notesTh.add("Revestimiento Óseo reduce la ráfaga de 3 golpes de los asesinos.")
        }
      }
    }
    if (profile.ccScore >= 60) {
      runeMap["perseverance"]?.let { pers ->
        if (minors.none { it.id == "perseverance" } && minors.isNotEmpty()) {
          applyAdaptiveMinor(pers)
          notesEn.add("Perseverance adds Tenacity vs heavy CC.")
          notesTh.add("Perseverancia añade Tenacidad contra mucho CC.")
        }
      }
    }
    if (profile.tankinessScore >= 50 && myChamp.damageType != DamageType.AP) {
      runeMap["cut_down"]?.let { cd ->
        if (minors.none { it.id == "cut_down" } && minors.isNotEmpty()) {
          applyAdaptiveMinor(cd)
          notesEn.add("Cut Down deals bonus damage against high-HP tanks.")
          notesTh.add("Corte hace daño adicional contra tanques con mucha vida.")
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
          notesTh.add("Cambiado a Extenuación (Exhaust) para reducir en 40% la ráfaga de diveo.")
        }
      } else if (profile.healingScore >= 60 && secondary in listOf("barrier", "ghost")) {
        spellMap["ignite"]?.let { ign ->
          spells[1] = ign
          notesEn.add("Swapped to Ignite for extra Grievous Wounds anti-heal.")
          notesTh.add("Cambiado a Prender (Ignite) para aplicar Heridas graves adicionales.")
        }
      }
    }

    val finalReasonEn =
      notesEn.joinToString(" ").ifBlank {
        "Standard ${myChamp.nameEn} rune & spell setup fits this matchup cleanly."
      }
    val finalReasonTh =
      notesTh.joinToString(" ").ifBlank {
        "Las runas y hechizos estándar de ${myChamp.nameTh} ya son óptimos para este enfrentamiento."
      }

    return RuneSpellBundle(keystone, minors.distinctBy { it.id }, spells, finalReasonEn, finalReasonTh)
  }
}
