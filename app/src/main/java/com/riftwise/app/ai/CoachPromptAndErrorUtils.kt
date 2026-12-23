package com.riftwise.app.ai

import android.content.Context
import android.util.Log
import com.riftwise.app.data.local.AiCoachCacheEntity
import com.riftwise.app.data.local.GameDao
import com.riftwise.app.core.SecureApiKeyStore
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiCoachService"
private const val MAX_MEMORY_CACHE_ENTRIES = 1000
private const val MAX_DB_CACHE_ENTRIES = 10000
private const val CACHE_TTL_MS = 30L * 24L * 60L * 60L * 1000L
private const val MODEL_COOLDOWN_MS = 30_000L


sealed class CoachStreamEvent {
  data class Chunk(
    val accumulatedText: String,
    val modelId: String = "",
    val modelLabel: String = "",
  ) : CoachStreamEvent()

  data class Completed(
    val finalText: String,
    val modelId: String,
    val modelLabel: String,
    val fromCache: Boolean = false,
    val isFallbackUsed: Boolean = false,
  ) : CoachStreamEvent()

  data class Error(
    val message: String,
    val kind: CoachErrorKind = CoachErrorKind.UNKNOWN,
    val failedModelId: String = "",
    val suggestedFallbackModelId: String? = null,
  ) : CoachStreamEvent()
}

enum class CoachErrorKind {
  NETWORK,
  INVALID_KEY,
  QUOTA_LIMIT,
  CONTENT_BLOCKED,
  APP_CHECK,
  UNKNOWN,
  OTHER,
}


internal object CoachPromptAndErrorUtils {
    fun normalizeQuestion(question: String): String =
      question.trim().lowercase().replace(Regex("\\s+"), " ")

