package com.riftwise.app.data.model


internal object OffLaneLoadoutResolver {
  private val supportStarters = setOf("relic_shield", "spectral_sickle")
  private val pureSupportItems =
    setOf(
      "harmonic_echo",
      "ardent_censer",
      "staff_of_flowing_water",
      "echoes_of_helia",
      "diadem_of_songs",
      "redemption",
      "imperial_mandate",
      "yordle_trap",
    )

  fun resolve(champ: ChampionData, lane: Lane): ResolvedLaneLoadout {
    val isListed = lane in champ.lanes
    val isPrimary = champ.lanes.firstOrNull() == lane
    val explicit = champ.laneOverrides.firstOrNull { it.lane == lane }
    val isTankLike = ChampionRole.TANK in champ.roles || champ.tankinessRating >= 8
    val isAp = champ.damageType == DamageType.AP || ChampionRole.MAGE in champ.roles

    if (explicit != null) {
      return resolveExplicit(champ, lane, explicit, isListed, isPrimary, isTankLike, isAp)
    }

    if (isPrimary) {
      val spells =
        if (lane == Lane.JUNGLE) ensureJungleSpells(champ.defaultSpellIds)
        else champ.defaultSpellIds
      return ResolvedLaneLoadout(
        lane = lane,
        isPrimaryOrListedLane = true,
        isOffMetaLane = false,
        starterItemId = champ.starterItemId,
        coreItemIds = champ.coreItemIds,
        bootsId = champ.defaultBootsId,
        enchantId = champ.defaultEnchantId,
        keystoneId = champ.defaultKeystoneId,
        minorRuneIds = champ.defaultMinorRuneIds,
        spellIds = spells,
        skillOrder = champ.skillOrder,
        conditionNoteEn = "Configuración primaria de ${lane.labelEn} para ${champ.nameEn}.",
        conditionNoteTh = "Set estándar para ${lane.labelES} de ${champ.nameTh}",
      )
    }

    val hasPureSupportCore = champ.coreItemIds.any { it in pureSupportItems }
    val nonSupStarter = nonSupportStarter(champ, isTankLike, isAp)
    val supStarter = supportStarter(champ, isTankLike)

    return when (lane) {
      Lane.JUNGLE -> buildJungle(champ, isListed, isTankLike, isAp, hasPureSupportCore, nonSupStarter)
      Lane.SUPPORT -> buildSupport(champ, isListed, isTankLike, isAp, supStarter)
      Lane.MID -> buildMid(champ, isListed, isTankLike, isAp, hasPureSupportCore, nonSupStarter)
      Lane.BARON -> buildBaron(champ, isListed, isTankLike, isAp, hasPureSupportCore, nonSupStarter)
      Lane.DRAGON -> buildDragon(champ, isListed, isAp, nonSupStarter)
    }
  }

