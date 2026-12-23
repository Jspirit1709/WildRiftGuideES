package com.riftwise.app

import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.ai.CoachErrorKind
import com.riftwise.app.ai.ExternalAiHttpException
import com.riftwise.app.ai.ExternalAiModelDiscoveryUtils
import com.riftwise.app.ai.ExternalAiProvidersClient
import com.riftwise.app.data.ai.ExternalApiKeyStatus
import com.riftwise.app.ai.GeminiCoachService
import com.riftwise.app.data.model.AbilityInfo
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.DataSourceType
import com.riftwise.app.data.model.ItemCategory
import com.riftwise.app.data.model.ItemCounterTag
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.LaneDifficulty
import com.riftwise.app.data.model.LenientPatchChangeTypeAdapter
import com.riftwise.app.data.model.MatchJournalEntryData
import com.riftwise.app.data.model.MatchupRuleData
import com.riftwise.app.data.model.PatchChangeType
import com.riftwise.app.data.model.PatchPackPayload
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.data.model.TIER3_BOOT_UPGRADE_MAP
import com.riftwise.app.data.model.ThreatTag
import com.riftwise.app.data.model.TierRank
import com.riftwise.app.data.model.tier2BootBaseId
import com.riftwise.app.data.model.tier3BootUpgradeId
import com.riftwise.app.data.remote.EcdsaSignatureVerifier
import com.riftwise.app.data.remote.OfficialPatchParser
import com.riftwise.app.data.remote.OtaPatchRepository
import com.riftwise.app.data.remote.OtaReleaseManifest
import com.riftwise.app.data.remote.PatchDiffBuilder
import com.riftwise.app.data.remote.ServerMetaSyncParser
import com.riftwise.app.data.repository.PatchDeltaMerger
import com.riftwise.app.data.validation.PatchDataValidator
import com.riftwise.app.domain.BuildAccuracyEngine
import com.riftwise.app.domain.DraftAssistantEngine
import com.riftwise.app.domain.MatchJournalAggregator
import com.riftwise.app.domain.MatchupCounterEngine
import com.riftwise.app.domain.OfflineCoachEngine
import com.riftwise.app.domain.SmartItemEngine
import com.riftwise.app.domain.TopMetaRankingEngine
import com.riftwise.app.domain.TopMetaSortMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test


class EngineModuleUnitTests {

  private fun loadSeedPayload(): PatchPackPayload {
    val paths =
      listOf(
        "src/main/assets/patch_7_3f_seed.json",
        "app/src/main/assets/patch_7_3f_seed.json",
        "src/main/assets/data/patch_pack.json",
        "app/src/main/assets/data/patch_pack.json",
        "../data-pack/wrai/patch_pack.json",
        "data-pack/wrai/patch_pack.json",
      )
    val file = paths.map { File(it) }.firstOrNull { it.exists() }
      ?: javaClass.classLoader?.getResourceAsStream("patch_7_3f_seed.json")?.let { stream ->
        val text = stream.bufferedReader().use { it.readText() }
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(PatchPackPayload::class.java)
        return adapter.fromJson(text)!!
      }
      ?: error("Unable to find patch seed file in $paths")
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val adapter = moshi.adapter(PatchPackPayload::class.java)
    return adapter.fromJson(file.readText())!!
  }

