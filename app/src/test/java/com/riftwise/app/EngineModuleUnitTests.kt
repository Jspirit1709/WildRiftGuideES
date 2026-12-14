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


class EngineModuleUnitTests {

  private fun loadSeedPayload(): PatchPackPayload {
    val paths =
      listOf(
        "src/main/assets/patch_7_3f_seed.json",
        "app/src/main/assets/patch_7_3f_seed.json",
      )
    val file = paths.map { File(it) }.first { it.exists() }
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
        "Item ${item.id} should come from wildriftguides.com",
        item.iconUrl.contains("wildriftguides.com"),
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