  private fun resolveExplicit(
    champ: ChampionData,
    lane: Lane,
    explicit: LaneBuildOverride,
    isListed: Boolean,
    isPrimary: Boolean,
    isTankLike: Boolean,
    isAp: Boolean,
  ): ResolvedLaneLoadout {
    val starter =
      explicit.starterItemId
        ?: if (lane == Lane.SUPPORT && champ.starterItemId !in supportStarters) supportStarter(champ, isTankLike)
        else if (lane != Lane.SUPPORT && champ.starterItemId in supportStarters) nonSupportStarter(champ, isTankLike, isAp)
        else champ.starterItemId
    val rawSpells = explicit.spellIds.ifEmpty { champ.defaultSpellIds }
    val spells =
      when (lane) {
        Lane.JUNGLE -> ensureJungleSpells(rawSpells)
        Lane.SUPPORT -> if ("smite" in rawSpells) listOf("flash", "exhaust") else rawSpells
        else ->
          if ("smite" in rawSpells) {
            listOf("flash", if (isAp || ChampionRole.MARKSMAN in champ.roles) "barrier" else "encender")
          } else rawSpells
      }
    return ResolvedLaneLoadout(
      lane = lane,
      isPrimaryOrListedLane = isListed,
      isOffMetaLane = !isListed,
      starterItemId = starter,
      coreItemIds = explicit.coreItemIds.ifEmpty { champ.coreItemIds },
      bootsId = explicit.bootsId ?: champ.defaultBootsId,
      enchantId = explicit.enchantId ?: champ.defaultEnchantId,
      keystoneId = explicit.keystoneId ?: champ.defaultKeystoneId,
      minorRuneIds = explicit.minorRuneIds.ifEmpty { champ.defaultMinorRuneIds },
      spellIds = spells,
      skillOrder = explicit.skillOrder?.takeIf { it.isNotBlank() } ?: champ.skillOrder,
      conditionNoteEn =
        explicit.laneNoteEn.ifBlank {
          if (isPrimary) "Primary ${lane.labelEn} setup for ${champ.nameEn}."
          else "Adaptación fuera de rol de ${lane.labelEn} para ${champ.nameEn}."
        },
      conditionNoteTh =
        explicit.laneNoteTh.ifBlank {
          if (isPrimary) "Set estándar para ${lane.labelES} de ${champ.nameTh}"
          else "Conjunto ajustado para jugar ${lane.labelES} con ${champ.nameTh}"
        },
    )
  }

  private fun ensureJungleSpells(spells: List<String>): List<String> {
    if ("smite" in spells) return spells
    val primary = spells.firstOrNull { it != "smite" } ?: "flash"
    return listOf(primary, "smite")
  }

  private fun nonSupportStarter(champ: ChampionData, isTankLike: Boolean, isAp: Boolean): String =
    if (champ.starterItemId !in supportStarters) champ.starterItemId
    else when {
      isTankLike -> "ruby_crystal"
      isAp -> "amplifying_tome"
      ChampionRole.MARKSMAN in champ.roles -> "dagger"
      else -> "espada_larga"
    }

  private fun supportStarter(champ: ChampionData, isTankLike: Boolean): String =
    if (isTankLike || ChampionRole.FIGHTER in champ.roles) "relic_shield" else "hoz_espectral"

  private fun buildJungle(
    champ: ChampionData,
    isListed: Boolean,
    isTankLike: Boolean,
    isAp: Boolean,
    hasPureSupportCore: Boolean,
    starter: String,
  ): ResolvedLaneLoadout {
    val core =
      when {
        hasPureSupportCore && isAp -> listOf("ludens_echo", "infinity_orb", "rabadons_deathcap", "banshees_veil")
        hasPureSupportCore -> listOf("sunfire_aegis", "heartsteel", "dead_mans_plate", "amaranths_twinguard")
        isTankLike && "sunfire_aegis" !in champ.coreItemIds && "titanic_hydra" !in champ.coreItemIds ->
          (listOf("sunfire_aegis") + champ.coreItemIds).distinct().take(5)
        else -> champ.coreItemIds
      }
    val normalizedMinors = champ.defaultMinorRuneIds.map(::resolveLegacyRuneId)
    val minors =
      when {
        normalizedMinors.size >= 4 && normalizedMinors.first() in setOf("cheap_shot", "empowered_attack", "sudden_impact") ->
          listOf(normalizedMinors[0], normalizedMinors[1], "relentless_hunter", normalizedMinors[3])
        normalizedMinors.size >= 4 -> normalizedMinors.take(3) + "relentless_hunter"
        else -> listOf("triumph", "coup_de_grace", "legend_alacrity", "relentless_hunter")
      }
    val keystone =
      if (champ.defaultKeystoneId in listOf("grasp_undying", "summon_aery", "arcane_comet")) {
        when {
          isTankLike -> "ice_overlord"
          isAp -> "first_strike"
          else -> "conquistador"
        }
      } else resolveLegacyRuneId(champ.defaultKeystoneId)
    return ResolvedLaneLoadout(
      lane = Lane.JUNGLE,
      isPrimaryOrListedLane = isListed,
      isOffMetaLane = !isListed,
      starterItemId = starter,
      coreItemIds = core,
      bootsId = champ.defaultBootsId,
      enchantId =
        if (champ.defaultEnchantId in listOf("locket_enchant", "mikaels_blessing")) {
          if (isTankLike) "gargoyle_enchant" else "estasis_encantamiento"
        } else champ.defaultEnchantId,
      keystoneId = keystone,
      minorRuneIds = minors.distinct(),
      spellIds = ensureJungleSpells(champ.defaultSpellIds),
      skillOrder = champ.skillOrder,
      conditionNoteEn =
        if (isListed) "Jungle condition: Bring Smite, Relentless Hunter for map tempo, and clear toward CC lanes."
        else "Condición de jungla fuera del meta: Golpe + desglose de velocidad claro y Cazador implacable para el ritmo de emboscada.",
      conditionNoteTh =
        if (isListed) "Condición jungla: lleva Smite + runa Relentless Hunter para acelerar al equipo y controlar dragón/cangrejo del río"
        else "Condición jungla alternativa: Smite obligatorio + objetos de clears de jungla y runa Relentless Hunter para moverse en grupo",
    )
  }

