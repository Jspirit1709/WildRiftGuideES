package com.riftwise.app.ai

import android.graphics.Bitmap
import android.util.Base64
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiModelSpec
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.model.AppLanguage
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody


  /** Fetches available free/usable models live from Groq, OpenRouter, or Google AI Studio. */
internal suspend fun fetchProviderModels(
  httpClient: OkHttpClient,
  provider: AiProviderId,
  rawKey: String,
): Result<List<AiModelSpec>> =
    withContext(Dispatchers.IO) {
      val cleaned = rawKey.trim()
      if (cleaned.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("API key is empty"))
      }
      val request =
        when (provider) {
          AiProviderId.GROQ ->
            Request.Builder()
              .url("https://api.groq.com/openai/v1/models")
              .addHeader("Authorization", "Bearer $cleaned")
              .get()
              .build()
          AiProviderId.OPENROUTER ->
            Request.Builder()
              .url("https://openrouter.ai/api/v1/models")
              .addHeader("Authorization", "Bearer $cleaned")
              .get()
              .build()
          AiProviderId.GOOGLE_AI_STUDIO ->
            Request.Builder()
              .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=50")
              .addHeader("x-goog-api-key", cleaned)
              .get()
              .build()
          else -> return@withContext Result.success(emptyList())
        }

      try {
        httpClient.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val detail = ExternalAiModelDiscoveryUtils.extractErrorMessage(bodyText, response.code, response.message)
            return@withContext Result.failure(ExternalAiHttpException(response.code, provider, detail))
          }
          val parsed = ExternalAiModelDiscoveryUtils.parseAvailableModels(provider, bodyText)
          Result.success(parsed)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  internal fun bitmapToJpegBase64(bitmap: Bitmap): String {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
  }

  internal fun buildStrictJsonVisionPrompt(basePrompt: String): String =
    """
      $basePrompt

      IMPORTANT OUTPUT FORMAT:
      Return ONLY raw valid JSON (no markdown code fences) with these exact keys:
      {
        "screenPhase": "CHAMP_SELECT" | "LOADING_SCREEN" | "IN_GAME" | "UNKNOWN",
        "myChampionName": "",
        "detectedLane": "BARON" | "MID" | "DRAGON" | "SUPPORT" | "JUNGLE" | "UNKNOWN",
        "allies": ["ChampionName"],
        "enemies": ["ChampionName"],
        "skippedEmptySlots": 0,
        "headline": "",
        "recommendedPicks": [{"championName": "", "reason": ""}],
        "recommendedItems": [""],
        "earlyLanePlan": "",
        "threatAlert": "",
        "spokenBriefing": ""
      }
    """
      .trimIndent()

