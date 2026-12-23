package com.riftwise.app.ai

import android.content.Context
import android.util.Log
import com.riftwise.app.core.SecureApiKeyStore
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiModelSpec
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.ExternalApiKeyStatus
import com.riftwise.app.data.local.AiCoachCacheEntity
import com.riftwise.app.data.local.GameDao
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

class GeminiCoachService(
  private val context: Context? = null,
  private val gameDao: GameDao? = null,
  private val externalClient: ExternalAiProvidersClient = ExternalAiProvidersClient(),
  private val secureKeyStore: SecureApiKeyStore? = null,
) {
  private val memoryCache = LinkedHashMap<String, AiCoachCacheEntity>(32, 0.75f, true)
  private val cooldownUntilByModel = ConcurrentHashMap<String, Long>()
  private val _activeCooldownsFlow = MutableStateFlow<Set<String>>(emptySet())
  val activeCooldownsFlow: StateFlow<Set<String>> = _activeCooldownsFlow.asStateFlow()
  val cooldownModelIds: StateFlow<Set<String>>
    get() = activeCooldownsFlow

  suspend fun clearPersistentCache() {
    synchronized(memoryCache) { memoryCache.clear() }
    gameDao?.clearAllCoachCache()
  }

  fun clearCache() {
    synchronized(memoryCache) { memoryCache.clear() }
  }

  fun activeCooldownModelIds(nowMs: Long = System.currentTimeMillis()): Set<String> {
    pruneExpiredCooldowns(nowMs)
    return cooldownUntilByModel.filter { it.value > nowMs }.keys.toSet()
  }

  fun buildTacticalPrompt(
    question: String,
    champion: ChampionData?,
    lane: Lane,
    enemies: List<ChampionData>,
    patchVersion: String,
    language: AppLanguage,
    playerMemorySummary: String = "",
    playerName: String = "",
  ): String =
    CoachPromptAndErrorUtils.buildTacticalPrompt(
      question = question,
      champion = champion,
      lane = lane,
      enemies = enemies,
      patchVersion = patchVersion,
      language = language,
      playerMemorySummary = playerMemorySummary,
      playerName = playerName,
    )

  fun streamCoachingAdvice(
    question: String,
    champion: ChampionData,
    lane: Lane,
    enemies: List<ChampionData>,
    patchVersion: String,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
    playerMemorySummary: String = "",
    playerName: String = "",
    bypassCache: Boolean = false,
  ): Flow<CoachStreamEvent> = flow {
    val cacheKey =
      buildCacheKey(
        question = question,
        champion = champion,
        lane = lane,
        enemies = enemies,
        patchVersion = patchVersion,
        language = language,
        playerMemorySummary = playerMemorySummary,
      )

    val cached = if (bypassCache) null else lookupCache(cacheKey, patchVersion)
    if (cached != null) {
      emit(
        CoachStreamEvent.Completed(
          finalText = cached.responseText,
          modelId = cached.modelId,
          modelLabel = cached.modelLabel,
          fromCache = true,
        )
      )
      return@flow
    }

    val now = System.currentTimeMillis()
    val keyStatus = secureKeyStore?.keyStatusFlow?.value ?: ExternalApiKeyStatus()
    val candidates =
      buildCandidateModels(
        preferredModelId = preferredModelId,
        keyStatus = keyStatus,
        nowMs = now,
      )

    if (candidates.isEmpty()) {
      val requestedSpec = AiModelCatalog.findById(preferredModelId)
      val errMsg =
        if (language == AppLanguage.ES) {
          "Aún no has añadido una clave de API gratuita para ${requestedSpec.provider.shortLabel}. Pulsa el botón de la llave para añadirla (BYOK) o usa la guía del entrenador sin conexión"
        } else {
          "No API key saved for ${requestedSpec.provider.shortLabel}. Tap the key icon to add one (BYOK) or use Offline Playbook."
        }
      emit(
        CoachStreamEvent.Error(
          message = errMsg,
          kind = CoachErrorKind.INVALID_KEY,
          failedModelId = preferredModelId,
          suggestedFallbackModelId = suggestNextModelId(preferredModelId, keyStatus, now),
        )
      )
      return@flow
    }

    val prompt =
      CoachPromptAndErrorUtils.buildTacticalPrompt(
        question = question,
        champion = champion,
        lane = lane,
        enemies = enemies,
        patchVersion = patchVersion,
        language = language,
        playerMemorySummary = playerMemorySummary,
        playerName = playerName,
      )
    val isManualLock = preferredModelId != AiModelCatalog.AUTO_MODEL_ID
    var lastError: Throwable? = null
    var lastFailedModelId = candidates.first().id

    for ((index, modelSpec) in candidates.withIndex()) {
      val isFallbackAttempt = index > 0
      val accumulated = StringBuilder()

      try {
        val apiKey = secureKeyStore?.getKey(modelSpec.provider).orEmpty()
        if (apiKey.isBlank()) {
          throw ExternalAiHttpException(401, modelSpec.provider, "Missing saved API key")
        }
        withTimeout(40_000L) {
          externalClient.streamTextCompletion(modelSpec, apiKey, prompt).collect { partial ->
            accumulated.clear()
            accumulated.append(partial)
            emit(
              CoachStreamEvent.Chunk(
                accumulatedText = partial,
                modelId = modelSpec.id,
                modelLabel = modelSpec.displayName,
              )
            )
          }
        }

        val finalText = accumulated.toString().trim()
        if (finalText.isNotEmpty()) {
          clearCooldown(modelSpec.id)
          saveToCache(
            cacheKey = cacheKey,
            question = question,
            champion = champion,
            lane = lane,
            patchVersion = patchVersion,
            language = language,
            responseText = finalText,
            modelSpec = modelSpec,
          )
          emit(
            CoachStreamEvent.Completed(
              finalText = finalText,
              modelId = modelSpec.id,
              modelLabel = modelSpec.displayName,
              fromCache = false,
              isFallbackUsed = isFallbackAttempt,
            )
          )
          return@flow
        } else {
          lastError = IllegalStateException("Empty response from ${modelSpec.displayName}")
          lastFailedModelId = modelSpec.id
        }
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          Log.w(TAG, "${modelSpec.displayName} timed out (partial=${accumulated.isNotEmpty()})", e)
          val partial = accumulated.toString().trim()
          if (partial.isNotEmpty()) {
            saveToCache(
              cacheKey = cacheKey,
              question = question,
              champion = champion,
              lane = lane,
              patchVersion = patchVersion,
              language = language,
              responseText = partial,
              modelSpec = modelSpec,
            )
            emit(
              CoachStreamEvent.Completed(
                finalText = partial,
                modelId = modelSpec.id,
                modelLabel = modelSpec.displayName,
                fromCache = false,
                isFallbackUsed = isFallbackAttempt,
              )
            )
            return@flow
          }
          markCooldown(modelSpec.id)
          lastError = e
          lastFailedModelId = modelSpec.id
          if (isManualLock) break
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "${modelSpec.displayName} failed (${e::class.simpleName}): ${e.message}", e)
        lastError = e
        lastFailedModelId = modelSpec.id
        val kind = classifyError(e)
        if (kind == CoachErrorKind.QUOTA_LIMIT || shouldFallbackToSecondaryModel(e)) {
          markCooldown(modelSpec.id)
        }
        if (isManualLock) break
        if (kind == CoachErrorKind.NETWORK && !shouldFallbackToSecondaryModel(e)) {
          break
        }
      }
    }

    val finalThrowable = lastError ?: IllegalStateException("No AI models succeeded")
    val suggested =
      suggestNextModelId(
        excludingModelId = lastFailedModelId,
        keyStatus = keyStatus,
        nowMs = System.currentTimeMillis(),
      )
    val msg =
      if (finalThrowable is TimeoutCancellationException) {
        if (language == AppLanguage.ES) {
          "Se agotó el tiempo de conexión con el modelo ${AiModelCatalog.findById(lastFailedModelId).displayName}. Prueba otro modelo o inténtalo de nuevo"
        } else {
          "Timed out waiting for ${AiModelCatalog.findById(lastFailedModelId).displayName}. Try switching models or retry."
        }
      } else {
        buildDetailedErrorMessage(finalThrowable, language)
      }

    emit(
      CoachStreamEvent.Error(
        message = msg,
        kind = classifyError(finalThrowable),
        failedModelId = lastFailedModelId,
        suggestedFallbackModelId = suggested,
      )
    )
  }

  private fun markCooldown(modelId: String, durationMs: Long = MODEL_COOLDOWN_MS) {
    val expiry = System.currentTimeMillis() + durationMs
    cooldownUntilByModel[modelId] = expiry
    pruneExpiredCooldowns(System.currentTimeMillis())
  }

  private fun clearCooldown(modelId: String) {
    cooldownUntilByModel.remove(modelId)
    _activeCooldownsFlow.value = cooldownUntilByModel.keys.toSet()
  }

  private fun pruneExpiredCooldowns(nowMs: Long) {
    cooldownUntilByModel.entries.removeIf { it.value <= nowMs }
    _activeCooldownsFlow.value = cooldownUntilByModel.keys.toSet()
  }

  private suspend fun lookupCache(cacheKey: String, patchVersion: String): AiCoachCacheEntity? {
    val memHit =
      synchronized(memoryCache) {
        val mem = memoryCache[cacheKey]
        if (mem != null && mem.patchVersion == patchVersion) mem else null
      }
    if (memHit != null) {
      gameDao?.incrementCoachCacheHit(cacheKey, System.currentTimeMillis())
      return memHit
    }
    val entity = gameDao?.getCoachCacheEntry(cacheKey) ?: return null
    if (entity.patchVersion != patchVersion) {
      gameDao.deleteCoachCacheEntry(cacheKey)
      return null
    }
    val ageMs = System.currentTimeMillis() - entity.createdAt
    if (ageMs > CACHE_TTL_MS) {
      gameDao.deleteCoachCacheEntry(cacheKey)
      return null
    }
    gameDao.incrementCoachCacheHit(cacheKey, System.currentTimeMillis())
    synchronized(memoryCache) { memoryCache[cacheKey] = entity }
    return entity
  }

  private suspend fun saveToCache(
    cacheKey: String,
    question: String,
    champion: ChampionData,
    lane: Lane,
    patchVersion: String,
    language: AppLanguage,
    responseText: String,
    modelSpec: AiModelSpec,
  ) {
    val now = System.currentTimeMillis()
    val entry =
      AiCoachCacheEntity(
        cacheKey = cacheKey,
        normalizedQuestion = CoachPromptAndErrorUtils.normalizeQuestion(question),
        championId = champion.id,
        lane = lane.name,
        patchVersion = patchVersion,
        languageCode = language.code,
        responseText = responseText,
        modelId = modelSpec.id,
        modelLabel = modelSpec.displayName,
        createdAt = now,
        lastAccessedAt = now,
      )
    synchronized(memoryCache) { memoryCache[cacheKey] = entry }
    gameDao?.let { dao ->
      dao.upsertCoachCacheEntry(entry)
      dao.pruneExpiredCoachCache(now - CACHE_TTL_MS, patchVersion)
      dao.trimCoachCacheToLimit(MAX_DB_CACHE_ENTRIES)
    }
  }

  internal fun buildCandidateModels(
    preferredModelId: String,
    keyStatus: ExternalApiKeyStatus,
    nowMs: Long = System.currentTimeMillis(),
  ): List<AiModelSpec> {
    pruneExpiredCooldowns(nowMs)
    if (preferredModelId != AiModelCatalog.AUTO_MODEL_ID) {
      val spec = AiModelCatalog.findById(preferredModelId)
      if (spec.id == AiModelCatalog.AUTO_MODEL_ID) return emptyList()
      if (spec.provider.requiresApiKey && !keyStatus.hasKeyFor(spec.provider)) return emptyList()
      return listOf(spec)
    }

    val pool = mutableListOf<AiModelSpec>()
    if (keyStatus.hasAiStudioKey) {
      pool += AiModelCatalog.AI_STUDIO_FLASH
      pool += AiModelCatalog.AI_STUDIO_FLASH_LITE
      pool += AiModelCatalog.AI_STUDIO_FLASH_3_8
    }
    if (keyStatus.hasGroqKey) {
      pool += AiModelCatalog.GROQ_LLAMA_70B
      pool += AiModelCatalog.GROQ_LLAMA_8B
    }
    if (keyStatus.hasOpenRouterKey) {
      pool += AiModelCatalog.OPENROUTER_FREE
      pool += AiModelCatalog.OPENROUTER_GEMMA_FREE
      pool += AiModelCatalog.OPENROUTER_NEMOTRON_VL_FREE
    }

    val healthy = pool.filter { (cooldownUntilByModel[it.id] ?: 0L) <= nowMs }
    val cooling = pool.filter { (cooldownUntilByModel[it.id] ?: 0L) > nowMs }
    return healthy + cooling
  }

  internal fun suggestNextModelId(
    excludingModelId: String,
    keyStatus: ExternalApiKeyStatus,
    nowMs: Long = System.currentTimeMillis(),
  ): String? {
    val autoPool =
      buildCandidateModels(
        preferredModelId = AiModelCatalog.AUTO_MODEL_ID,
        keyStatus = keyStatus,
        nowMs = nowMs,
      )
    return autoPool
      .firstOrNull { it.id != excludingModelId && (cooldownUntilByModel[it.id] ?: 0L) <= nowMs }
      ?.id ?: autoPool.firstOrNull { it.id != excludingModelId }?.id
  }

  internal fun buildTacticalPrompt(
    question: String,
    champion: ChampionData,
    lane: Lane,
    enemies: List<ChampionData>,
    patchVersion: String,
    language: AppLanguage,
    playerMemorySummary: String = "",
    playerName: String = "",
  ): String =
    CoachPromptAndErrorUtils.buildTacticalPrompt(
      question = question,
      champion = champion,
      lane = lane,
      enemies = enemies,
      patchVersion = patchVersion,
      language = language,
      playerMemorySummary = playerMemorySummary,
      playerName = playerName,
    )

  companion object {
    private const val TAG = "RiftCoachService"
    const val MODEL_COOLDOWN_MS = 120_000L
    const val CACHE_TTL_MS = 86_400_000L * 7
    const val MAX_DB_CACHE_ENTRIES = 10000

    fun normalizeQuestion(question: String): String =
      CoachPromptAndErrorUtils.normalizeQuestion(question)

    fun buildCacheKey(
      question: String,
      champion: ChampionData?,
      lane: Lane,
      enemies: List<ChampionData>,
      patchVersion: String,
      language: AppLanguage,
      playerMemorySummary: String = "",
    ): String =
      CoachPromptAndErrorUtils.buildCacheKey(
        question = question,
        champion = champion,
        lane = lane,
        enemies = enemies,
        patchVersion = patchVersion,
        language = language,
        playerMemorySummary = playerMemorySummary,
      )

    fun classifyError(e: Throwable): CoachErrorKind = CoachPromptAndErrorUtils.classifyError(e)
    fun shouldFallbackToSecondaryModel(e: Throwable): Boolean = CoachPromptAndErrorUtils.shouldFallbackToSecondaryModel(e)
    fun buildDetailedErrorMessage(e: Throwable, language: AppLanguage): String = CoachPromptAndErrorUtils.buildDetailedErrorMessage(e, language)
  }
}