  private fun buildSupport(
    champ: ChampionData,
    isListed: Boolean,
    isTankLike: Boolean,
    isAp: Boolean,
    starter: String,
  ): ResolvedLaneLoadout {
    val core =
      when {
        isTankLike -> listOf("yordle_trap", "dawnshroud", "zekes_convergence", "amaranths_twinguard")
        ChampionRole.SUPPORT in champ.roles -> listOf("harmonic_echo", "echoes_of_helia", "ardent_censer", "imperial_mandate")
        isAp -> listOf("imperial_mandate", "rylais_scepter", "liandrys_torment", "morellonomicon")
        else -> listOf("yordle_trap", "black_cleaver", "chempunk_chainsword", "dead_mans_plate")
      }
    val boots =
      when {
        isTankLike -> "plated_steelcaps"
        ChampionRole.SUPPORT in champ.roles -> "ionian_boots"
        isAp -> "boots_of_mana"
        else -> "botas_ionianas"
      }
    val enchant =
      when {
        isTankLike -> "locket_enchant"
        ChampionRole.SUPPORT in champ.roles -> "mikaels_blessing"
        isAp -> "stasis_enchant"
        else -> "medallón_encantamiento"
      }
    val keystone =
      when {
        isTankLike -> "guardian"
        ChampionRole.SUPPORT in champ.roles -> "summon_aery"
        isAp -> "arcane_comet"
        else -> "hielo_overlord"
      }
    val minors =
      if (isTankLike || (ChampionRole.SUPPORT !in champ.roles && !isAp)) {
        listOf("font_of_life", "bone_plating", "perseverance", "transcendence")
      } else {
        listOf("manaflow_band", "transcendence", "scorch", "revitalize")
      }
    return ResolvedLaneLoadout(
      lane = Lane.SUPPORT,
      isPrimaryOrListedLane = isListed,
      isOffMetaLane = !isListed,
      starterItemId = starter,
      coreItemIds = core,
      bootsId = boots,
      enchantId = enchant,
      keystoneId = keystone,
      minorRuneIds = minors,
      spellIds = listOf("flash", if (isTankLike && champ.ccRating >= 7) "ignite" else "escape"),
      skillOrder = champ.skillOrder,
      conditionNoteEn =
        if (isListed) "Support condition: Start with a Support Quest item, Exhaust/Ignite, and Locket/Mikael's utility."
        else "Condición de soporte fuera del meta: cambie al artículo de oro de Support Quest, artículos de utilidad económicos y Escape para pelar ADC.",
      conditionNoteTh =
        if (isListed) "Condición soporte: build de soporte (500g), lleva Exhaust/Ignite y prioriza objetos de equipo/Locket"
        else "Condición soporte alternativa: cambia a build de soporte 500g, lleva Exhaust y prioriza objetos baratos que ayuden al carry",
    )
  }

