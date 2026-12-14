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
    assertEquals("https://raw.githubusercontent.com/yooyoo78/wr-patch/main/wrai/manifest.json", manifestUrl)
    assertEquals(
      "https://raw.githubusercontent.com/yooyoo78/wr-patch/main/wrai/patch_pack.json",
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
    assertEquals("yooyoo78/wr-patch", com.riftwise.app.data.local.UserPreferences().otaRepoSlug)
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
    assertTrue(report.teamNeedPicks.any { it.reasonTh.contains("เติมจุดขาด") })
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
      com.riftwise.app.data.ai.ExternalAiProvidersClient.parseAvailableModels(
        com.riftwise.app.data.ai.AiProviderId.GROQ,
        groqJson,
      )
    assertEquals(2, groqParsed.size)
    assertTrue(groqParsed.any { it.remoteModelId == "qwen/qwen3-32b" })
    assertTrue(groqParsed.none { it.remoteModelId.contains("whisper") })

    val orJson =
      """{"data":[{"id":"deepseek/deepseek-r1:free","name":"DeepSeek R1 Free"},{"id":"openai/gpt-4o","pricing":{"prompt":"0.005"}}]}"""
    val orParsed =
      com.riftwise.app.data.ai.ExternalAiProvidersClient.parseAvailableModels(
        com.riftwise.app.data.ai.AiProviderId.OPENROUTER,
        orJson,
      )
    assertEquals(1, orParsed.size)
    assertEquals("deepseek/deepseek-r1:free", orParsed.first().remoteModelId)

    val aiStudioJson =
      """{"models":[{"name":"models/gemini-2.5-flash","displayName":"Gemini 2.5 Flash","supportedGenerationMethods":["generateContent"]},{"name":"models/embedding-001","supportedGenerationMethods":["embedContent"]}]}"""
    val aiStudioParsed =
      com.riftwise.app.data.ai.ExternalAiProvidersClient.parseAvailableModels(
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
    val service = com.riftwise.app.data.ai.GeminiCoachService()
    val prompt =
      service.buildTacticalPrompt(
        question = "How do I survive Zed?",
        champion = jinx,
        lane = Lane.DRAGON,
        enemies = listOf(zed),
        patchVersion = "7.3f",
        language = AppLanguage.TH,
      )
    assertTrue(prompt.contains("Grounded Champion Fact Sheet"))
    assertTrue(prompt.contains("Watch Out (Hard Counters)"))
    assertTrue(prompt.contains("Enemy Team"))
    assertTrue(prompt.contains("Zed"))
  }
}
