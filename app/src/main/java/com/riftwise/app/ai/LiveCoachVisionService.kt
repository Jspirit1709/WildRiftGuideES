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
import com.riftwise.app.data.model.Lane
import com.riftwise.app.domain.ChampionScanMatcher
import com.riftwise.app.domain.RawChampionScanPayload
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "LiveCoachVisionService"
private const val LIVE_MAX_IMAGE_DIM_PX = 1280

class LiveCoachVisionService(
  private val context: Context,
  private val matcher: ChampionScanMatcher = ChampionScanMatcher(),
  private val secureKeyStore: SecureApiKeyStore? = null,
  private val externalClient: ExternalAiProvidersClient = ExternalAiProvidersClient(),
) {
  suspend fun analyzeUri(
    uri: Uri,
    catalog: List<ChampionData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
    playerName: String = "",
  ): LiveCoachOutcome {
    val bitmap =
      withContext(Dispatchers.IO) { decodeScaledBitmapFromUri(uri) }
        ?: return LiveCoachOutcome.Failure(
          if (language == AppLanguage.ES) {
            "No se pudo leer la imagen de la captura. Inténtalo de nuevo o elige otra imagen"
          } else {
            "Could not decode screenshot image. Please try capturing or picking again."
          }
        )
    return analyzeBitmap(
      sourceBitmap = bitmap,
      catalog = catalog,
      fallbackChampion = fallbackChampion,
      fallbackLane = fallbackLane,
      patchVersion = patchVersion,
      language = language,
      preferredModelId = preferredModelId,
      playerName = playerName,
    )
  }

  suspend fun analyzeBitmap(
    sourceBitmap: Bitmap,
    catalog: List<ChampionData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
    playerName: String = "",
  ): LiveCoachOutcome {
    val keyStatus = secureKeyStore?.keyStatusFlow?.value ?: ExternalApiKeyStatus()

    val candidates = buildVisionCandidates(preferredModelId, keyStatus)
    if (candidates.isEmpty()) {
      return LiveCoachOutcome.Failure(
        if (language == AppLanguage.ES) {
          "No hay ningún modelo de IA con visión disponible. Añade una clave gratuita de AI Studio o Groq (BYOK) en Ajustes"
        } else {
          "No vision-capable AI model available. Add an AI Studio or Groq free key (BYOK) in Settings."
        }
      )
    }

    val scaledBitmap = withContext(Dispatchers.Default) { prepareScaledBitmap(sourceBitmap) }
    val prompt = buildLiveCoachPrompt(fallbackChampion, fallbackLane, patchVersion, language, playerName)
    val isManualLock = preferredModelId != AiModelCatalog.AUTO_MODEL_ID
    var lastError: Exception? = null

    for (spec in candidates) {
      try {
        val apiKey = secureKeyStore?.getKey(spec.provider).orEmpty()
        if (apiKey.isBlank()) {
          throw ExternalAiHttpException(401, spec.provider, "Missing saved API key")
        }
        val rawJson =
          withTimeout(40_000L) {
            externalClient.generateVisionJson(spec, apiKey, scaledBitmap, prompt)
          }

        if (rawJson.isNotEmpty()) {
          return LiveCoachOutcome.Success(
            parseAndResolve(
              jsonString = rawJson,
              catalog = catalog,
              fallbackChampion = fallbackChampion,
              fallbackLane = fallbackLane,
              usedModelLabel = spec.displayName,
            )
          )
        }
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          Log.w(TAG, "Live Coach ${spec.displayName} timed out; attempting fallback", e)
          lastError = e
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "Live Coach ${spec.displayName} failed (${e::class.simpleName}): ${e.message}; attempting fallback", e)
        lastError = e
        if (!GeminiCoachService.shouldFallbackToSecondaryModel(e) &&
          GeminiCoachService.classifyError(e) == CoachErrorKind.NETWORK
        ) {
          break
        }
      }
    }

    val err = lastError
    return if (err is TimeoutCancellationException) {
      LiveCoachOutcome.Failure(
        if (language == AppLanguage.ES) {
          "El análisis de Live Coach agotó el tiempo de espera. Prueba a cambiar de modelo o reintenta"
        } else {
          "Live Coach analysis timed out. Try switching models or retry."
        }
      )
    } else if (err != null) {
      LiveCoachOutcome.Failure(GeminiCoachService.buildDetailedErrorMessage(err, language))
    } else {
      LiveCoachOutcome.Failure(
        if (language == AppLanguage.ES) {
          "Live Coach no recibió datos de esta imagen. Captura de nuevo la pantalla de selección de campeón o de carga"
        } else {
          "Live Coach returned empty analysis. Capture a clearer Draft or Loading screen."
        }
      )
    }
  }

  private fun buildVisionCandidates(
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

  internal fun parseAndResolve(
    jsonString: String,
    catalog: List<ChampionData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    usedModelLabel: String = "",
  ): LiveCoachAnalysisResult {
    val json = JSONObject(ExternalAiModelDiscoveryUtils.extractJsonBlock(jsonString))
    val rawPhase = json.optString("screenPhase", "UNKNOWN")
    val phase =
      when (rawPhase.uppercase()) {
        "CHAMP_SELECT" -> LiveScreenPhase.CHAMP_SELECT
        "LOADING_SCREEN" -> LiveScreenPhase.LOADING_SCREEN
        "IN_GAME" -> LiveScreenPhase.IN_GAME
        else -> LiveScreenPhase.UNKNOWN
      }

    val myChampName =
      if (json.isNull("myChampionName")) null
      else json.optString("myChampionName").takeIf { it.isNotBlank() }
    val detectedLaneRaw = json.optString("detectedLane", "UNKNOWN")
    val alliesArr = json.optJSONArray("allies")
    val alliesRaw =
      if (alliesArr != null) {
        (0 until alliesArr.length()).mapNotNull { alliesArr.optString(it)?.takeIf { s -> s.isNotBlank() } }
      } else emptyList()
    val enemiesArr = json.optJSONArray("enemies")
    val enemiesRaw =
      if (enemiesArr != null) {
        (0 until enemiesArr.length()).mapNotNull { enemiesArr.optString(it)?.takeIf { s -> s.isNotBlank() } }
      } else emptyList()

    val skippedEmpty = json.optInt("skippedEmptySlots", 0)

    val matchResult =
      matcher.resolve(
        RawChampionScanPayload(
          screenType = rawPhase,
          myChampionName = myChampName,
          detectedLane = detectedLaneRaw,
          allies = alliesRaw,
          enemies = enemiesRaw,
          skippedEmptySlots = skippedEmpty,
          confidenceNote = "",
        ),
        catalog,
      )

    val index = buildSimpleLookup(catalog)
    val picksArr = json.optJSONArray("recommendedPicks")
    val picks =
      if (picksArr != null) {
        (0 until picksArr.length()).mapNotNull { idx ->
          val obj = picksArr.optJSONObject(idx) ?: return@mapNotNull null
          val name = obj.optString("championName").trim()
          val reason = obj.optString("reason").trim()
          if (name.isBlank()) null
          else {
            val resolved = matcher.matchChampion(name, index, catalog)
            LivePickSuggestion(
              championName = resolved?.nameEn ?: name,
              resolvedChampion = resolved,
              reason = reason,
            )
          }
        }
      } else emptyList()

    val itemsArr = json.optJSONArray("recommendedItems")
    val items =
      if (itemsArr != null) {
        (0 until itemsArr.length()).mapNotNull { itemsArr.optString(it)?.trim()?.takeIf { s -> s.isNotBlank() } }
      } else emptyList()

    val resolvedChamp = matchResult.myChampion ?: fallbackChampion
    val resolvedLane =
      if (detectedLaneRaw.equals("UNKNOWN", ignoreCase = true)) {
        resolvedChamp?.lanes?.firstOrNull() ?: fallbackLane
      } else {
        matchResult.detectedLane
      }

    return LiveCoachAnalysisResult(
      phase = phase,
      myChampion = resolvedChamp,
      detectedLane = resolvedLane,
      allies = matchResult.allies,
      enemies = matchResult.enemies,
      skippedUnpickedCount = matchResult.skippedUnpickedCount,
      headline = json.optString("headline", "").trim(),
      recommendedPicks = picks.take(3),
      recommendedItems = items.take(5),
      earlyLanePlan = json.optString("earlyLanePlan", "").trim(),
      threatAlert = json.optString("threatAlert", "").trim(),
      spokenBriefing = json.optString("spokenBriefing", "").trim(),
      usedModelLabel = usedModelLabel,
    )
  }

  private fun buildSimpleLookup(catalog: List<ChampionData>): Map<String, ChampionData> {
    val map = LinkedHashMap<String, ChampionData>(catalog.size * 3)
    catalog.forEach { c ->
      map[normalize(c.id)] = c
      map[normalize(c.nameEn)] = c
      if (c.nameTh.isNotBlank()) map[normalize(c.nameTh)] = c
    }
    return map
  }

  private fun normalize(v: String): String =
    v.lowercase().replace("&", "and").replace(Regex("[^\\p{L}\\p{N}]"), "")

  private fun decodeScaledBitmapFromUri(uri: Uri): Bitmap? {
    return try {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      val maxOrig = max(boundsOpts.outWidth, boundsOpts.outHeight)
      var sampleSize = 1
      while (maxOrig / sampleSize > LIVE_MAX_IMAGE_DIM_PX * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed decoding Live Coach URI: $uri", e)
      null
    }
  }

  private fun prepareScaledBitmap(source: Bitmap): Bitmap {
    val maxSide = max(source.width, source.height)
    val resized =
      if (maxSide > LIVE_MAX_IMAGE_DIM_PX && maxSide > 0) {
        val ratio = LIVE_MAX_IMAGE_DIM_PX.toFloat() / maxSide.toFloat()
        val w = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (source.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(source, w, h, true)
      } else {
        source
      }
    val out = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 85, out)
    val bytes = out.toByteArray()
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: resized
  }

  private fun buildLiveCoachPrompt(
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    playerName: String = "",
  ): String {
    val langRule =
      if (language == AppLanguage.ES) {
        "Write headline, reasons, earlyLanePlan, threatAlert, and spokenBriefing in concise, practical Spanish (keep Wild Rift champion & item names in English such as Stasis, QSS, Anti-Heal, Steelcaps)."
      } else {
        "Write headline, reasons, earlyLanePlan, threatAlert, and spokenBriefing in concise, practical English."
      }
    val playerContext =
      if (playerName.isNotBlank()) {
        "Player Name: $playerName (use this to personalize your coaching when relevant)."
      } else {
        ""
      }
    val contextHint =
      fallbackChampion?.let {
        "Current app context (use only if player's champion is not clearly visible): ${it.nameEn} (${fallbackLane.labelEn})."
      } ?: "Fallback lane context: ${fallbackLane.labelEn}."

    return """
      You are Live Coach for League of Legends: Wild Rift (Patch $patchVersion).
      Inspect this live game screenshot and provide ultra-concise, immediate tactical coaching:
      1. Identify `screenPhase`:
         - `CHAMP_SELECT` (drafting / picking champions),
         - `LOADING_SCREEN` (match loading splash cards before spawn),
         - `IN_GAME` (scoreboard or live lane gameplay),
         - `UNKNOWN`.
      2. Extract picked `allies` and `enemies` using exact official Wild Rift English champion names. SKIP any empty/unpicked slots ("Picking...", blank silhouette) and IGNORE small ban icons. Count skipped empty player slots in `skippedEmptySlots`.
      3. Tailored Live Coaching:
         - If `CHAMP_SELECT`: Give 2–3 top counter/synergy `recommendedPicks` for the player's lane/team with 1-sentence `reason`, plus a FULL build of exactly 5 normal items + 1 boots (6 total slots) in `recommendedItems`, and a crisp early game plan.
         - If `LOADING_SCREEN` or `IN_GAME`: Leave `recommendedPicks` empty, give a FULL build of exactly 5 normal items + 1 boots (6 total slots) in `recommendedItems` (e.g. Plated Steelcaps + Stasis, Oblivion Orb, Serpent's Fang, Infinity Edge, Lord Dominik's Regards, Guardian Angel), give a punchy `earlyLanePlan` (Lv 1–5 wave control, trading, level-up spikes against the visible enemy laner/jungler), and `threatAlert`.
      4. Use strictly Wild Rift Patch 7.3f items/mechanics (no PC LoL Mythics or Doran's items; use P/Q/W/E/R ability labels and Wild Rift Active slot items like Stasis/Quicksilver/Gargoyle/Mikael's/Stridebreaker).
      5. CRITICAL: Always provide a complete build of 5 items + boots (6 slots). Do not stop at 3-4 items.
      6. Keep `spokenBriefing` to 2–3 natural spoken sentences suitable for reading aloud before the match starts.
      7. $langRule
      8. $playerContext
      9. $contextHint
    """.trimIndent()
  }
}