  private fun buildMid(
    champ: ChampionData,
    isListed: Boolean,
    isTankLike: Boolean,
    isAp: Boolean,
    hasPureSupportCore: Boolean,
    starter: String,
  ): ResolvedLaneLoadout {
    val core =
      if (hasPureSupportCore || (isTankLike && isAp)) {
        listOf("ludens_echo", "infinity_orb", "rabadons_deathcap", "banshees_veil")
      } else {
        champ.coreItemIds
      }
    val boots =
      when {
        isAp -> "boots_of_mana"
        ChampionRole.ASSASSIN in champ.roles -> "boots_of_dynamism"
        else -> champ.defaultBootsId
      }
    val keystone =
      if (champ.defaultKeystoneId in listOf("grasp_undying", "ice_overlord", "guardian", "summon_aery")) {
        when {
          isAp && champ.burstRating >= 7 -> "electrocute"
          isAp -> "arcane_comet"
          else -> "conquistador"
        }
      } else resolveLegacyRuneId(champ.defaultKeystoneId)
    val minors =
      if (isAp) listOf("manaflow_band", "transcendence", "scorch", "cheap_shot")
      else champ.defaultMinorRuneIds.map(::resolveLegacyRuneId)
    return ResolvedLaneLoadout(
      lane = Lane.MID,
      isPrimaryOrListedLane = isListed,
      isOffMetaLane = !isListed,
      starterItemId = starter,
      coreItemIds = core,
      bootsId = boots,
      enchantId =
        if (champ.defaultEnchantId in listOf("locket_enchant", "mikaels_blessing")) "stasis_enchant"
        else champ.defaultEnchantId,
      keystoneId = keystone,
      minorRuneIds = minors,
      spellIds = listOf("flash", if (ChampionRole.MARKSMAN in champ.roles || champ.mobilityRating <= 4) "barrier" else "encender"),
      skillOrder = champ.skillOrder,
      conditionNoteEn =
        if (isListed) "Mid condition: Prioritize waveclear + burst boots and roam to side lanes after cannon waves."
        else "Condición intermedia fuera del meta: cambiar a elementos de ráfaga/eliminación de ondas de carril en solitario y Flash + Ignite/Barrier.",
      conditionNoteTh =
        if (isListed) "Condición mid: prioriza limpiar oleadas rápido, objetos de burst/Mana Boots y gankear tras limpiar la oleada de tanque"
        else "Condición media alternativa: ajusta a objetos de clear/burst en solitario, lleva Ignite o Barrier para el 1v1",
    )
  }

