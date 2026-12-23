package com.riftwise.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.riftwise.app.data.ai.*
import com.riftwise.app.data.local.SecureApiKeyStore
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchupRuleData
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.domain.BuildAccuracyEngine
import com.riftwise.app.domain.BuildAccuracyReport
import com.riftwise.app.domain.ChampionScanMatcher
import com.riftwise.app.domain.RawChampionScanPayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "PostGameVisionService"
private const val POST_GAME_MAX_IMAGE_DIM_PX = 1440


internal object PostGameVisionHelpers {
  private val moshi: Moshi = Moshi.Builder().build()
  private val mapType =
    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
  private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)
  private val matcher = ChampionScanMatcher()
  private val accuracyEngine = BuildAccuracyEngine()

  internal fun parseScoreboardDraft(
    jsonString: String,
    champions: List<ChampionData>,
    items: List<ItemData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    usedModelLabel: String,
    language: AppLanguage,
  ): PostGameScanDraft {
    val cleaned = ExternalAiModelDiscoveryUtils.extractJsonBlock(jsonString)
    val root = runCatching { mapAdapter.fromJson(cleaned) }.getOrNull().orEmpty()

    val isWin = (root["result"] as? String)?.equals("WIN", ignoreCase = true) == true
    val rawMyChamp = (root["myChampionName"] as? String).orEmpty()
    val rawLane = (root["detectedLane"] as? String).orEmpty()
    val enemiesRaw = (root["enemyChampions"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val itemsRaw = (root["boughtItems"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val lessonsRaw =
      (root["lessons"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotBlank) }.orEmpty()

    val matchRes =
      matcher.resolve(
        RawChampionScanPayload(
          screenType = "IN_GAME",
          myChampionName = rawMyChamp,
          detectedLane = rawLane,
          allies = listOfNotNull(rawMyChamp.takeIf { it.isNotBlank() }),
          enemies = enemiesRaw,
          skippedEmptySlots = 0,
          confidenceNote = (root["confidenceNote"] as? String).orEmpty(),
        ),
        champions,
      )

    val resolvedChamp = matchRes.myChampion ?: fallbackChampion
    val resolvedLane =
      if (rawLane.isBlank() || rawLane.equals("UNKNOWN", ignoreCase = true)) {
        resolvedChamp?.lanes?.firstOrNull() ?: fallbackLane
      } else {
        matchRes.detectedLane
      }
    val resolvedItems = accuracyEngine.resolveItemsByNames(itemsRaw, items)

    val kills = (root["kills"] as? Number)?.toInt()?.coerceIn(0, 60) ?: 0
    val deaths = (root["deaths"] as? Number)?.toInt()?.coerceIn(0, 60) ?: 0
    val assists = (root["assists"] as? Number)?.toInt()?.coerceIn(0, 80) ?: 0
    val gold = (root["goldEarned"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
    val duration = (root["durationMinutes"] as? Number)?.toInt()?.coerceIn(5, 60) ?: 18
    val spoken = (root["spokenBriefing"] as? String).orEmpty().trim()
    val note = (root["confidenceNote"] as? String).orEmpty().trim()

    return PostGameScanDraft(
      isWin = isWin,
      myChampion = resolvedChamp,
      detectedLane = resolvedLane,
      kills = kills,
      deaths = deaths,
      assists = assists,
      goldEarned = gold,
      durationMinutes = duration,
      boughtItems = resolvedItems,
      enemyChampions = matchRes.enemies,
      lessons = lessonsRaw.take(3),
      spokenBriefing =
        spoken.ifBlank {
          lessonsRaw.take(3).joinToString(". ").ifBlank {
            if (language == AppLanguage.ES) "El repaso de la partida está listo" else "La revisión posterior al juego está lista."
          }
        },
      usedModelLabel = usedModelLabel,
      confidenceNote = note,
    )
  }



  internal fun buildOfflineThreeLessons(
    draft: PostGameScanDraft,
    report: BuildAccuracyReport?,
    language: AppLanguage,
  ): List<String> {
    val champName = draft.myChampion?.displayName(language) ?: "Champion"
    val acc = report?.accuracyPct ?: 0
    val firstFeedback = report?.feedback(language)?.firstOrNull()
    val missedCore = report?.missedCoreItems?.firstOrNull()?.displayName(language)

    return if (language == AppLanguage.ES) {
      val l1 =
        firstFeedback
          ?: if (missedCore != null) {
            "Objetos ($acc% según plan): Prioriza $missedCore para que tu pico de poder llegue antes y deshagas mejor al equipo enemigo"
          } else {
            "Objetos ($acc% según plan): La construcción principal de $champName encaja bien con las amenazas enemigas."
          }
      val l2 =
        if (draft.deaths >= 6) {
          "Posicionamiento y muertes: ${draft.deaths} muertes retrasaron tu pico de objetos; revisa la jungla enemiga antes de empujar oleadas y guarda Stasis/QSS para las peleas"
        } else {
          "Ritmo de partida y recursos: un ${draft.kills}/${draft.deaths}/${draft.assists} estable — controla las oleadas laterales 30 s antes de que spawnen el Dragón/Barón"
        }
      val l3 =
        if (draft.enemyChampions.isNotEmpty()) {
          "Matchup: guarda tus habilidades de escape/CC para responder a ${draft.enemyChampions.first().nameTh} y espera sus enfriamientos clave antes de volver a entrar"
        } else {
          "Peleas de equipo: juega alrededor de la ventana de pico de 2 objetos de $champName en ${draft.detectedLane.labelES}"
        }
      listOf(l1, l2, l3)
    } else {
      val l1 =
        firstFeedback
          ?: if (missedCore != null) {
            "Itemization ($acc% match): Prioritize $missedCore earlier to sharpen your counter-spike."
          } else {
            "Itemization ($acc% match): Your core build on $champName aligned well with enemy threats."
          }
      val l2 =
        if (draft.deaths >= 6) {
          "Positioning & Tempo: ${draft.deaths} deaths delayed your item spikes; respect fog-of-war before pushing past river."
        } else {
          "Macro Tempo: Clean ${draft.kills}/${draft.deaths}/${draft.assists} baseline — shove side waves 30s before Dragon/Baron spawns."
        }
      val l3 =
        if (draft.enemyChampions.isNotEmpty()) {
          "Matchup Discipline: Track ${draft.enemyChampions.first().nameEn}'s key cooldown before committing into teamfights."
        } else {
          "Teamfight Focus: Play around your 2-item spike window in ${draft.detectedLane.labelEn}."
        }
      listOf(l1, l2, l3)
    }
  }

  internal fun buildVisionCandidates(
    preferredModelId: String,
    keyStatus: ExternalApiKeyStatus,
  ): List<AiModelSpec> {
    val autoPool = buildList {
      if (keyStatus.hasAiStudioKey) {
        add(AiModelCatalog.AI_STUDIO_FLASH)
        add(AiModelCatalog.AI_STUDIO_FLASH_LITE)
        add(AiModelCatalog.AI_STUDIO_FLASH_3_8)
      }
      if (keyStatus.hasOpenRouterKey) {
        add(AiModelCatalog.OPENROUTER_NEMOTRON_VL_FREE)
        add(AiModelCatalog.OPENROUTER_GEMMA_FREE)
        add(AiModelCatalog.OPENROUTER_FREE)
      }
      if (keyStatus.hasGroqKey) {
        add(AiModelCatalog.GROQ_LLAMA4_SCOUT)
      }
      AiModelCatalog.allKnownModels()
        .filter { it.supportsVision && keyStatus.hasKeyFor(it.provider) }
        .forEach { spec ->
          if (!contains(spec)) add(spec)
        }
    }

    if (preferredModelId != AiModelCatalog.AUTO_MODEL_ID) {
      val spec = AiModelCatalog.findById(preferredModelId)
      if (spec.supportsVision && spec.id != AiModelCatalog.AUTO_MODEL_ID && keyStatus.hasKeyFor(spec.provider)) {
        return listOf(spec) + autoPool.filter { it.id != spec.id }
      }
    }

    return autoPool
  }

  internal fun decodeScaledBitmapFromUri(context: Context, uri: Uri): Bitmap? =
    try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
      val maxDim = max(bounds.outWidth, bounds.outHeight)
      var sample = 1
      while (maxDim / sample > POST_GAME_MAX_IMAGE_DIM_PX * 2) sample *= 2
      val opts = BitmapFactory.Options().apply { inSampleSize = sample }
      context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to decode post-game URI: $uri", e)
      null
    }

  internal fun prepareScaledBitmap(source: Bitmap): Bitmap {
    val maxSide = max(source.width, source.height)
    val resized =
      if (maxSide > POST_GAME_MAX_IMAGE_DIM_PX && maxSide > 0) {
        val ratio = POST_GAME_MAX_IMAGE_DIM_PX.toFloat() / maxSide.toFloat()
        Bitmap.createScaledBitmap(
          source,
          (source.width * ratio).roundToInt().coerceAtLeast(1),
          (source.height * ratio).roundToInt().coerceAtLeast(1),
          true,
        )
      } else {
        source
      }
    val out = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 86, out)
    val bytes = out.toByteArray()
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: resized
  }

  internal fun buildScoreboardPrompt(
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    playerName: String = "",
  ): String {
    val langRule =
      if (language == AppLanguage.ES) {
        "Write the 3 lessons and spokenBriefing in concise, practical Spanish (keep Wild Rift item & champion names in English like Stasis, QSS, Anti-Heal)."
      } else {
        "Write the 3 lessons and spokenBriefing in concise, practical English."
      }
    val playerContext =
      if (playerName.isNotBlank()) {
        "Player Name: $playerName (use this to personalize your post-game analysis when relevant)."
      } else {
        ""
      }
    val hint =
      fallbackChampion?.let {
        "Context hint if highlighted player row is ambiguous: ${it.nameEn} (${fallbackLane.labelEn})."
      } ?: "Fallback lane hint: ${fallbackLane.labelEn}."

    return """
      You are an elite League of Legends: Wild Rift Post-Game Analyst (Patch $patchVersion).
      Inspect this Wild Rift post-game / match summary / scoreboard screenshot and extract:
      1. `result`: "WIN" (Victory) or "LOSS" (Defeat).
      2. `myChampionName`: The player's highlighted champion row in English.
      3. `detectedLane`: BARON, MID, DRAGON, SUPPORT, JUNGLE, or UNKNOWN.
      4. `kills`, `deaths`, `assists`, `goldEarned`, and `durationMinutes`.
      5. `boughtItems`: Exact Wild Rift English item, boots, and active enchant names visible in the player's build slots.
      6. `enemyChampions`: Enemy champion names visible on the scoreboard (up to 5).
      7. `lessons`: Exactly 3 specific, actionable post-game lessons covering (1) Itemization/Counter-buy, (2) Deaths/Gold/Wave tempo, (3) Matchup/Teamfight positioning.
      8. `spokenBriefing`: A natural 2-3 sentence summary suitable for TTS playback.
      $langRule
      $playerContext
      $hint
    """.trimIndent()
  }
}
