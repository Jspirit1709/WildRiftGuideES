package com.riftwise.app.ai

import android.graphics.Bitmap
import android.util.Base64
import com.riftwise.app.data.ai.*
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

class ExternalAiHttpException(
  val statusCode: Int,
  val provider: AiProviderId,
  override val message: String,
) : IOException("HTTP $statusCode from ${provider.shortLabel}: $message")

class ExternalAiProvidersClient(
  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .build()
) {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  fun streamTextCompletion(
    spec: AiModelSpec,
    apiKey: String,
    prompt: String,
  ): Flow<String> =
    flow {
      when (spec.provider) {
        AiProviderId.GROQ, AiProviderId.OPENROUTER -> {
          val endpoint =
            if (spec.provider == AiProviderId.GROQ) {
              "https://api.groq.com/openai/v1/chat/completions"
            } else {
              "https://openrouter.ai/api/v1/chat/completions"
            }
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "model" to spec.remoteModelId,
                "messages" to listOf(mapOf("role" to "user", "content" to prompt)),
                "temperature" to 0.6,
                "max_tokens" to 1024,
                "stream" to true,
              )
            )

          val reqBuilder =
            Request.Builder()
              .url(endpoint)
              .addHeader("Authorization", "Bearer ${apiKey.trim()}")
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))

          if (spec.provider == AiProviderId.OPENROUTER) {
            reqBuilder.addHeader("HTTP-Referer", "https://wr-ai.companion.local")
            reqBuilder.addHeader("X-Title", "WR-AI Tactical Coach")
          }

          httpClient.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
              val errBody = response.body?.string().orEmpty()
              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = ExternalAiModelDiscoveryUtils.extractErrorMessage(errBody, response.code, response.message),
              )
            }
            val body = response.body ?: throw IOException("Empty response body from ${spec.provider.shortLabel}")
            val contentType = response.header("Content-Type").orEmpty()
            val acc = StringBuilder()

            if ("text/event-stream" in contentType.lowercase()) {
              body.charStream().buffered().use { reader ->
                while (currentCoroutineContext().isActive) {
                  val line = reader.readLine() ?: break
                  if (!line.startsWith("data:")) continue
                  val data = line.removePrefix("data:").trim()
                  if (data == "[DONE]") break
                  if (data.isEmpty()) continue
                  val chunkText = ExternalAiModelDiscoveryUtils.extractOpenAiDeltaText(data, spec.provider, response.code)
                  if (chunkText.isNotEmpty()) {
                    acc.append(chunkText)
                    emit(acc.toString())
                  }
                }
              }
            } else {
              val raw = body.string()
              val fullText = ExternalAiModelDiscoveryUtils.extractOpenAiFullText(raw)
              if (fullText.isNotEmpty()) emit(fullText)
            }
          }
        }
        AiProviderId.GOOGLE_AI_STUDIO -> {
          val url =
            "https://generativelanguage.googleapis.com/v1beta/models/${spec.remoteModelId}:streamGenerateContent?alt=sse"
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "contents" to listOf(mapOf("parts" to listOf(mapOf("text" to prompt)))),
                "generationConfig" to mapOf("temperature" to 0.6, "maxOutputTokens" to 1024),
              )
            )

          val request =
            Request.Builder()
              .url(url)
              .addHeader("x-goog-api-key", apiKey.trim())
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))
              .build()

          httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
              val errBody = response.body?.string().orEmpty()
              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = ExternalAiModelDiscoveryUtils.extractErrorMessage(errBody, response.code, response.message),
              )
            }
            val body = response.body ?: throw IOException("Empty response body from AI Studio")
            val acc = StringBuilder()
            body.charStream().buffered().use { reader ->
              while (currentCoroutineContext().isActive) {
                val line = reader.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                if (data.isEmpty()) continue
                val chunkText = ExternalAiModelDiscoveryUtils.extractAiStudioText(data)
                if (chunkText.isNotEmpty()) {
                  acc.append(chunkText)
                  emit(acc.toString())
                }
              }
            }
          }
        }
        AiProviderId.AUTO_POOL, AiProviderId.GOOGLE_AI_STUDIO ->
          throw IllegalArgumentException("External client only handles external providers")
      }
    }
      .flowOn(Dispatchers.IO)

  suspend fun generateVisionJson(
    spec: AiModelSpec,
    apiKey: String,
    bitmap: Bitmap,
    prompt: String,
  ): String =

  suspend fun generateTextJson(
    spec: AiModelSpec,
    apiKey: String,
    prompt: String,
  ): String =
    withContext(Dispatchers.IO) {
      when (spec.provider) {
        AiProviderId.GOOGLE_AI_STUDIO -> {
          val url =
            "https://generativelanguage.googleapis.com/v1beta/models/${spec.remoteModelId}:generateContent"
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "contents" to
                  listOf(
                    mapOf(
                      "parts" to
                        listOf(
                          mapOf("text" to prompt)
                        )
                    )
                  ),
                "generationConfig" to
                  mapOf(
                    "temperature" to 0.3,
                    "maxOutputTokens" to 2048,
                    "responseMimeType" to "application/json",
                  ),
              )
            )
          val request =
            Request.Builder()
              .url(url)
              .addHeader("x-goog-api-key", apiKey.trim())
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))
              .build()
          httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = "Gemini text generation failed: $raw",
              )
            }
            raw
          }
        }
        AiProviderId.GROQ -> {
          val url = "https://api.groq.com/openai/v1/chat/completions"
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "model" to spec.remoteModelId,
                "messages" to
                  listOf(
                    mapOf("role" to "user", "content" to prompt)
                  ),
                "response_format" to mapOf("type" to "json_object"),
                "temperature" to 0.3,
                "max_tokens" to 2048,
              )
            )
          val request =
            Request.Builder()
              .url(url)
              .addHeader("Authorization", "Bearer ${apiKey.trim()}")
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))
              .build()
          httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = "Groq text generation failed: $raw",
              )
            }
            raw
          }
        }
        AiProviderId.OPENROUTER -> {
          val url = "https://openrouter.ai/api/v1/chat/completions"
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "model" to spec.remoteModelId,
                "messages" to
                  listOf(
                    mapOf("role" to "user", "content" to prompt)
                  ),
                "response_format" to mapOf("type" to "json_object"),
                "temperature" to 0.3,
                "max_tokens" to 2048,
              )
            )
          val request =
            Request.Builder()
              .url(url)
              .addHeader("Authorization", "Bearer ${apiKey.trim()}")
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))
              .build()
          httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = "OpenRouter text generation failed: $raw",
              )
            }
            raw
          }
        }
        else -> throw IllegalArgumentException("External client only handles external providers")
      }
    }
      .flowOn(Dispatchers.IO)

  suspend fun generateVisionJson(
    spec: AiModelSpec,
    apiKey: String,
    bitmap: Bitmap,
    prompt: String,
  ): String =
    withContext(Dispatchers.IO) {
      val jpegB64 = bitmapToJpegBase64(bitmap)
      when (spec.provider) {
        AiProviderId.GOOGLE_AI_STUDIO -> {
          val url =
            "https://generativelanguage.googleapis.com/v1beta/models/${spec.remoteModelId}:generateContent"
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "contents" to
                  listOf(
                    mapOf(
                      "parts" to
                        listOf(
                          mapOf("inline_data" to mapOf("mime_type" to "image/jpeg", "data" to jpegB64)),
                          mapOf("text" to buildStrictJsonVisionPrompt(prompt)),
                        )
                    )
                  ),
                "generationConfig" to
                  mapOf(
                    "temperature" to 0.25,
                    "maxOutputTokens" to 1024,
                    "responseMimeType" to "application/json",
                  ),
              )
            )
          val request =
            Request.Builder()
              .url(url)
              .addHeader("x-goog-api-key", apiKey.trim())
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))
              .build()
          httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = ExternalAiModelDiscoveryUtils.extractErrorMessage(raw, response.code, response.message),
              )
            }
            ExternalAiModelDiscoveryUtils.stripCodeFence(ExternalAiModelDiscoveryUtils.extractAiStudioText(raw))
          }
        }
        AiProviderId.GROQ, AiProviderId.OPENROUTER -> {
          val url =
            if (spec.provider == AiProviderId.GROQ) {
              "https://api.groq.com/openai/v1/chat/completions"
            } else {
              "https://openrouter.ai/api/v1/chat/completions"
            }
          val payloadJson =
            ExternalAiModelDiscoveryUtils.toJson(
              mapOf(
                "model" to spec.remoteModelId,
                "messages" to
                  listOf(
                    mapOf(
                      "role" to "user",
                      "content" to
                        listOf(
                          mapOf("type" to "text", "text" to buildStrictJsonVisionPrompt(prompt)),
                          mapOf(
                            "type" to "image_url",
                            "image_url" to mapOf("url" to "data:image/jpeg;base64,$jpegB64"),
                          ),
                        ),
                    )
                  ),
                "temperature" to 0.25,
                "max_tokens" to 1024,
                "response_format" to mapOf("type" to "json_object"),
              )
            )

          val reqBuilder =
            Request.Builder()
              .url(url)
              .addHeader("Authorization", "Bearer ${apiKey.trim()}")
              .addHeader("Content-Type", "application/json")
              .post(payloadJson.toRequestBody(jsonMediaType))

          if (spec.provider == AiProviderId.OPENROUTER) {
            reqBuilder.addHeader("HTTP-Referer", "https://wr-ai.companion.local")
            reqBuilder.addHeader("X-Title", "WR-AI Tactical Coach")
          }

          val request = reqBuilder.build()
          httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
              // Retry without response_format if model rejects json_object format
              if (response.code == 400 && (raw.contains("response_format", ignoreCase = true) || raw.contains("json", ignoreCase = true))) {
                val fallbackPayload =
                  ExternalAiModelDiscoveryUtils.toJson(
                    mapOf(
                      "model" to spec.remoteModelId,
                      "messages" to
                        listOf(
                          mapOf(
                            "role" to "user",
                            "content" to
                              listOf(
                                mapOf("type" to "text", "text" to buildStrictJsonVisionPrompt(prompt)),
                                mapOf(
                                  "type" to "image_url",
                                  "image_url" to mapOf("url" to "data:image/jpeg;base64,$jpegB64"),
                                ),
                              ),
                          )
                        ),
                      "temperature" to 0.25,
                      "max_tokens" to 1024,
                    )
                  )
                val fallbackReq = reqBuilder.post(fallbackPayload.toRequestBody(jsonMediaType)).build()
                httpClient.newCall(fallbackReq).execute().use { fbResp ->
                  val fbRaw = fbResp.body?.string().orEmpty()
                  if (!fbResp.isSuccessful) {
                    throw ExternalAiHttpException(
                      statusCode = fbResp.code,
                      provider = spec.provider,
                      message = ExternalAiModelDiscoveryUtils.extractErrorMessage(fbRaw, fbResp.code, fbResp.message),
                    )
                  }
                  val text = ExternalAiModelDiscoveryUtils.extractOpenAiFullText(fbRaw)
                  if (text.isBlank()) throw java.io.IOException("Empty response from ${spec.displayName}")
                  return@use ExternalAiModelDiscoveryUtils.extractJsonBlock(text)
                }
              }

              throw ExternalAiHttpException(
                statusCode = response.code,
                provider = spec.provider,
                message = ExternalAiModelDiscoveryUtils.extractErrorMessage(raw, response.code, response.message),
              )
            }
            val text = ExternalAiModelDiscoveryUtils.extractOpenAiFullText(raw)
            if (text.isBlank()) throw java.io.IOException("Empty response from ${spec.displayName}")
            ExternalAiModelDiscoveryUtils.extractJsonBlock(text)
          }
        }
        else -> throw UnsupportedOperationException("${spec.displayName} (${spec.provider.shortLabel}) does not support Vision JSON")
      }
    }

  /** Lightweight 0-token key verification call for Groq, OpenRouter, and Google AI Studio. */
  suspend fun testProviderKey(
    provider: AiProviderId,
    rawKey: String,
    language: AppLanguage,
  ): ApiKeyTestResult =
    withContext(Dispatchers.IO) {
      val cleaned = rawKey.trim()
      if (cleaned.isEmpty()) {
        return@withContext ApiKeyTestResult(
          isValid = false,
          message =
            if (language == AppLanguage.ES) "Introduce primero una clave API." else "Primero ingrese una clave API.",
        )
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
              .url("https://openrouter.ai/api/v1/auth/key")
              .addHeader("Authorization", "Bearer $cleaned")
              .get()
              .build()
          AiProviderId.GOOGLE_AI_STUDIO ->
            Request.Builder()
              .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1")
              .addHeader("x-goog-api-key", cleaned)
              .get()
              .build()
          else ->
            return@withContext ApiKeyTestResult(
              isValid = true,
              message = if (language == AppLanguage.ES) "Listo" else "Listo",
            )
        }

      try {
        httpClient.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (response.isSuccessful) {
            ApiKeyTestResult(
              isValid = true,
              message =
                if (language == AppLanguage.ES) {
                  "Conectado a ${provider.shortLabel} correctamente (0 tokens usados)."
                } else {
                  "Connected to ${provider.shortLabel} successfully (0 tokens used)."
                },
            )
          } else {
            val detail = ExternalAiModelDiscoveryUtils.extractErrorMessage(bodyText, response.code, response.message)
            ApiKeyTestResult(
              isValid = false,
              message =
                if (response.code == 401 || response.code == 403) {
                  if (language == AppLanguage.ES) {
                    "Clave inválida o no autorizada (HTTP ${response.code}): $detail"
                  } else {
                    "Invalid or unauthorized key (HTTP ${response.code}): $detail"
                  }
                } else {
                  if (language == AppLanguage.ES) {
                    "Falló la prueba de ${provider.shortLabel} (HTTP ${response.code}): $detail"
                  } else {
                    "${provider.shortLabel} check failed (HTTP ${response.code}): $detail"
                  }
                },
            )
          }
        }
      } catch (e: Exception) {
        ApiKeyTestResult(
          isValid = false,
          message =
            if (language == AppLanguage.ES) {
              "Error de red al probar ${provider.shortLabel}: ${e.localizedMessage ?: e::class.simpleName}"
            } else {
              "Network error testing ${provider.shortLabel}: ${e.localizedMessage ?: e::class.simpleName}"
            },
        )
      }
    }


  /** Fetches available free/usable models live from Groq, OpenRouter, or Google AI Studio. */
  suspend fun fetchAvailableModels(
    provider: AiProviderId,
    rawKey: String,
  ): Result<List<AiModelSpec>> = fetchProviderModels(httpClient, provider, rawKey)

  companion object {
    fun extractOpenAiDeltaText(jsonLine: String, provider: AiProviderId, httpCode: Int): String =
      ExternalAiModelDiscoveryUtils.extractOpenAiDeltaText(jsonLine, provider, httpCode)

    fun extractOpenAiFullText(jsonString: String): String =
      ExternalAiModelDiscoveryUtils.extractOpenAiFullText(jsonString)

    fun extractAiStudioText(jsonString: String): String =
      ExternalAiModelDiscoveryUtils.extractAiStudioText(jsonString)

    fun extractErrorMessage(rawBody: String, code: Int, httpMessage: String): String =
      ExternalAiModelDiscoveryUtils.extractErrorMessage(rawBody, code, httpMessage)

    fun stripCodeFence(raw: String): String =
      ExternalAiModelDiscoveryUtils.stripCodeFence(raw)

    fun parseAvailableModels(provider: AiProviderId, jsonBody: String): List<AiModelSpec> =
      ExternalAiModelDiscoveryUtils.parseAvailableModels(provider, jsonBody)
  }
}
