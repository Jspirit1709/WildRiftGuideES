package com.riftwise.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.domain.ChampionScanMatchResult
import com.riftwise.app.domain.ChampionScanMatcher
import com.riftwise.app.domain.RawChampionScanPayload
import com.riftwise.app.core.SecureApiKeyStore
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiModelSpec
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.ExternalApiKeyStatus
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ScreenChampionScanner"
private const val MAX_IMAGE_DIM_PX = 1280

sealed interface ScreenScanOutcome {
  data class Success(val result: ChampionScanMatchResult) : ScreenScanOutcome

  data class Failure(val message: String) : ScreenScanOutcome
}

class ScreenChampionScanner(
  private val context: Context,
  private val matcher: ChampionScanMatcher = ChampionScanMatcher(),
) {
  private val externalClient by lazy { ExternalAiProvidersClient() }

  suspend fun scanUri(
    uri: Uri,
    catalog: List<ChampionData>,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
  ): ScreenScanOutcome {
    val bitmap =
      withContext(Dispatchers.IO) { decodeScaledBitmapFromUri(uri) }
        ?: return ScreenScanOutcome.Failure(
          if (language == AppLanguage.ES) {
            "No se pudo leer la captura. Toma otra o selecciona una imagen diferente"
          } else {
            "Could not decode screenshot image. Please capture or pick the image again."
          }
        )
    return scanBitmap(bitmap, catalog, language, preferredModelId)
  }

  suspend fun scanBitmap(
    sourceBitmap: Bitmap,
    catalog: List<ChampionData>,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
  ): ScreenScanOutcome {
    val keyStore = SecureApiKeyStore(context.applicationContext)
    val keyStatus = keyStore.keyStatusFlow.value

    val candidates = buildVisionCandidates(preferredModelId, keyStatus)
    if (candidates.isEmpty()) {
      return ScreenScanOutcome.Failure(
        if (language == AppLanguage.ES) {
          "No has configurado una clave de API gratuita compatible con el análisis de imágenes (AI Studio, Groq Vision u OpenRouter). Añádela en Ajustes"
        } else {
          "No vision-capable AI model available. Add an AI Studio, Groq, or OpenRouter key in Settings."
        }
      )
    }

    val scaledBitmap = withContext(Dispatchers.Default) { prepareScaledBitmap(sourceBitmap) }
    val prompt = buildVisionPrompt(language)
    var lastError: Exception? = null

    for (spec in candidates) {
      val apiKey = keyStore.getKey(spec.provider).orEmpty().trim()
      if (apiKey.isEmpty()) continue

      try {
        val rawJson =
          withTimeout(35_000L) {
            externalClient.generateVisionJson(
              spec = spec,
              apiKey = apiKey,
              bitmap = scaledBitmap,
              prompt = prompt,
            )
          }.trim()

        if (rawJson.isNotEmpty()) {
          val parsed = parseRawPayload(rawJson)
          val matched = matcher.resolve(parsed, catalog)
          return ScreenScanOutcome.Success(matched)
        }
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          Log.w(TAG, "Vision scan with ${spec.displayName} timed out; attempting fallback", e)
          lastError = e
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "Vision scan with ${spec.displayName} failed (${e::class.simpleName}): ${e.message}; attempting fallback", e)
        lastError = e
        if (!GeminiCoachService.shouldFallbackToSecondaryModel(e) &&
          GeminiCoachService.classifyError(e) == CoachErrorKind.NETWORK
        ) {
          break
        }
      }
    }

    val err = lastError
    return if (err != null) {
      ScreenScanOutcome.Failure(GeminiCoachService.buildDetailedErrorMessage(err, language))
    } else {
      ScreenScanOutcome.Failure(
        if (language == AppLanguage.ES) {
          "No se detectaron campeones en la captura. Toma otra donde se vea mejor la selección de campeones"
        } else {
          "No champion data returned from screenshot. Capture a clearer view of champion select or loading screen."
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

  private fun parseRawPayload(jsonString: String): RawChampionScanPayload {
    val cleanJson = ExternalAiModelDiscoveryUtils.extractJsonBlock(jsonString)
    val json = JSONObject(cleanJson)
    val screenType = json.optString("screenType", "UNKNOWN")
    val myChamp =
      if (json.isNull("myChampionName")) null else json.optString("myChampionName").takeIf { it.isNotBlank() }
    val detectedLane = json.optString("detectedLane", "UNKNOWN")
    val alliesArr = json.optJSONArray("allies")
    val allies =
      if (alliesArr != null) {
        (0 until alliesArr.length()).mapNotNull { idx -> alliesArr.optString(idx)?.takeIf { it.isNotBlank() } }
      } else emptyList()
    val enemiesArr = json.optJSONArray("enemies")
    val enemies =
      if (enemiesArr != null) {
        (0 until enemiesArr.length()).mapNotNull { idx -> enemiesArr.optString(idx)?.takeIf { it.isNotBlank() } }
      } else emptyList()
    val skippedEmptySlots = json.optInt("skippedEmptySlots", 0)
    val note = json.optString("confidenceNote", "")
    return RawChampionScanPayload(
      screenType = screenType,
      myChampionName = myChamp,
      detectedLane = detectedLane,
      allies = allies,
      enemies = enemies,
      skippedEmptySlots = skippedEmptySlots,
      confidenceNote = note,
    )
  }

  private fun decodeScaledBitmapFromUri(uri: Uri): Bitmap? {
    return try {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      val maxOrig = max(boundsOpts.outWidth, boundsOpts.outHeight)
      var sampleSize = 1
      while (maxOrig / sampleSize > MAX_IMAGE_DIM_PX * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed decoding screenshot URI: $uri", e)
      null
    }
  }

  private fun prepareScaledBitmap(source: Bitmap): Bitmap {
    val maxSide = max(source.width, source.height)
    val resized =
      if (maxSide > MAX_IMAGE_DIM_PX && maxSide > 0) {
        val ratio = MAX_IMAGE_DIM_PX.toFloat() / maxSide.toFloat()
        val w = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (source.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(source, w, h, true)
      } else {
        source
      }
    // Re-encode JPEG briefly if bitmap byte count is huge so inline payload stays well under 20MB
    val out = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 85, out)
    val bytes = out.toByteArray()
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: resized
  }

  private fun buildVisionPrompt(language: AppLanguage): String {
    val noteLang = if (language == AppLanguage.ES) "Spanish" else "Inglés"
    return """
      Analyze this League of Legends: Wild Rift screenshot (Champion Select, Loading Screen, or Scoreboard).
      Rules:
      1. Identify ALL currently picked/locked Allied Team champions (usually left side in Champ Select, top/blue team in Loading/Scoreboard) and Enemy Team champions (usually right side in Champ Select, bottom/red team in Loading/Scoreboard).
      2. IMPORTANT: Some player slots may NOT have picked/locked a champion yet (empty slot, silhouette, "Picking...", "Selecting...", or blank). SKIP those unpicked slots completely — do NOT guess or invent champions for empty slots, and count how many player slots look unpicked in `skippedEmptySlots`.
      3. IGNORE small greyed-out/crossed-out Ban champion icons at the top/corners of Champion Select. Only include actual picked player slots.
      4. Use exact official English Wild Rift champion names (e.g., "Lee Sin", "Kai'Sa", "Dr. Mundo", "Miss Fortune", "Nunu & Willump", "Aurelion Sol", "Wukong", "Twisted Fate").
      5. If the player's own slot is highlighted (yellow/gold frame, "You"/"you", or player highlight), set `myChampionName` to that champion and `detectedLane` to their lane badge if visible (BARON/MID/DRAGON/SUPPORT/JUNGLE).
      6. Write `confidenceNote` concisely in $noteLang.
    """.trimIndent()
  }
}