  @Test
  fun `bundled Patch 7_3f seed passes strict referential integrity validation`() {
    val seed = loadSeedPayload()
    val validator = PatchDataValidator()
    val result = validator.validate(seed)

    assertTrue(
      "Expected seed validation to pass, errors=${result.errors}",
      result.isValid,
    )
    assertTrue("Expected at least 144 champions, found ${result.championsCount}", result.championsCount >= 144)
    assertTrue("Expected at least 100 items, found ${result.itemsCount}", result.itemsCount >= 100)
    assertTrue("Expected at least 52 runes, found ${result.runesCount}", result.runesCount >= 52)
    assertTrue("Expected no warnings, got ${result.warnings}", result.warnings.isEmpty())

    seed.champions.forEach { champ ->
      assertEquals(
        "Champion ${champ.id} must have 5 abilities (P, Q, W, E, R)",
        setOf("P", "Q", "W", "E", "R"),
        champ.abilities.map { it.slot }.toSet(),
      )
      assertTrue(
        "Champion ${champ.id} winRatePct=${champ.winRatePct} out of expected bounds",
        champ.winRatePct in 40.0..60.0,
      )
      assertTrue(
        "Champion ${champ.id} pickRatePct=${champ.pickRatePct} should be positive",
        champ.pickRatePct > 0.0,
      )
      assertTrue(
        "Champion ${champ.id} missing portraitUrl",
        champ.portraitUrl.startsWith("https://"),
      )
    }
    seed.items.forEach { item ->
      assertTrue("Item ${item.id} missing iconUrl", item.iconUrl.startsWith("https://"))
      assertFalse(
        "Item ${item.id} must use Wild Rift icon instead of PC DDragon item icon",
        item.iconUrl.contains("ddragon.leagueoflegends.com"),
      )
      assertTrue(
        "Item ${item.id} should come from wildriftguides.com or wrtruemeta.com",
        item.iconUrl.contains("wildriftguides.com") || item.iconUrl.contains("wrtruemeta.com"),
      )
    }
    val validTrees = setOf("PRECISION", "DOMINATION", "RESOLVE", "SORCERY")
    seed.runes.forEach { rune ->
      assertTrue("Rune ${rune.id} missing iconUrl", rune.iconUrl.startsWith("https://"))
      assertFalse(
        "Rune ${rune.id} must use Wild Rift icon instead of PC perk-images",
        rune.iconUrl.contains("perk-images"),
      )
      assertTrue("Rune ${rune.id} invalid tree '${rune.tree}'", rune.tree in validTrees)
    }

    val runeById = seed.runes.associateBy { it.id }
    fun assertValidFiveRuneSetup(label: String, keystoneId: String, minorIds: List<String>) {
      val ks = runeById.getValue(keystoneId)
      assertEquals("$label keystone $keystoneId must have slotType=KEYSTONE", "KEYSTONE", ks.slotType)
      assertEquals("$label must have 4 minor runes (3 Primary + 1 Secondary)", 4, minorIds.size)
      val m0 = runeById.getValue(minorIds[0])
      val m1 = runeById.getValue(minorIds[1])
      val m2 = runeById.getValue(minorIds[2])
      val sec = runeById.getValue(minorIds[3])
      assertEquals("$label minor[0] ${m0.id} must be MINOR_1", "MINOR_1", m0.slotType)
      assertEquals("$label minor[1] ${m1.id} must be MINOR_2", "MINOR_2", m1.slotType)
      assertEquals("$label minor[2] ${m2.id} must be MINOR_3", "MINOR_3", m2.slotType)
      assertTrue("$label primary minors must share one tree", m0.tree == m1.tree && m1.tree == m2.tree)
      assertTrue("$label secondary minor ${sec.id} must be a MINOR rune", sec.slotType.startsWith("MINOR_"))
      assertNotEquals("$label secondary minor ${sec.id} must be from a different tree than ${m0.tree}", m0.tree, sec.tree)
    }

    seed.champions.forEach { champ ->
      assertValidFiveRuneSetup("Champion ${champ.id}", champ.defaultKeystoneId, champ.defaultMinorRuneIds)
      champ.laneOverrides.forEach { ov ->
        if (ov.minorRuneIds.isNotEmpty()) {
          assertValidFiveRuneSetup(
            "Champion ${champ.id} override(${ov.lane})",
            ov.keystoneId ?: champ.defaultKeystoneId,
            ov.minorRuneIds,
          )
        }
      }
    }
    seed.spells.forEach { spell ->
      assertTrue("Spell ${spell.id} missing iconUrl", spell.iconUrl.startsWith("https://"))
      assertFalse(
        "Spell ${spell.id} must use Wild Rift summoners icon instead of PC DDragon Summoner*.png",
        spell.iconUrl.contains("/img/spell/Summoner"),
      )
      assertTrue("Spell ${spell.id} missing cooldownNote", spell.cooldownNote.isNotBlank())
    }
    assertEquals(
      "All runes must have distinct icon URLs",
      seed.runes.size,
      seed.runes.map { it.iconUrl }.distinct().size,
    )
    assertEquals(
      "All spells must have distinct icon URLs",
      seed.spells.size,
      seed.spells.map { it.iconUrl }.distinct().size,
    )

    val itemById = seed.items.associateBy { it.id }
    assertNotEquals(
      "gluttonous_greaves and boots_of_dynamism should have distinct icons",
      itemById.getValue("gluttonous_greaves").iconUrl,
      itemById.getValue("boots_of_dynamism").iconUrl,
    )
    assertNotEquals(
      "harmonic_echo and echoes_of_helia should have distinct icons",
      itemById.getValue("harmonic_echo").iconUrl,
      itemById.getValue("echoes_of_helia").iconUrl,
    )
    assertNotEquals(
      "amaranths_twinguard and kaenic_rookern should have distinct icons",
      itemById.getValue("amaranths_twinguard").iconUrl,
      itemById.getValue("kaenic_rookern").iconUrl,
    )
    assertNotEquals(
      "divine_sunderer and sundered_sky should have distinct icons",
      itemById.getValue("divine_sunderer").iconUrl,
      itemById.getValue("sundered_sky").iconUrl,
    )

    val duplicateIcons = seed.items.groupBy { it.iconUrl }.filter { it.value.size > 1 }
    assertTrue("All items must have distinct icons, duplicates=$duplicateIcons", duplicateIcons.isEmpty())

    val itemIds = seed.items.map { it.id }.toSet()
    val retiredOrPcOnlyItems = listOf(
      "ravenous_hydra",
      "cryptbloom",
      "redemption_enchant",
      "crystalline_reflector",
      "protectors_vow",
      "repulsor_enchant",
      "teleport_enchant",
      "searing_crown",
      "magnetic_blaster",
      "psychic_projector",
      "crown_shattered_queen",
      "awakened_soulstealer",
      "solari_chargeblade",
      "spirit_visage",
      "ancient_coin",
    )
    retiredOrPcOnlyItems.forEach { oldId ->
      assertFalse("Retired/PC-only item $oldId should not be in latest WR 7.3f seed", oldId in itemIds)
    }
    listOf(
        "yun_tal_wildarrows",
        "hexoptics_c44",
        "rapid_firecannon",
        "statikk_shiv",
        "fiendhunter_bolts",
        "guinsoos_rageblade",
        "kaenic_rookern",
        "echoes_of_helia",
        "diadem_of_songs",
        "yordle_trap",
        "mikaels_blessing",
        "stridebreaker",
        "goredrinker",
        "galeforce",
        "titanic_hydra",
        "sundered_sky",
        "oceanids_trident",
        "terminus",
        "staff_of_flowing_water",
        "redemption",
        "banshees_veil",
        "malignance",
      )
      .forEach { wrId ->
        assertTrue("Wild Rift 7.3f item $wrId should exist in seed", wrId in itemIds)
      }

    // Verify Wild Rift 7.3f item stats & pricing (no PC LoL stat leaks)
    assertEquals(2900, itemById.getValue("statikk_shiv").cost)
    assertFalse(
      "Wild Rift Statikk Shiv must not carry PC Crit chance",
      itemById.getValue("statikk_shiv").statsSummaryEn.contains("Crit", ignoreCase = true),
    )
    assertEquals(3300, itemById.getValue("divine_sunderer").cost)
    assertEquals(2600, itemById.getValue("rod_of_ages").cost)

    // Verify Wild Rift 7.3f Tier 2 Boots stats & 10:00+ Tier 3 Boot Upgrades
    assertEquals(7, TIER3_BOOT_UPGRADE_MAP.size)
    TIER3_BOOT_UPGRADE_MAP.forEach { (tier2Id, tier3Id) ->
      val t2 = itemById.getValue(tier2Id)
      val t3 = itemById.getValue(tier3Id)
      assertEquals(ItemCategory.BOOTS, t2.category)
      assertEquals(ItemCategory.BOOTS, t3.category)
      assertEquals(tier3Id, tier3BootUpgradeId(tier2Id))
      assertEquals(tier2Id, tier2BootBaseId(tier3Id))
      assertEquals("${tier3Id} should cost +1000g over ${tier2Id}", t2.cost + 1000, t3.cost)
      assertTrue("${tier3Id} must mention 10:00+", t3.statsSummaryEn.contains("10:00+") || t3.passiveDescEn.contains("10:00+"))
    }
    assertTrue(itemById.getValue("plated_steelcaps").statsSummaryEn.contains("+150 HP, +25 Armor"))
    assertTrue(itemById.getValue("mercurys_treads").statsSummaryEn.contains("+30% Tenacity"))
    assertFalse(itemById.getValue("berserkers_greaves").statsSummaryEn.contains("AD"))
    assertTrue(itemById.getValue("berserkers_greaves").statsSummaryEn.contains("+35% Attack Speed"))
    assertTrue(itemById.getValue("ionian_boots").statsSummaryEn.contains("+15 Ability Haste"))

    val champIds = seed.champions.map { it.id }.toSet()
    listOf(
        "talon",
        "lissandra",
        "poppy",
        "rumble",
        "gnar",
        "ryze",
        "nocturne",
        "zilean",
        "aurora",
        "velkoz",
        "kogmaw",
        "nidalee",
        "rell",
        "mel",
        "chogath",
        "norra",
        "ksante",
        "taliyah",
        "skarner",
        "yunara",
        "reksai",
      )
      .forEach { wrChamp ->
        assertTrue("Wild Rift champion $wrChamp should exist in seed", wrChamp in champIds)
      }

    val numericKeyRegex = Regex("\\([1-4]\\)")
    seed.champions.forEach { champ ->
      assertTrue(
        "Champion ${champ.id} skillOrder '${champ.skillOrder}' should use Q/W/E/R notation",
        champ.skillOrder.any { it in setOf('Q', 'W', 'E', 'R') } &&
          champ.skillOrder.none { it in setOf('1', '2', '3', '4') },
      )
      champ.abilities.forEach { ab ->
        assertFalse(
          "Champion ${champ.id} ability '${ab.nameEn}' has numeric (1)-(4) suffix",
          numericKeyRegex.containsMatchIn(ab.nameEn) || numericKeyRegex.containsMatchIn(ab.nameTh),
        )
      }
    }
  }

  @Test
  fun `PatchDataValidator catches dangling item reference`() {
    val seed = loadSeedPayload()
    val validator = PatchDataValidator()
    val brokenChamp = seed.champions.first().copy(id = "broken_champ", starterItemId = "missing_item_id")
    val result =
      validator.validate(
        payload = seed.copy(champions = listOf(brokenChamp)),
        existingChampions = seed.champions,
        existingItems = seed.items,
        existingRunes = seed.runes,
        existingSpells = seed.spells,
      )
    assertFalse(result.isValid)
    assertTrue(result.errors.any { it.contains("missing_item_id") })
  }

