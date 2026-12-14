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
            "headlineTh": "อัปเดต",
            "summaryEn": "Summary",
            "summaryTh": "สรุป",
            "sourceLabel": "OTA",
            "isActive": true,
            "changes": [
              {"targetName": "Ahri", "changeType": "CHANGE", "detailEn": "Adjusted", "detailTh": "ปรับ"},
              {"targetName": "Lux", "changeType": "buff", "detailEn": "Buffed", "detailTh": "บัฟ"}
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
                "summaryTh": "ลดคูลดาวน์ Q ลง 1 วินาที"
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
    assertEquals("ลดคูลดาวน์ Q ลง 1 วินาที", qSkill.summaryTh)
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

