package com.riftwise.app

import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.CoachErrorKind
import com.riftwise.app.data.ai.ExternalAiHttpException
import com.riftwise.app.data.ai.ExternalAiProvidersClient
import com.riftwise.app.data.ai.ExternalApiKeyStatus
import com.riftwise.app.data.ai.GeminiCoachService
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
import com.riftwise.app.domain.engine.BuildAccuracyEngine
import com.riftwise.app.domain.engine.DraftAssistantEngine
import com.riftwise.app.domain.engine.MatchJournalAggregator
import com.riftwise.app.domain.engine.MatchupCounterEngine
import com.riftwise.app.domain.engine.OfflineCoachEngine
import com.riftwise.app.domain.engine.SmartItemEngine
import com.riftwise.app.domain.engine.TopMetaRankingEngine
import com.riftwise.app.domain.engine.TopMetaSortMode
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
        titleEn = "Matriarch of War",
        titleTh = "แม่ทัพแห่งสงคราม",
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
        abilities = listOf(AbilityInfo("R", "Public Execution", "Public Execution", "Dive slam", "พุ่งทุ่ม", "75s")),
        strengthsEn = listOf("High dash mobility"),
        strengthsTh = listOf("พุ่งต่อเนื่อง"),
        weaknessesEn = listOf("Weak to hard CC"),
        weaknessesTh = listOf("แพ้ CC ล็อก"),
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
        earlyPlanEn = "Dash in on cooldowns.",
        earlyPlanTh = "พุ่งเทรดช่วงสกิลพร้อม",
        midPlanEn = "Flank carries.",
        midPlanTh = "อ้อมหลังล้วงแครี่",
        latePlanEn = "Wait for CC.",
        latePlanTh = "รอศัตรูใช้ CC",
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
  fun `GeminiCoachService classifies quota limits for model fallback and Thai guidance`() {
    val quotaEx = RuntimeException("429 RESOURCE_EXHAUSTED: Quota exceeded for metric limit")
    assertEquals(CoachErrorKind.QUOTA_LIMIT, GeminiCoachService.classifyError(quotaEx))
    assertTrue(GeminiCoachService.shouldFallbackToSecondaryModel(quotaEx))

    val thMsg = GeminiCoachService.buildDetailedErrorMessage(quotaEx, AppLanguage.TH)
    assertTrue("Expected Thai quota message, got: $thMsg", thMsg.contains("โควตา") && thMsg.contains("คู่มือโค้ชออฟไลน์"))

    val appCheckEx = RuntimeException("403 App Check token rejected")
    assertEquals(CoachErrorKind.APP_CHECK, GeminiCoachService.classifyError(appCheckEx))
    assertFalse(GeminiCoachService.shouldFallbackToSecondaryModel(appCheckEx))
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
  fun `GeminiCoachService routes Auto pool across Firebase and configured external keys`() {
    val service = GeminiCoachService()
    val keys = ExternalApiKeyStatus(hasGroqKey = true, hasOpenRouterKey = true, hasAiStudioKey = true)

    val autoPool = service.buildCandidateModels(AiModelCatalog.AUTO_MODEL_ID, firebaseReady = true, keyStatus = keys)
    assertTrue(autoPool.any { it.id == AiModelCatalog.FIREBASE_FLASH.id })
    assertTrue(autoPool.any { it.id == AiModelCatalog.GROQ_LLAMA_70B.id })
    assertTrue(autoPool.any { it.id == AiModelCatalog.OPENROUTER_FREE_ROUTER.id })
    assertTrue(autoPool.any { it.id == AiModelCatalog.AI_STUDIO_FLASH.id })

    val manualLocked =
      service.buildCandidateModels(AiModelCatalog.GROQ_LLAMA_70B.id, firebaseReady = true, keyStatus = keys)
    assertEquals(listOf(AiModelCatalog.GROQ_LLAMA_70B), manualLocked)

    val nextSuggestion =
      service.suggestNextModelId(
        excludingModelId = AiModelCatalog.FIREBASE_FLASH.id,
        firebaseReady = true,
        keyStatus = keys,
      )
    assertNotEquals(AiModelCatalog.FIREBASE_FLASH.id, nextSuggestion)