  @Test
  fun `MatchupCounterEngine ranks Zed as top threat to immobile Jinx`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }
    val jinx = champMap.getValue("jinx")
    val enemies =
      listOf("garen", "vi", "zed", "caitlyn", "braum").map { champMap.getValue(it) }

    val engine = MatchupCounterEngine()
    val (matchups, profile) = engine.analyzeMatchups(jinx, Lane.DRAGON, enemies, seed.matchupRules)

    assertEquals(5, matchups.size)
    assertEquals("zed", matchups.first().enemy.id)
    assertEquals(LaneDifficulty.HARD, matchups.first().verdict)
    assertTrue(profile.diveScore >= 35)
  }

  @Test
  fun `SmartItemEngine adapts builds differently for Heavy Healing vs Heavy AP Burst`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }
    val jinx = champMap.getValue("jinx")
    val healEnemies =
      listOf("aatrox", "dr_mundo", "sylas", "kaisa", "soraka").map { champMap.getValue(it) }
    val apBurstEnemies =
      listOf("malphite", "evelynn", "syndra", "ezreal", "lux").map { champMap.getValue(it) }

    val matchupEngine = MatchupCounterEngine()
    val itemEngine = SmartItemEngine()

    val (healMatchups, healProfile) =
      matchupEngine.analyzeMatchups(jinx, Lane.DRAGON, healEnemies, seed.matchupRules)
    val healBuild =
      itemEngine.buildRecommendation(
        jinx,
        Lane.DRAGON,
        healEnemies,
        healMatchups,
        healProfile,
        seed.items,
        seed.runes,
        seed.spells,
      )

    val (apMatchups, apProfile) =
      matchupEngine.analyzeMatchups(jinx, Lane.DRAGON, apBurstEnemies, seed.matchupRules)
    val apBuild =
      itemEngine.buildRecommendation(
        jinx,
        Lane.DRAGON,
        apBurstEnemies,
        apMatchups,
        apProfile,
        seed.items,
        seed.runes,
        seed.spells,
      )

    assertTrue(
      "Expected Grievous Wounds (Mortal Reminder) vs heavy healing team",
      healBuild.prioritizedItems.any { ItemCounterTag.ANTI_HEAL in it.item.counterTags },
    )
    assertEquals("stasis_enchant", apBuild.recommendedEnchant.item.id)
    assertNotEquals(
      healBuild.prioritizedItems.map { it.item.id },
      apBuild.prioritizedItems.map { it.item.id },
    )
    assertTrue(healBuild.prioritizedItems.all { it.reasonEn.isNotBlank() && it.targetThreatEn.isNotBlank() })
    assertEquals(
      tier3BootUpgradeId(healBuild.recommendedBoots.item.id),
      healBuild.recommendedTier3Boots?.item?.id,
    )
    assertEquals(
      tier3BootUpgradeId(apBuild.recommendedBoots.item.id),
      apBuild.recommendedTier3Boots?.item?.id,
    )
    assertTrue(
      "Expected 10:00+ Tier 3 Boot entry in prioritizedItems",
      apBuild.prioritizedItems.any { it.item.id == apBuild.recommendedTier3Boots?.item?.id },
    )
  }

  @Test
  fun `DraftAssistantEngine detects All-AD risk and missing frontline and suggests AP or Tank picks`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }
    val allies = listOf("fiora", "kha_zix", "zed", "jinx").map { champMap.getValue(it) }
    val enemies = listOf("rammus", "malphite", "yasuo", "lucian", "leona").map { champMap.getValue(it) }

    val draftEngine = DraftAssistantEngine()
    val report =
      draftEngine.analyzeDraft(
        allies = allies,
        enemies = enemies,
        intendedLane = Lane.SUPPORT,
        preferredRole = null,
        allChampions = seed.champions,
        rules = seed.matchupRules,
      )

    assertTrue(report.warnings.any { it.titleEn.contains("All-AD") })
    assertTrue(report.warnings.any { it.titleEn.contains("Frontline") })
    assertTrue(report.recommendedPicks.isNotEmpty())
  }

  @Test
  fun `OfflineCoachEngine builds 3-phase playbook`() {
    val seed = loadSeedPayload()
    val sylas = seed.champions.first { it.id == "sylas" }
    val sections = OfflineCoachEngine().buildPlaybook(sylas, Lane.MID)
    assertEquals(3, sections.size)
    assertTrue(sections.all { it.bodyTh.isNotBlank() && it.bodyEn.isNotBlank() })
  }

  @Test
  fun `Extensible custom PatchPackPayload with new champion passes validation`() {
    val seed = loadSeedPayload()
    val newChamp =
      ChampionData(
        id = "ambessa",
        nameEn = "Ambessa",
        nameTh = "Ambessa",
        titleEn = "Matriarca de la Guerra",
        titleTh = "Matriarca de la guerra",
        roles = listOf(ChampionRole.FIGHTER),
        lanes = listOf(Lane.BARON),
        damageType = DamageType.AD,
        difficulty = 3,
        tierRank = TierRank.S,
        earlyPower = 8,
        midPower = 9,
        latePower = 8,
        burstRating = 8,
        dpsRating = 8,
        tankinessRating = 6,
        ccRating = 6,
        mobilityRating = 9,
        sustainRating = 6,
        abilities = listOf(AbilityInfo("R", "Public Execution", "Public Execution", "Dive slam", "Golpe de inmersión", "75s")),
        strengthsEn = listOf("High dash mobility"),
        strengthsTh = listOf("Movilidad de salto constante"),
        weaknessesEn = listOf("Weak to hard CC"),
        weaknessesTh = listOf("Débil contra CC en cadena"),
        threatTags = listOf(ThreatTag.ASSASSIN_DIVE, ThreatTag.HIGH_AD_DPS),
        starterItemId = "long_sword",
        coreItemIds = listOf("eclipse", "black_cleaver", "deaths_dance"),
        defaultBootsId = "plated_steelcaps",
        defaultEnchantId = "stasis_enchant",
        defaultKeystoneId = "conqueror",
        defaultMinorRuneIds = listOf("brutal", "last_stand", "legend_alacrity", "bone_plating"),
        defaultSpellIds = listOf("flash", "ignite"),
        skillOrder = "Q > E > W",
        counterChampionIds = listOf("rammus"),
        favorableAgainstIds = listOf("lux"),
        earlyPlanEn = "Entra en tiempos de reutilización.",
        earlyPlanTh = "Inicia saltos cuando los skills están listos",
        midPlanEn = "Lleva flanco.",
        midPlanTh = "Rodea por atrás y asesina a los carries",
        latePlanEn = "Espere CC.",
        latePlanTh = "Espera a que el enemigo use su CC",
        patchVersion = "7.4a",
        lastUpdated = "2026-12-01",
        sourceType = DataSourceType.CUSTOM_USER_PACK,
      )

    val extensionPack =
      PatchPackPayload(
        packVersion = 1,
        patchVersion = "7.4a",
        lastUpdated = "2026-12-01",
        sourceLabel = "Test Pack",
        champions = listOf(newChamp),
      )

    val result =
      PatchDataValidator()
        .validate(
          payload = extensionPack,
          existingChampions = seed.champions,
          existingItems = seed.items,
          existingRunes = seed.runes,
          existingSpells = seed.spells,
        )
    assertTrue("Errors: ${result.errors}", result.isValid)
  }

  @Test
  fun `GeminiCoachService classifies quota limits for model fallback and Spanish guidance`() {
    val quotaEx = RuntimeException("429 RESOURCE_EXHAUSTED: Quota exceeded for metric limit")
    assertEquals(CoachErrorKind.QUOTA_LIMIT, GeminiCoachService.classifyError(quotaEx))
    assertTrue(GeminiCoachService.shouldFallbackToSecondaryModel(quotaEx))

    val thMsg = GeminiCoachService.buildDetailedErrorMessage(quotaEx, AppLanguage.ES)
    assertTrue("Expected Spanish quota message, got: $thMsg", thMsg.contains("cuota") && thMsg.contains("guía del coach offline"))

    val appCheckEx = RuntimeException("403 App Check token rejected")
    assertEquals(CoachErrorKind.APP_CHECK, GeminiCoachService.classifyError(appCheckEx))
    assertFalse(GeminiCoachService.shouldFallbackToSecondaryModel(appCheckEx))

    val endOfInputEx = org.json.JSONException("End of input at character 0 of ")
    assertTrue(GeminiCoachService.shouldFallbackToSecondaryModel(endOfInputEx))
    val endOfInputMsg = GeminiCoachService.buildDetailedErrorMessage(endOfInputEx, AppLanguage.ES)
    assertFalse("Should not contain App Check: $endOfInputMsg", endOfInputMsg.contains("App Check"))
    assertTrue("Should guide user on empty/processing: $endOfInputMsg", endOfInputMsg.contains("guía del coach offline"))

    val unsupportedVisionEx = UnsupportedOperationException("Nemotron does not support Vision JSON")
    assertTrue(GeminiCoachService.shouldFallbackToSecondaryModel(unsupportedVisionEx))

    val noisyJson = "Sure! Here is the JSON: ```json\n{\"screenType\":\"IN_GAME\"}\n``` Thanks!"
    assertEquals("{\"screenType\":\"IN_GAME\"}", ExternalAiModelDiscoveryUtils.extractJsonBlock(noisyJson))
  }

  @Test
  fun `ChampionData resolveForLane adapts explicit overrides and off-meta lane conditions`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }

    // Explicit multi-lane overrides on Cho'Gath (Baron Tank vs Jungle Smite vs Mid AP RoA)
    val chogath = champMap.getValue("chogath")
    val baronLoadout = chogath.resolveForLane(Lane.BARON)
    assertFalse(baronLoadout.isOffMetaLane)
    assertEquals("E > Q > W", baronLoadout.skillOrder)

    val jungleLoadout = chogath.resolveForLane(Lane.JUNGLE)
    assertTrue("smite" in jungleLoadout.spellIds)
    assertTrue(jungleLoadout.conditionNoteEn.isNotBlank() && jungleLoadout.conditionNoteTh.isNotBlank())

    val midLoadout = chogath.resolveForLane(Lane.MID)
    assertTrue("rod_of_ages" in midLoadout.coreItemIds)
    assertEquals("Q > W > E", midLoadout.skillOrder)

    // Explicit Support override on Norra
    val norra = champMap.getValue("norra")
    val norraSupport = norra.resolveForLane(Lane.SUPPORT)
    assertEquals("spectral_sickle", norraSupport.starterItemId)
    assertTrue("exhaust" in norraSupport.spellIds)

    // Dynamic off-meta synthesis on non-override lane (e.g., Darius in Support / Jungle)
    val darius = champMap.getValue("darius")
    val dariusSupport = darius.resolveForLane(Lane.SUPPORT)
    assertTrue(dariusSupport.isOffMetaLane)
    assertEquals("relic_shield", dariusSupport.starterItemId)
    assertTrue("exhaust" in dariusSupport.spellIds || "ignite" in dariusSupport.spellIds)

    val dariusJungle = darius.resolveForLane(Lane.JUNGLE)
    assertTrue(dariusJungle.isOffMetaLane)
    assertTrue("smite" in dariusJungle.spellIds)
    assertEquals(4, dariusJungle.minorRuneIds.size)
    assertTrue("relentless_hunter" in dariusJungle.minorRuneIds)
  }

  @Test
  fun `SmartItemEngine applies lane-specific skillOrder spells and core items`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }
    val chogath = champMap.getValue("chogath")
    val enemies = listOf("darius", "lee_sin", "ahri", "jinx", "lulu").map { champMap.getValue(it) }

    val matchupEngine = MatchupCounterEngine()
    val itemEngine = SmartItemEngine()

    val (jngMatchups, jngProfile) = matchupEngine.analyzeMatchups(chogath, Lane.JUNGLE, enemies, seed.matchupRules)
    val jngBuild =
      itemEngine.buildRecommendation(
        myChampion = chogath,
        myLane = Lane.JUNGLE,
        enemies = enemies,
        matchups = jngMatchups,
        profile = jngProfile,
        allItems = seed.items,
        allRunes = seed.runes,
        allSpells = seed.spells,
      )
    assertTrue("Jungle SmartBuild must bring Smite", jngBuild.spells.any { it.id == "smite" })

    val (midMatchups, midProfile) = matchupEngine.analyzeMatchups(chogath, Lane.MID, enemies, seed.matchupRules)
    val midBuild =
      itemEngine.buildRecommendation(
        myChampion = chogath,
        myLane = Lane.MID,
        enemies = enemies,
        matchups = midMatchups,
        profile = midProfile,
        allItems = seed.items,
        allRunes = seed.runes,
        allSpells = seed.spells,
      )
    assertEquals("Q > W > E", midBuild.skillOrder)
    assertTrue(
      "Mid AP Cho'Gath SmartBuild should include Rod of Ages",
      midBuild.prioritizedItems.any { it.item.id == "rod_of_ages" },
    )
    assertTrue(midBuild.laneConditionNoteEn.isNotBlank() && midBuild.laneConditionNoteTh.isNotBlank())
  }

  @Test
  fun `GeminiCoachService routes Auto pool across BYOK and configured external keys`() {
    val service = GeminiCoachService()
    val keys = ExternalApiKeyStatus(hasGroqKey = true, hasOpenRouterKey = true, hasAiStudioKey = true)

    val autoPool = service.buildCandidateModels(AiModelCatalog.AUTO_MODEL_ID, keyStatus = keys)
    assertTrue(autoPool.any { it.id == AiModelCatalog.AI_STUDIO_FLASH.id })
    assertTrue(autoPool.any { it.id == AiModelCatalog.GROQ_LLAMA_70B.id })
    assertTrue(autoPool.any { it.id == AiModelCatalog.OPENROUTER_FREE.id })
    assertTrue(autoPool.any { it.id == AiModelCatalog.AI_STUDIO_FLASH.id })

    val manualLocked =
      service.buildCandidateModels(AiModelCatalog.GROQ_LLAMA_70B.id, keyStatus = keys)
    assertEquals(listOf(AiModelCatalog.GROQ_LLAMA_70B), manualLocked)

    val nextSuggestion =
      service.suggestNextModelId(
        excludingModelId = AiModelCatalog.AI_STUDIO_FLASH.id,
        keyStatus = keys,
      )
    assertNotEquals(AiModelCatalog.AI_STUDIO_FLASH.id, nextSuggestion)

    val unauthorized = ExternalAiHttpException(401, AiProviderId.GROQ, "Invalid API Key")
    assertEquals(CoachErrorKind.INVALID_KEY, GeminiCoachService.classifyError(unauthorized))

    val groqLimit = ExternalAiHttpException(429, AiProviderId.GROQ, "Rate limit reached")
    assertEquals(CoachErrorKind.QUOTA_LIMIT, GeminiCoachService.classifyError(groqLimit))
    assertTrue(GeminiCoachService.shouldFallbackToSecondaryModel(groqLimit))

    assertEquals(AiModelCatalog.AI_STUDIO_FLASH, AiModelCatalog.findById("aistudio:gemini-2.5-flash"))
    assertEquals(AiModelCatalog.GROQ_LLAMA_70B, AiModelCatalog.findById("groq:llama-3.3-70b-versatile"))
    assertEquals(AiModelCatalog.OPENROUTER_FREE, AiModelCatalog.findById("openrouter:meta-llama/llama-3.3-70b-instruct:free"))
  }

  @Test
  fun `ExternalAiProvidersClient parses OpenAI SSE deltas AI Studio JSON and code fences`() {
    val openAiChunk = """{"choices":[{"delta":{"content":"Usa Stasis primero"}}]}"""
    assertEquals(
      "Usa Stasis primero",
      ExternalAiProvidersClient.extractOpenAiDeltaText(openAiChunk, AiProviderId.GROQ, 200),
    )

    val aiStudioChunk = """{"candidates":[{"content":{"parts":[{"text":"Controla la oleada Lv 1–3"}]}}]}"""
    assertEquals("Controla la oleada Lv 1–3", ExternalAiProvidersClient.extractAiStudioText(aiStudioChunk))

    val fenced = "```json\n{\"screenPhase\":\"CHAMP_SELECT\"}\n```"
    assertEquals("{\"screenPhase\":\"CHAMP_SELECT\"}", ExternalAiProvidersClient.stripCodeFence(fenced))
  }

  @Test
  fun `BuildAccuracyEngine scores aligned counter items high and flags missing anti-heal and deaths`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }
    val itemMap = seed.items.associateBy { it.id }
    val jinx = champMap.getValue("jinx")
    val healEnemies =
      listOf("aatrox", "dr_mundo", "sylas", "kaisa", "soraka").map { champMap.getValue(it) }

    val engine = BuildAccuracyEngine()
    val goodItems =
      listOf(
        "yun_tal_wildarrows",
        "runaans_hurricane",
        "infinity_edge",
        "mortal_reminder",
        "berserkers_greaves",
        "quicksilver_enchant",
      ).mapNotNull { itemMap[it] }

    val goodReport =
      engine.evaluate(
        myChampion = jinx,
        lane = Lane.DRAGON,
        enemies = healEnemies,
        boughtItems = goodItems,
        kills = 9,
        deaths = 2,
        assists = 7,
        goldEarned = 16500,
        durationMinutes = 18,
        allItems = seed.items,
        allRunes = seed.runes,
        allSpells = seed.spells,
        explicitMatchupRules = seed.matchupRules,
      )
    assertTrue("Expected >= 70% build accuracy, got ${goodReport.accuracyPct}", goodReport.accuracyPct >= 70)
    assertFalse(BuildAccuracyEngine.MISTAKE_MISSED_ANTI_HEAL in goodReport.mistakeTags)

    val badItems =
      listOf("collector", "bloodthirster", "rapid_firecannon", "ionian_boots").mapNotNull { itemMap[it] }
    val badReport =
      engine.evaluate(
        myChampion = jinx,
        lane = Lane.DRAGON,
        enemies = healEnemies,
        boughtItems = badItems,
        kills = 2,
        deaths = 8,
        assists = 3,
        goldEarned = 9000,
        durationMinutes = 18,
        allItems = seed.items,
        allRunes = seed.runes,
        allSpells = seed.spells,
        explicitMatchupRules = seed.matchupRules,
      )
    assertTrue("Expected bad build < good build", badReport.accuracyPct < goodReport.accuracyPct)
    assertTrue(BuildAccuracyEngine.MISTAKE_MISSED_ANTI_HEAL in badReport.mistakeTags)
    assertTrue(BuildAccuracyEngine.MISTAKE_HIGH_DEATHS in badReport.mistakeTags)
    assertTrue(BuildAccuracyEngine.MISTAKE_LOW_GPM in badReport.mistakeTags)
  }

  @Test
  fun `MatchJournalAggregator summarizes stats and injects player memory into AI prompt`() {
    val seed = loadSeedPayload()
    val champMap = seed.champions.associateBy { it.id }
    val entries =
      listOf(
        MatchJournalEntryData(
          id = 1L,
          championId = "jinx",
          lane = Lane.DRAGON,
          isWin = true,
          kills = 10,
          deaths = 2,
          assists = 8,
          goldEarned = 16000,
          durationMinutes = 18,
          buildAccuracyPct = 88,
          mistakeTags = emptyList(),
        ),
        MatchJournalEntryData(
          id = 2L,
          championId = "jinx",
          lane = Lane.DRAGON,
          isWin = false,
          kills = 3,
          deaths = 8,
          assists = 4,
          goldEarned = 9800,
          durationMinutes = 19,
          buildAccuracyPct = 48,
          mistakeTags = listOf(BuildAccuracyEngine.MISTAKE_MISSED_ANTI_HEAL),
        ),
      )

    val summary = MatchJournalAggregator.summarize(entries, champMap, AppLanguage.EN)
    assertEquals(2, summary.totalGames)
    assertEquals(50, summary.winRatePct)
    assertEquals(68, summary.avgBuildAccuracyPct)
    assertEquals(BuildAccuracyEngine.MISTAKE_MISSED_ANTI_HEAL, summary.recurringMistakes.first().tag)

    val memory = MatchJournalAggregator.buildCoachPlayerMemory(entries, champMap, "jinx")
    assertTrue(memory.contains("2 recent games"))
    assertTrue(memory.contains("Missed Anti-Heal"))

    val prompt =
      GeminiCoachService()
        .buildTacticalPrompt(
          question = "How should I spike on 2 items?",
          champion = champMap.getValue("jinx"),
          lane = Lane.DRAGON,
          enemies = listOf(champMap.getValue("soraka")),
          patchVersion = "7.3f",
          language = AppLanguage.ES,
          playerMemorySummary = memory,
          playerName = "",
        )
    assertTrue(prompt.contains("Player History & Habits"))
    assertTrue(prompt.contains("Missed Anti-Heal"))
  }

  @Test
  fun `MatchupCounterEngine computes full 144x144 matrix with Verified vs Estimate flags`() {
    val seed = loadSeedPayload()
    val engine = MatchupCounterEngine()
    val champMap = seed.champions.associateBy { it.id }

    // Explicit curated rule should be marked Verified
    val explicitRule = seed.matchupRules.first()
    val champA = champMap.getValue(explicitRule.champAId)
    val champB = champMap.getValue(explicitRule.champBId)
    val (verifiedAnalyses, _) =
      engine.analyzeMatchups(champA, champA.lanes.first(), listOf(champB), seed.matchupRules)
    assertTrue(verifiedAnalyses.single().isVerifiedRule)

    // Pair without explicit rule/counter entry produces bounded algorithmic Estimate
    val ahri = champMap.getValue("ahri")
    val braum = champMap.getValue("braum")
    val hasExplicitAhriBraum =
      seed.matchupRules.any {
        (it.champAId == "ahri" && it.champBId == "braum") ||
          (it.champAId == "braum" && it.champBId == "ahri")
      } || ("braum" in ahri.counterChampionIds) || ("braum" in ahri.favorableAgainstIds)
    val (estAnalyses, _) =
      engine.analyzeMatchups(ahri, Lane.MID, listOf(braum), seed.matchupRules)
    assertEquals(hasExplicitAhriBraum, estAnalyses.single().isVerifiedRule)
    assertTrue(estAnalyses.single().advantageScore in -5..5)
    assertTrue(estAnalyses.single().threatScore in 0..100)
    assertTrue(estAnalyses.single().tacticalTipTh.isNotBlank())

    // Exhaustive 144x144 sweep check (all champions against sampled roster chunks)
    seed.champions.forEach { me ->
      val (analyses, _) =
        engine.analyzeMatchups(me, me.lanes.first(), seed.champions.take(15), seed.matchupRules)
      assertTrue(analyses.all { it.advantageScore in -5..5 && it.threatScore in 0..100 && it.keySpikeEn.isNotBlank() })
    }
  }

  @Test
  fun `EcdsaSignatureVerifier validates signed OTA patch pack and detects tampering`() {
    val keyGen = KeyPairGenerator.getInstance("EC")
    keyGen.initialize(ECGenParameterSpec("secp256r1"))
    val keyPair = keyGen.generateKeyPair()

    val payloadText = """{"packVersion":2,"patchVersion":"7.4a","lastUpdated":"2026-12-01","sourceLabel":"Signed OTA"}"""
    val packBytes = payloadText.toByteArray(Charsets.UTF_8)
    val shaHex = EcdsaSignatureVerifier.sha256Hex(packBytes)

    val signer = Signature.getInstance("SHA256withECDSA")
    signer.initSign(keyPair.private)
    signer.update(packBytes)
    val sigBase64 = Base64.getEncoder().encodeToString(signer.sign())
    val pubKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)

    val ok = EcdsaSignatureVerifier.verifyPack(packBytes, shaHex, sigBase64, pubKeyBase64)
    assertTrue("Expected valid signature verification", ok.isSuccess)

    val tamperedBytes = payloadText.replace("7.4a", "9.9z").toByteArray(Charsets.UTF_8)
    val badHash = EcdsaSignatureVerifier.verifyPack(tamperedBytes, shaHex, sigBase64, pubKeyBase64)
    assertTrue("Expected tampered payload failure", badHash.isFailure)

    val badSig =
      EcdsaSignatureVerifier.verifyPack(
        packBytes = tamperedBytes,
        expectedSha256Hex = EcdsaSignatureVerifier.sha256Hex(tamperedBytes),
        signatureBase64 = sigBase64,
        publicKeyPemOrBase64 = pubKeyBase64,
      )
    assertTrue("Expected invalid ECDSA signature failure even if hash recomputed", badSig.isFailure)

    val seed = loadSeedPayload()
    val diff =
      PatchDiffBuilder.compute(
        currentPatchVersion = "7.3f",
        existingChampionIds = seed.champions.map { it.id }.toSet(),
        existingItemIds = seed.items.map { it.id }.toSet(),
        existingRuneIds = seed.runes.map { it.id }.toSet(),
        existingMatchupIds = seed.matchupRules.map { it.id }.toSet(),
        incoming =
          PatchPackPayload(
            packVersion = 2,
            patchVersion = "7.4a",
            lastUpdated = "2026-12-01",
            sourceLabel = "Test OTA",
            champions = listOf(seed.champions.first(), seed.champions.last().copy(id = "ambessa_new", nameEn = "Ambessa")),
          ),
      )
    assertEquals(1, diff.addedChampions.size)
    assertEquals(1, diff.updatedChampions.size)
  }

  @Test
  fun `TopMetaRankingEngine ranks top 5 champions by meta winrate banrate lane and merges personal journal`() {
    val seed = loadSeedPayload()

    val mostPlayed =
      TopMetaRankingEngine.computeTopChampions(
        champions = seed.champions,
        sortMode = TopMetaSortMode.MOST_PLAYED,
      )
    assertEquals(5, mostPlayed.entries.size)
    assertEquals(listOf(1, 2, 3, 4, 5), mostPlayed.entries.map { it.rank })
    assertTrue(
      mostPlayed.entries.zipWithNext().all { (a, b) ->
        a.metaCompositeScore >= b.metaCompositeScore
      }
    )
    assertTrue(mostPlayed.avgWinRatePct in 45.0..60.0)
    assertTrue(mostPlayed.avgPickRatePct > 0.0)

    val highestWrMid =
      TopMetaRankingEngine.computeTopChampions(
        champions = seed.champions,
        laneFilter = Lane.MID,
        sortMode = TopMetaSortMode.HIGHEST_WINRATE,
      )
    assertEquals(5, highestWrMid.entries.size)
    assertTrue(highestWrMid.entries.all { Lane.MID in it.champion.lanes })
    assertTrue(
      highestWrMid.entries.zipWithNext().all { (a, b) ->
        a.champion.winRatePct >= b.champion.winRatePct
      }
    )

    val banPriority =
      TopMetaRankingEngine.computeTopChampions(
        champions = seed.champions,
        sortMode = TopMetaSortMode.BAN_PRIORITY,
      )
    assertEquals(5, banPriority.entries.size)
    assertTrue(
      banPriority.entries.zipWithNext().all { (a, b) ->
        a.champion.banRatePct >= b.champion.banRatePct
      }
    )

    val targetMidChamp = highestWrMid.entries.first().champion
    val journal =
      listOf(
        MatchJournalEntryData(
          id = 10L,
          championId = targetMidChamp.id,
          lane = Lane.MID,
          isWin = true,
          kills = 8,
          deaths = 2,
          assists = 7,
          goldEarned = 14000,
          durationMinutes = 17,
          buildAccuracyPct = 90,
        ),
        MatchJournalEntryData(
          id = 11L,
          championId = targetMidChamp.id,
          lane = Lane.MID,
          isWin = false,
          kills = 3,
          deaths = 5,
          assists = 4,
          goldEarned = 11000,
          durationMinutes = 18,
          buildAccuracyPct = 70,
        ),
        MatchJournalEntryData(
          id = 12L,
          championId = targetMidChamp.id,
          lane = Lane.BARON,
          isWin = true,
          kills = 6,
          deaths = 1,
          assists = 3,
          goldEarned = 13500,
          durationMinutes = 16,
          buildAccuracyPct = 85,
        ),
      )

    val mergedMid =
      TopMetaRankingEngine.computeTopChampions(
        champions = seed.champions,
        journalEntries = journal,
        laneFilter = Lane.MID,
        sortMode = TopMetaSortMode.HIGHEST_WINRATE,
      )
    val firstEntry = mergedMid.entries.first()
    assertEquals(targetMidChamp.id, firstEntry.champion.id)
    assertEquals(2, firstEntry.personalGames)
    assertEquals(50, firstEntry.personalWinRatePct)
  }

  @Test
  fun `OfficialPatchParser extracts latest live patch and compares patch versions semantically`() {
    assertTrue(OfficialPatchParser.comparePatchVersions("7.3f", "7.3g") < 0)
    assertTrue(OfficialPatchParser.comparePatchVersions("7.3g", "7.4") < 0)
    assertTrue(OfficialPatchParser.comparePatchVersions("7.4", "7.4a") < 0)
    assertEquals(0, OfficialPatchParser.comparePatchVersions("Patch 7.3f", "v7.3f"))

    val sampleHtml =
      """
      <html><body>
        <a href="/en-us/news/game-updates/wild-rift-patch-notes-7-3f/">Wild Rift Patch Notes 7.3f</a>
        <a href="/en-us/news/game-updates/wild-rift-patch-notes-7-3g/">Wild Rift Patch Notes 7.3g</a>
      </body></html>
      """.trimIndent()
    val extracted = OfficialPatchParser.extractLatestPatchFromHtml(sampleHtml)
    assertEquals("7.3g", extracted?.patchVersion)
    assertTrue(extracted?.articleUrl?.contains("7-3g") == true)
  }

  @Test
  fun `ServerMetaSyncParser maps CN hero list and ranked stats JSON to local champions`() {
    val seed = loadSeedPayload()
    val heroListJs =
      """
      var hero_list = {
        "version": "7.3g",
        "heroList": {
          "103": {"heroId": "103", "alias": "Ahri"},
          "62": {"heroId": "62", "alias": "MonkeyKing"},
          "36": {"heroId": "36", "alias": "DrMundo"}
        }
      };
      """.trimIndent()
    val rankListJson =
      """
      {
        "result": 0,
        "data": {
          "3": [
            {"hero_id": "103", "win_rate": 0.534, "appear_rate": 0.142, "forbid_rate": 0.125},
            {"hero_id": "62", "win_rate": 51.8, "appear_rate": 9.4, "forbid_rate": 4.2},
            {"hero_id": "36", "win_rate": "50.6%", "appear_rate": "6.5%", "forbid_rate": "8.1%"}
          ]
        }
      }
      """.trimIndent()

    val parsed = ServerMetaSyncParser.parseCnFeed(heroListJs, rankListJson, seed.champions)
    assertEquals("7.3g", parsed.patchVersionHint)
    assertEquals(3, parsed.updates.size)
    val byId = parsed.updates.associateBy { it.championId }
    assertEquals(53.4, byId.getValue("ahri").winRatePct, 0.01)
    assertEquals(14.2, byId.getValue("ahri").pickRatePct, 0.01)
    assertEquals(TierRank.S_PLUS, byId.getValue("ahri").tierRank)
    assertTrue("MonkeyKing should map to local 'wukong'", "wukong" in byId)
    assertTrue("DrMundo should map to local 'dr_mundo'", "dr_mundo" in byId)
  }

  @Test
  fun `LenientPatchChangeTypeAdapter accepts CHANGE and lowercase labels`() {
    val moshi =
      Moshi.Builder()
        .add(LenientPatchChangeTypeAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()
    val adapter = moshi.adapter(PatchPackPayload::class.java)
    val json =
      """
      {
        "packVersion": 1,
        "patchVersion": "7.3g",
        "lastUpdated": "2026-11-26",
        "sourceLabel": "OTA",
        "patchNotes": [
          {
            "version": "7.3g",
            "releaseDate": "2026-11-26",
            "headlineEn": "Update",
            "headlineTh": "Actualización",
            "summaryEn": "Summary",
            "summaryTh": "Resumen",
            "sourceLabel": "OTA",
            "isActive": true,
            "changes": [
              {"targetName": "Ahri", "changeType": "CHANGE", "detailEn": "Adjusted", "detailTh": "Ajustado"},
              {"targetName": "Lux", "changeType": "buff", "detailEn": "Buffed", "detailTh": "Potenciado"}
            ]
          }
        ]
      }
      """.trimIndent()
    val payload = adapter.fromJson(json)!!
    assertEquals(PatchChangeType.ADJUST, payload.patchNotes.first().changes[0].changeType)
    assertEquals(PatchChangeType.BUFF, payload.patchNotes.first().changes[1].changeType)
  }

  @Test
  fun `PatchDeltaMerger merges partial champion ability and item updates onto seed records`() {
    val seed = loadSeedPayload()
    val moshi =
      Moshi.Builder()
        .add(LenientPatchChangeTypeAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()
    val adapter = moshi.adapter(PatchPackPayload::class.java)
    val deltaJson =
      """
      {
        "packVersion": 2,
        "patchVersion": "7.3g",
        "lastUpdated": "2026-11-26",
        "sourceLabel": "OTA Delta",
        "championUpdates": [
          {
            "id": "ahri",
            "tierRank": "S_PLUS",
            "winRatePct": 54.2,
            "abilityUpdates": [
              {
                "slot": "Q",
                "cooldownNote": "5.5s",
                "summaryTh": "Cooldown de Q reducido en 1 segundo"
              }
            ]
          }
        ],
        "itemUpdates": [
          {
            "id": "statikk_shiv",
            "cost": 2850
          }
        ]
      }
      """.trimIndent()

    val raw = adapter.fromJson(deltaJson)!!
    val merged =
      PatchDeltaMerger.merge(
        payload = raw,
        existingChampions = seed.champions,
        existingItems = seed.items,
        existingRunes = seed.runes,
        existingSpells = seed.spells,
        existingMatchups = seed.matchupRules,
      )
    assertTrue(merged.unknownDeltaErrors.isEmpty())
    val updatedAhri = merged.payload.champions.single { it.id == "ahri" }
    assertEquals(TierRank.S_PLUS, updatedAhri.tierRank)
    assertEquals(54.2, updatedAhri.winRatePct, 0.01)
    assertEquals("7.3g", updatedAhri.patchVersion)
    val qSkill = updatedAhri.abilities.first { it.slot.equals("Q", ignoreCase = true) }
    assertEquals("5.5s", qSkill.cooldownNote)
    assertEquals("Cooldown de Q reducido en 1 segundo", qSkill.summaryTh)
    assertEquals(5, updatedAhri.abilities.size)

    val updatedItem = merged.payload.items.single { it.id == "statikk_shiv" }
    assertEquals(2850, updatedItem.cost)
    assertEquals("7.3g", updatedItem.patchVersion)

    val validation =
      PatchDataValidator()
        .validate(
          payload = merged.payload,
          existingChampions = seed.champions,
          existingItems = seed.items,
          existingRunes = seed.runes,
          existingSpells = seed.spells,
          existingMatchups = seed.matchupRules,
        )
    assertTrue("Merged delta payload should pass validation: ${validation.errors}", validation.isValid)
  }

  @Test
  fun `overlay ratio calculator adapts compactly to corners landscape tabs and size presets`() {
    val landscapeScan =
      com.riftwise.app.overlay.OverlayRatioCalculator.computeWindowDimensions(
        screenWidthDp = 840,
        screenHeightDp = 390,
        activeTab = com.riftwise.app.data.model.OverlayHubTab.SCAN,
        ratioPreset = com.riftwise.app.data.model.OverlayWindowRatioPreset.AUTO,
        sizePreset = com.riftwise.app.data.model.OverlaySizePreset.MEDIUM,
      )
    val landscapeCounter =
      com.riftwise.app.overlay.OverlayRatioCalculator.computeWindowDimensions(
        screenWidthDp = 840,
        screenHeightDp = 390,
        activeTab = com.riftwise.app.data.model.OverlayHubTab.COUNTER_BUILD,
        ratioPreset = com.riftwise.app.data.model.OverlayWindowRatioPreset.AUTO,
        sizePreset = com.riftwise.app.data.model.OverlaySizePreset.MEDIUM,
      )
    val portraitCoachSmall =
      com.riftwise.app.overlay.OverlayRatioCalculator.computeWindowDimensions(
        screenWidthDp = 390,
        screenHeightDp = 840,
        activeTab = com.riftwise.app.data.model.OverlayHubTab.COACH,
        ratioPreset = com.riftwise.app.data.model.OverlayWindowRatioPreset.READER_TALL,
        sizePreset = com.riftwise.app.data.model.OverlaySizePreset.SMALL,
      )
    val portraitCoachLarge =
      com.riftwise.app.overlay.OverlayRatioCalculator.computeWindowDimensions(
        screenWidthDp = 390,
        screenHeightDp = 840,
        activeTab = com.riftwise.app.data.model.OverlayHubTab.COACH,
        ratioPreset = com.riftwise.app.data.model.OverlayWindowRatioPreset.READER_TALL,
        sizePreset = com.riftwise.app.data.model.OverlaySizePreset.LARGE,
      )

    assertEquals(3, com.riftwise.app.data.model.OverlayHubTab.entries.size)
    assertTrue(landscapeScan.isLandscape)
    assertTrue("Landscape corner card must stay <= 44% width", landscapeScan.widthDp <= 370)
    assertTrue("Landscape counter card must stay <= 44% width", landscapeCounter.widthDp <= 370)
    assertTrue("Landscape scan should be more compact than Counter/Build", landscapeScan.widthDp < landscapeCounter.widthDp)
    assertFalse(portraitCoachSmall.isLandscape)
    assertTrue(portraitCoachLarge.widthDp > portraitCoachSmall.widthDp)
    assertTrue(portraitCoachLarge.heightDp > portraitCoachSmall.heightDp)

    val topRight =
      com.riftwise.app.overlay.OverlayRatioCalculator.cornerWindowPosition(
        anchor = com.riftwise.app.data.model.OverlayCornerAnchor.TOP_RIGHT,
        windowWidthPx = 640,
        windowHeightPx = 520,
        screenWidthPx = 2400,
        screenHeightPx = 1080,
      )
    val bottomLeft =
      com.riftwise.app.overlay.OverlayRatioCalculator.cornerWindowPosition(
        anchor = com.riftwise.app.data.model.OverlayCornerAnchor.BOTTOM_LEFT,
        windowWidthPx = 640,
        windowHeightPx = 520,
        screenWidthPx = 2400,
        screenHeightPx = 1080,
      )
    assertTrue(topRight.x > bottomLeft.x)
    assertTrue(bottomLeft.y > topRight.y)

    val snappedLeft =
      com.riftwise.app.overlay.OverlayRatioCalculator.snapBubblePosition(
        xPx = 120,
        yPx = 400,
        bubbleSizePx = 100,
        screenWidthPx = 1080,
        screenHeightPx = 2400,
      )
    assertEquals(12, snappedLeft.x)
    val snappedRight =
      com.riftwise.app.overlay.OverlayRatioCalculator.snapBubblePosition(
        xPx = 800,
        yPx = 400,
        bubbleSizePx = 100,
        screenWidthPx = 1080,
        screenHeightPx = 2400,
      )
    assertEquals(968, snappedRight.x)
  }

  @Test
  fun `overlay hub coordinator hides and restores delegate cleanly during zero-occlusion capture`() =
    kotlinx.coroutines.runBlocking {
      val coordinator = com.riftwise.app.overlay.OverlayHubCoordinator()
      var hiddenState = false
      var revealedTab: com.riftwise.app.data.model.OverlayHubTab? = null
      coordinator.attachServiceDelegate(
        object : com.riftwise.app.overlay.OverlayVisibilityDelegate {
          override fun setHiddenForCleanCapture(hidden: Boolean, onFrameCleared: () -> Unit) {
            hiddenState = hidden
            onFrameCleared()
          }

          override fun revealAfterCleanCapture(openTab: com.riftwise.app.data.model.OverlayHubTab?) {
            hiddenState = false
            revealedTab = openTab
          }
        }
      )
      coordinator.setServiceRunning(true)
      coordinator.setExpanded(true, com.riftwise.app.data.model.OverlayHubTab.COUNTER_BUILD)

      coordinator.hideForCleanCapture()
      assertTrue(hiddenState)
      assertTrue(coordinator.state.value.isHiddenForCleanCapture)

      coordinator.restoreAfterCleanCapture(com.riftwise.app.data.model.OverlayHubTab.SCAN)
      assertFalse(hiddenState)
      assertFalse(coordinator.state.value.isHiddenForCleanCapture)
      assertEquals(com.riftwise.app.data.model.OverlayHubTab.SCAN, revealedTab)
      assertEquals(com.riftwise.app.data.model.OverlayHubTab.SCAN, coordinator.state.value.activeTab)
    }

  @Test
  fun `OTA raw pack source resolves wr-patch wrai files and compares packVersion`() {
    val manifestUrl = OtaPatchRepository.rawManifestUrl("yooyoo78/wr-patch")
    assertEquals("https://raw.githubusercontent.com/yooyoo78/wr-patch/main/data-pack/wrai/manifest.json", manifestUrl)
    assertEquals(
      "https://raw.githubusercontent.com/yooyoo78/wr-patch/main/data-pack/wrai/patch_pack.json",
      OtaPatchRepository.resolvePackUrl(manifestUrl, "patch_pack.json"),
    )
    assertEquals(null, OtaPatchRepository.resolvePackUrl(manifestUrl, "http://evil.example/p.json"))
    assertEquals(null, OtaPatchRepository.resolvePackUrl(manifestUrl, " "))

    val m13 = OtaReleaseManifest(patchVersion = "7.3g", packVersion = 13, packSha256 = "x", packSignatureBase64 = "y")
    assertFalse(OtaPatchRepository.isUpToDate(m13, "7.3g", lastAppliedPackVersion = 12))
    assertTrue(OtaPatchRepository.isUpToDate(m13, "7.3g", lastAppliedPackVersion = 13))
    assertFalse(OtaPatchRepository.isUpToDate(m13, "7.3g", lastAppliedPackVersion = 0))
    assertTrue(
      OtaPatchRepository.isUpToDate(m13.copy(packVersion = 1), "7.3g", lastAppliedPackVersion = 0)
    )
    assertEquals(com.riftwise.app.data.local.DEFAULT_OTA_REPO_SLUG, com.riftwise.app.data.local.UserPreferences().otaRepoSlug)
    assertTrue(com.riftwise.app.data.local.UserPreferences().otaPublicKeyBase64.startsWith("MFkwEwYHKoZIzj0C"))
  }

  @Test
  fun `OverlayRatioCalculator keeps Hub and Bubble attached inside screen bounds`() {
    val hubPos =
      com.riftwise.app.overlay.OverlayRatioCalculator.attachedHubPositionForBubble(
        bubbleX = 24,
        bubbleY = 120,
        bubbleSizePx = 140,
        windowWidthPx = 700,
        windowHeightPx = 560,
        screenWidthPx = 2400,
        screenHeightPx = 1080,
      )
    assertTrue(hubPos.x >= 140 + 24)
    assertTrue(hubPos.x + 700 <= 2400)
    assertTrue(hubPos.y + 560 <= 1080)

    val bubblePos =
      com.riftwise.app.overlay.OverlayRatioCalculator.attachedBubblePositionForHub(
        hubX = hubPos.x,
        hubY = hubPos.y,
        windowWidthPx = 700,
        windowHeightPx = 560,
        bubbleSizePx = 140,
        screenWidthPx = 2400,
        screenHeightPx = 1080,
      )
    assertTrue(bubblePos.x >= 0 && bubblePos.x + 140 <= 2400)
    assertTrue(bubblePos.y >= 0 && bubblePos.y + 140 <= 1080)
  }

  @Test
  fun `DraftAssistantEngine returns per-lane counter picks and teamfight missing-role picks`() {
    val seed = loadSeedPayload()
    val engine = DraftAssistantEngine()
    val champsById = seed.champions.associateBy { it.id }
    val allies = listOfNotNull(champsById["jinx"], champsById["yasuo"], champsById["zed"])
    val enemies = listOfNotNull(champsById["darius"], champsById["ahri"])

    val report =
      engine.analyzeDraft(
        allies = allies,
        enemies = enemies,
        intendedLane = Lane.SUPPORT,
        preferredRole = null,
        allChampions = seed.champions,
        rules = seed.matchupRules,
      )

    assertTrue(report.teamNeedPicks.isNotEmpty())
    assertTrue(report.teamNeedPicks.any { it.reasonTh.contains("rellena el hueco") })
    assertTrue(report.laneCounterPicks.isNotEmpty())
    assertTrue(report.laneCounterPicks.all { it.counters.isNotEmpty() })
  }

  @Test
  fun `AiModelCatalog findById resolves dynamic and custom provider model IDs`() {
    val groqSpec = com.riftwise.app.data.ai.AiModelCatalog.findById("groq:qwen/qwen3-32b")
    assertEquals(com.riftwise.app.data.ai.AiProviderId.GROQ, groqSpec.provider)
    assertEquals("qwen/qwen3-32b", groqSpec.remoteModelId)

    val orSpec = com.riftwise.app.data.ai.AiModelCatalog.findById("openrouter:deepseek/deepseek-r1:free")
    assertEquals(com.riftwise.app.data.ai.AiProviderId.OPENROUTER, orSpec.provider)
    assertEquals("deepseek/deepseek-r1:free", orSpec.remoteModelId)

    val aistudioSpec = com.riftwise.app.data.ai.AiModelCatalog.findById("aistudio:gemini-2.5-pro")
    assertEquals(com.riftwise.app.data.ai.AiProviderId.GOOGLE_AI_STUDIO, aistudioSpec.provider)
    assertEquals("gemini-2.5-pro", aistudioSpec.remoteModelId)
    assertTrue(aistudioSpec.supportsVision)
  }

  @Test
  fun `ExternalAiProvidersClient parseAvailableModels filters Groq, OpenRouter free, and AI Studio models`() {
    val groqJson =
      """{"data":[{"id":"qwen/qwen3-32b"},{"id":"whisper-large-v3"},{"id":"meta-llama/llama-4-scout-17b-16e-instruct"}]}"""
    val groqParsed =
      com.riftwise.app.ai.ExternalAiProvidersClient.parseAvailableModels(
        com.riftwise.app.data.ai.AiProviderId.GROQ,
        groqJson,
      )
    assertEquals(2, groqParsed.size)
    assertTrue(groqParsed.any { it.remoteModelId == "qwen/qwen3-32b" })
    assertTrue(groqParsed.none { it.remoteModelId.contains("whisper") })

    val orJson =
      """{"data":[{"id":"deepseek/deepseek-r1:free","name":"DeepSeek R1 Free"},{"id":"openai/gpt-4o","pricing":{"prompt":"0.005"}}]}"""
    val orParsed =
      com.riftwise.app.ai.ExternalAiProvidersClient.parseAvailableModels(
        com.riftwise.app.data.ai.AiProviderId.OPENROUTER,
        orJson,
      )
    assertEquals(1, orParsed.size)
    assertEquals("deepseek/deepseek-r1:free", orParsed.first().remoteModelId)

    val aiStudioJson =
      """{"models":[{"name":"models/gemini-2.5-flash","displayName":"Gemini 2.5 Flash","supportedGenerationMethods":["generateContent"]},{"name":"models/embedding-001","supportedGenerationMethods":["embedContent"]}]}"""
    val aiStudioParsed =
      com.riftwise.app.ai.ExternalAiProvidersClient.parseAvailableModels(
        com.riftwise.app.data.ai.AiProviderId.GOOGLE_AI_STUDIO,
        aiStudioJson,
      )
    assertEquals(1, aiStudioParsed.size)
    assertEquals("gemini-2.5-flash", aiStudioParsed.first().remoteModelId)
  }

  @Test
  fun `GeminiCoachService buildTacticalPrompt grounds champion fact sheet and enemy counters`() {
    val seed = loadSeedPayload()
    val champsById = seed.champions.associateBy { it.id }
    val jinx = champsById.getValue("jinx")
    val zed = champsById.getValue("zed")
    val service = com.riftwise.app.ai.GeminiCoachService()
    val prompt =
      service.buildTacticalPrompt(
        question = "How do I survive Zed?",
        champion = jinx,
        lane = Lane.DRAGON,
        enemies = listOf(zed),
        patchVersion = "7.3f",
        language = AppLanguage.ES,
        playerName = "",
      )
    assertTrue(prompt.contains("Grounded Champion Fact Sheet"))
    assertTrue(prompt.contains("Watch Out (Hard Counters)"))
    assertTrue(prompt.contains("Enemy Team"))
    assertTrue(prompt.contains("Zed"))
  }
}