  private fun buildBaron(
    champ: ChampionData,
    isListed: Boolean,
    isTankLike: Boolean,
    isAp: Boolean,
    hasPureSupportCore: Boolean,
    starter: String,
  ): ResolvedLaneLoadout {
    val core =
      when {
        hasPureSupportCore && isAp -> listOf("riftmaker", "liandrys_torment", "cosmic_drive", "amaranths_twinguard")
        hasPureSupportCore -> listOf("heartsteel", "sunfire_aegis", "iceborn_gauntlet", "amaranths_twinguard")
        isAp && ChampionRole.TANK !in champ.roles && "riftmaker" !in champ.coreItemIds ->
          (listOf("riftmaker") + champ.coreItemIds).distinct().take(5)
        else -> champ.coreItemIds
      }
    val keystone =
      if (champ.defaultKeystoneId in listOf("summon_aery", "guardian", "ice_overlord")) {
        if (isTankLike) "grasp_undying" else "conquistador"
      } else resolveLegacyRuneId(champ.defaultKeystoneId)
    return ResolvedLaneLoadout(
      lane = Lane.BARON,
      isPrimaryOrListedLane = isListed,
      isOffMetaLane = !isListed,
      starterItemId = starter,
      coreItemIds = core,
      bootsId = if (isTankLike || ChampionRole.FIGHTER in champ.roles) "plated_steelcaps" else champ.defaultBootsId,
      enchantId =
        if (champ.defaultEnchantId in listOf("locket_enchant", "mikaels_blessing")) {
          if (isTankLike) "gargoyle_enchant" else "estasis_encantamiento"
        } else champ.defaultEnchantId,
      keystoneId = keystone,
      minorRuneIds = listOf("demolish", "bone_plating", "overgrowth", "last_stand"),
      spellIds = listOf("flash", if (champ.mobilityRating <= 4 && isTankLike) "ghost" else "encender"),
      skillOrder = champ.skillOrder,
      conditionNoteEn =
        if (isListed) "Baron Lane condition: Build 1v1 sustain/durability with Grasp/Conqueror and Bone Plating."
        else "Condición de Baron fuera del meta: enfoque en sustentación, revestimiento óseo para intercambios cortos y durabilidad en el carril lateral.",
      conditionNoteTh =
        if (isListed) "Condición barón: refuerza tanques/robo de vida en 1v1 con Grasp o Conqueror + Bone Plating"
        else "Condición barón alternativa: ajusta runas/objetos para aguantar el 1v1, pon Bone Plating para reducir el daño de los trades de línea",
    )
  }

  private fun buildDragon(
    champ: ChampionData,
    isListed: Boolean,
    isAp: Boolean,
    starter: String,
  ): ResolvedLaneLoadout {
    val isAdc = ChampionRole.MARKSMAN in champ.roles
    val core =
      when {
        isAdc -> champ.coreItemIds
        isAp -> listOf("ludens_echo", "liandrys_torment", "infinity_orb", "rabadons_deathcap")
        else -> listOf("eclipse", "sundered_sky", "deaths_dance", "guardian_angel")
      }
    val boots =
      when {
        isAdc -> "berserkers_greaves"
        isAp -> "boots_of_mana"
        else -> champ.defaultBootsId
      }
    return ResolvedLaneLoadout(
      lane = Lane.DRAGON,
      isPrimaryOrListedLane = isListed,
      isOffMetaLane = !isListed,
      starterItemId = starter,
      coreItemIds = core,
      bootsId = boots,
      enchantId =
        if (isAdc) "quicksilver_enchant"
        else if (isAp) "stasis_enchant"
        else champ.defaultEnchantId,
      keystoneId =
        if (isAdc && champ.defaultKeystoneId !in listOf("lethal_tempo", "fleet_footwork", "empowerment", "conqueror")) {
          "lethal_tempo"
        } else resolveLegacyRuneId(champ.defaultKeystoneId),
      minorRuneIds =
        if (isAdc) listOf("brutal", "cut_down", "legend_bloodline", "bone_plating")
        else champ.defaultMinorRuneIds.map(::resolveLegacyRuneId),
      spellIds = listOf("flash", "barrier"),
      skillOrder = champ.skillOrder,
      conditionNoteEn =
        if (isListed) "Dragon Lane condition: Take Flash + Barrier/Exhaust and scale around 2v2 skirmishes & QSS/Stasis."
        else "Condición de transporte del Dragón fuera del meta: prioriza el DPS sostenido/limpieza de ondas con Flash + Barrera para supervivencia 2v2.",
      conditionNoteTh =
        if (isListed) "Condición dragón: lleva Flash + Barrier, juega 2v2 con el soporte y maximiza el DPS en dragón"
        else "Condición dragón alternativa: ajusta los objetos a DPS/farm de oleada, lleva Flash + Barrier para sobrevivir en el 2v2 de línea",
    )
  }
}