    fun buildCacheKey(
      question: String,
      champion: ChampionData?,
      lane: Lane,
      enemies: List<ChampionData>,
      patchVersion: String,
      language: AppLanguage,
      playerMemorySummary: String = "",
    ): String {
      val enemyKey = enemies.map { it.id }.sorted().joinToString(",")
      val canonical =
        listOf(
            champion?.id.orEmpty(),
            lane.name,
            enemyKey,
            patchVersion.trim(),
            language.code,
            normalizeQuestion(question),
            playerMemorySummary.trim(),
          )
          .joinToString("|")
      val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(StandardCharsets.UTF_8))
      return digest.joinToString("") { "%02x".format(it) }
    }

    fun classifyError(e: Throwable): CoachErrorKind {
      if (e is ExternalAiHttpException) {
        return when (e.statusCode) {
          401, 403 -> CoachErrorKind.INVALID_KEY
          429 -> CoachErrorKind.QUOTA_LIMIT
          else -> CoachErrorKind.UNKNOWN
        }
      }
      val combined =
        buildString {
            append(e::class.simpleName.orEmpty())
            append(' ')
            append(e.localizedMessage.orEmpty())
            append(' ')
            append(e.message.orEmpty())
            e.cause?.let { c ->
              append(' ')
              append(c::class.simpleName.orEmpty())
              append(' ')
              append(c.message.orEmpty())
            }
          }
          .lowercase()

      return when {
        "app check" in combined || "attestation" in combined ->
          CoachErrorKind.APP_CHECK
        "safety" in combined || "blocked" in combined || "content_filter" in combined || "content filter" in combined ->
          CoachErrorKind.CONTENT_BLOCKED
        "401" in combined || "403" in combined || "invalid api key" in combined || "incorrect api key" in combined || "unauthorized" in combined ->
          CoachErrorKind.INVALID_KEY
        "quota" in combined ||
          "429" in combined ||
          "resource_exhausted" in combined ||
          "resource exhausted" in combined ||
          "rate limit" in combined ||
          "ratelimit" in combined ||
          "too many requests" in combined ||
          ("limit" in combined && ("exceeded" in combined || "reached" in combined || "exhausted" in combined)) ->
          CoachErrorKind.QUOTA_LIMIT
        "unable to resolve host" in combined ||
          "network" in combined ||
          "connect" in combined ||
          "unknownhost" in combined -> CoachErrorKind.NETWORK
        else -> CoachErrorKind.UNKNOWN
      }
    }

    fun shouldFallbackToSecondaryModel(e: Throwable): Boolean {
      if (e is ExternalAiHttpException) {
        return e.statusCode == 429 || e.statusCode >= 500 || e.statusCode == 408 || e.statusCode == 400 || e.statusCode == 404
      }
      val kind = classifyError(e)
      if (kind == CoachErrorKind.QUOTA_LIMIT || kind == CoachErrorKind.CONTENT_BLOCKED) return true
      val combined = "${e::class.simpleName.orEmpty()} ${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
      return "503" in combined ||
        "500" in combined ||
        "502" in combined ||
        "504" in combined ||
        "429" in combined ||
        "400" in combined ||
        "404" in combined ||
        "unavailable" in combined ||
        "overloaded" in combined ||
        "end of input" in combined ||
        "empty response" in combined ||
        "does not support" in combined ||
        "unsupported" in combined ||
        "jsonexception" in combined ||
        "timeout" in combined
    }

    fun buildDetailedErrorMessage(e: Throwable, language: AppLanguage): String {
      val raw = e.localizedMessage ?: e.message ?: e::class.simpleName.orEmpty()
      return when (classifyError(e)) {
        CoachErrorKind.APP_CHECK ->
          if (language == AppLanguage.ES) {
            "Falló la verificación de seguridad ($raw). Comprueba tu conexión o usa una clave gratuita externa (Groq / OpenRouter / AI Studio)"
          } else {
            "Security attestation failed ($raw). Please check your connection or use an external free key (Groq/OpenRouter/AI Studio)."
          }
        CoachErrorKind.CONTENT_BLOCKED ->
          if (language == AppLanguage.ES) {
            "El contenido fue bloqueado por el filtro de seguridad del modelo de IA ($raw). Prueba con una imagen más clara o cambia a otro modelo"
          } else {
            "Content was filtered by AI safety guidelines ($raw). Try a clearer image or switch to another model."
          }
        CoachErrorKind.UNKNOWN, CoachErrorKind.OTHER ->
          if (language == AppLanguage.ES) {
            "El modelo de IA no pudo procesar o devolvió una respuesta vacía ($raw). Prueba a cambiar de modelo de IA (se recomienda Gemini 3.5 Flash-Lite / Groq) o usa la 'Guía de coach offline' de inmediato"
          } else {
            "The AI model could not process or returned an empty response ($raw). Try switching models (e.g. Gemini 3.5 Flash-Lite / Groq) or use the Offline Playbook."
          }
        CoachErrorKind.INVALID_KEY ->
          if (language == AppLanguage.ES) {
            "La API Key guardada no es válida o ha caducado ($raw). Verifica la clave en la página de ajustes de clave gratuita"
          } else {
            "The saved external API key was rejected ($raw). Please verify or replace your key."
          }
        CoachErrorKind.QUOTA_LIMIT ->
          if (language == AppLanguage.ES) {
            "La cuota de este modelo está llena temporalmente (hora punta / límite de velocidad). Pulsa para cambiar a otro modelo abajo, añade una clave gratuita adicional o usa la 'Guía de coach offline' de inmediato ($raw)"
          } else {
            "This model hit a temporary rate/quota limit. Switch to another free model below, add a free API key, or open the Offline Playbook. ($raw)"
          }
        CoachErrorKind.NETWORK ->
          if (language == AppLanguage.ES) {
            "No se pudo conectar a la red ($raw). Comprueba tu conexión a internet o usa la 'Guía de coach offline'"
          } else {
            "Network connection error ($raw). Check your internet connection or use Offline Playbook."
          }
        CoachErrorKind.UNKNOWN, CoachErrorKind.OTHER ->
          if (language == AppLanguage.ES) {
            "Error al conectar con AI Coach: $raw"
          } else {
            "AI Coach error: $raw"
          }
      }
    }


  internal fun buildTacticalPrompt(
    question: String,
    champion: ChampionData?,
    lane: Lane,
    enemies: List<ChampionData>,
    patchVersion: String,
    language: AppLanguage,
    playerMemorySummary: String = "",
    playerName: String = "",
  ): String {
    val langInstruction =
      if (language == AppLanguage.ES) {
        "Respond strictly in clear, concise, practical Spanish gaming language (use English champion/item names like Stasis, QSS, Anti-Heal as players naturally do)."
      } else {
        "Respond strictly in clear, concise, practical English."
      }
    val playerContext =
      if (playerName.isNotBlank()) {
        "Player Name: $playerName (address them by name when giving personalized advice)."
      } else {
        ""
      }
    val champContext =
      champion?.let {
        val loadout = it.resolveForLane(lane)
        "Player Champion: ${it.nameEn} (${it.roles.joinToString("/")}, Damage: ${it.damageType.name}, Lane: ${lane.labelEn} [${if (loadout.isPrimaryOrListedLane) "Listed Role" else "Rol fuera del meta"}], Power Curve E/M/L: ${it.earlyPower}/${it.midPower}/${it.latePower}, Skill Order: ${loadout.skillOrder}, Keystone: ${loadout.keystoneId}, Spells: ${loadout.spellIds.joinToString(" + ")}, Starter: ${loadout.starterItemId}, Core Items: ${loadout.coreItemIds.joinToString(", ")}, Boots/Active: ${loadout.bootsId} + ${loadout.enchantId}, Lane Condition: ${loadout.conditionNoteEn})."
      } ?: "No specific champion locked yet (Lane: ${lane.labelEn})."

    val champFactSheet =
      champion?.let {
        val counters = it.counterChampionIds.take(5).joinToString(", ").ifBlank { "None" }
        val favorable = it.favorableAgainstIds.take(5).joinToString(", ").ifBlank { "None" }
        val strengths = it.strengthsEn.take(2).joinToString("; ").ifBlank { "Balanced kit" }
        val weaknesses = it.weaknessesEn.take(2).joinToString("; ").ifBlank { "Standard positioning" }
        "\nGrounded Champion Fact Sheet: Strengths=[$strengths] | Weaknesses=[$weaknesses] | Watch Out (Hard Counters)=[$counters] | Favorable Matchups=[$favorable]."
      } ?: ""

    val enemyContext =
      if (enemies.isEmpty()) {
        "Enemy Team: Not specified."
      } else {
        val enemySummary =
          enemies.joinToString(", ") { e ->
            val relation =
              when {
                champion != null && e.id in champion.counterChampionIds -> " [HARD COUNTER]"
                champion != null && e.id in champion.favorableAgainstIds -> " [FAVORABLE]"
                else -> ""
              }
            val threats = e.threatTags.take(2).joinToString("/").ifBlank { e.damageType.name }
            "${e.nameEn} (${e.damageType.name}, $threats)$relation"
          }
        val adCount = enemies.count { it.damageType.name == "AD" }
        val apCount = enemies.count { it.damageType.name == "AP" }
        val hybridCount = enemies.size - adCount - apCount
        "Enemy Team (up to 5, Damage Split AD:$adCount AP:$apCount Mix:$hybridCount): $enemySummary."
      }
    val memoryBlock =
      if (playerMemorySummary.isNotBlank()) {
        "\nPlayer History & Habits (tailor advice to fix recurring gaps): $playerMemorySummary"
      } else ""

    return """
      You are an elite League of Legends: Wild Rift tactical coach (Patch $patchVersion).
      IMPORTANT: Ground your advice in the provided Champion Fact Sheet and strictly use Wild Rift Patch 7.3f mechanics, P/Q/W/E/R ability labels, Wild Rift items (Active boot-slot items like Stasis/Quicksilver/Gargoyle/Glory/Locket/Mikael's/Stridebreaker/Goredrinker/Galeforce, Yun Tal Wildarrows, Hexoptics C44, Kaenic Rookern, Statikk Shiv [hybrid on-hit, NO crit], Amaranth's Twinguard, Heartsteel, Oceanid's Trident, Sundered Sky, Terminus, Echoes of Helia, Yordle Trap, Gluttonous Greaves, Boots of Mana/Dynamism), and Wild Rift runes (no PC LoL Mythics, Doran's items, or retired items like Magnetic Blaster or Crystalline Reflector).
      CRITICAL: When recommending items, ALWAYS provide a FULL build of exactly 5 normal items + 1 boots (6 total slots). Do not stop at 3-4 items. Complete the build with 5 items and boots as standard in Wild Rift.
      $langInstruction
      $playerContext
      $champContext$champFactSheet
      $enemyContext$memoryBlock

      Give actionable, match-winning advice covering laning, lane-specific starter/spells (e.g. Smite for Jungle, Support Quest item + Exhaust for Support), itemization/Active timing, wave control, objective setup, and teamfight positioning as relevant to the player's question. Keep formatting crisp with 4-6 short bullet points so it is fast and easy to read before or during champion select.

      Player Question: $question
    """
      .trimIndent()
  }
}