internal object ExternalAiModelDiscoveryUtils {
    private val moshi: Moshi = Moshi.Builder().build()
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)

    fun toJson(payload: Map<String, Any?>): String = mapAdapter.toJson(payload)

    @Suppress("UNCHECKED_CAST")
    private fun parseMap(json: String): Map<String, Any?>? =
      try {
        mapAdapter.fromJson(json)
      } catch (_: Exception) {
        null
      }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.obj(key: String): Map<String, Any?>? = this[key] as? Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.list(key: String): List<Map<String, Any?>>? =
      (this[key] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }

    private fun Map<String, Any?>.str(key: String): String = (this[key] as? String).orEmpty()

    fun extractOpenAiDeltaText(
      jsonLine: String,
      provider: AiProviderId,
      httpCode: Int,
    ): String {
      val root = parseMap(jsonLine) ?: return ""
      root.obj("error")?.let { err ->
        val msg = err.str("message").ifBlank { "Provider error" }
        val code = (err["code"] as? Number)?.toInt() ?: httpCode
        throw ExternalAiHttpException(code, provider, msg)
      }
      val choices = root.list("choices") ?: return ""
      val first = choices.firstOrNull() ?: return ""
      val delta = first.obj("delta")
      val deltaContent = delta?.str("content").orEmpty()
      if (deltaContent.isNotEmpty()) return deltaContent
      val msg = first.obj("message")
      return msg?.str("content").orEmpty()
    }

    fun extractOpenAiFullText(jsonString: String): String {
      val root = parseMap(jsonString) ?: return ""
      val first = root.list("choices")?.firstOrNull() ?: return ""
      return first.obj("message")?.str("content").orEmpty()
    }

    fun extractAiStudioText(jsonString: String): String {
      val root = parseMap(jsonString) ?: return ""
      val firstCandidate = root.list("candidates")?.firstOrNull() ?: return ""
      val parts = firstCandidate.obj("content")?.list("parts") ?: return ""
      return buildString {
        parts.forEach { part ->
          val text = part.str("text")
          if (text.isNotEmpty()) append(text)
        }
      }
    }

    fun extractErrorMessage(rawBody: String, code: Int, httpMessage: String): String {
      val trimmed = rawBody.trim()
      if (trimmed.startsWith("{")) {
        parseMap(trimmed)?.let { obj ->
          val errMsg = obj.obj("error")?.str("message").orEmpty()
          if (errMsg.isNotBlank()) return errMsg
          val msg = obj.str("message")
          if (msg.isNotBlank()) return msg
        }
      }
      return trimmed.take(180).ifBlank { httpMessage.ifBlank { "HTTP $code" } }
    }

    fun stripCodeFence(raw: String): String {
      val trimmed = raw.trim()
      if (!trimmed.startsWith("```")) return trimmed
      return trimmed
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    }

    fun extractJsonBlock(raw: String): String {
      val stripped = stripCodeFence(raw)
      val firstBrace = stripped.indexOf('{')
      val lastBrace = stripped.lastIndexOf('}')
      if (firstBrace >= 0 && lastBrace > firstBrace) {
        return stripped.substring(firstBrace, lastBrace + 1).trim()
      }
      return stripped
    }

    fun parseAvailableModels(provider: AiProviderId, jsonBody: String): List<AiModelSpec> {
      val root = parseMap(jsonBody) ?: return emptyList()
      return when (provider) {
        AiProviderId.GROQ -> {
          val data = root.list("data").orEmpty()
          data
            .mapNotNull { item ->
              val id = item.str("id").trim()
              if (id.isBlank()) return@mapNotNull null
              val lower = id.lowercase()
              if (
                lower.contains("whisper") ||
                  lower.contains("tts") ||
                  lower.contains("guard") ||
                  lower.contains("orpheus")
              ) {
                return@mapNotNull null
              }
              AiModelCatalog.buildDynamicSpec(AiProviderId.GROQ, id)
            }
            .sortedBy { it.displayName }
        }
        AiProviderId.OPENROUTER -> {
          val data = root.list("data").orEmpty()
          data
            .mapNotNull { item ->
              val id = item.str("id").trim()
              if (id.isBlank()) return@mapNotNull null
              val pricing = item.obj("pricing")
              val isFreePrice =
                pricing?.str("prompt") == "0" && pricing.str("completion") == "0"
              if (!id.endsWith(":free") && !isFreePrice) return@mapNotNull null
              val name = item.str("name").takeIf { it.isNotBlank() }
              val modality = item.obj("architecture")?.str("modality")?.lowercase().orEmpty()
              val hasImage = modality.contains("image") || id.lowercase().contains("vision")
              AiModelCatalog.buildDynamicSpec(
                provider = AiProviderId.OPENROUTER,
                remoteModelId = id,
                displayName = name,
                supportsVision = hasImage,
              )
            }
            .sortedBy { it.displayName }
            .take(30)
        }
        AiProviderId.GOOGLE_AI_STUDIO -> {
          val models = root.list("models").orEmpty()
          models
            .mapNotNull { item ->
              val rawName = item.str("name").trim()
              if (rawName.isBlank()) return@mapNotNull null
              val cleanId = rawName.removePrefix("models/")
              val lower = cleanId.lowercase()
              if (
                !lower.contains("gemini") ||
                  lower.contains("embedding") ||
                  lower.contains("aqa") ||
                  lower.contains("imagen") ||
                  lower.contains("veo")
              ) {
                return@mapNotNull null
              }
              @Suppress("UNCHECKED_CAST")
              val methods = (item["supportedGenerationMethods"] as? List<*>)?.mapNotNull { it as? String }
              if (methods != null && "generateContent" !in methods) return@mapNotNull null
              val displayName = item.str("displayName").takeIf { it.isNotBlank() }
              AiModelCatalog.buildDynamicSpec(
                provider = AiProviderId.GOOGLE_AI_STUDIO,
                remoteModelId = cleanId,
                displayName = displayName,
                supportsVision = true,
              )
            }
            .sortedBy { it.displayName }
        }
        else -> emptyList()
      }
    }
  }
