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
private const val MAX_MEMORY_CACHE_ENTRIES = 25
private const val MAX_DB_CACHE_ENTRIES = 250
private const val CACHE_TTL_MS = 14L * 24L * 60L * 60L * 1000L
private const val MODEL_COOLDOWN_MS = 60_000L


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
        "403" in combined || "app check" in combined || "attestation" in combined ->
          CoachErrorKind.APP_CHECK
        "401" in combined || "invalid api key" in combined || "incorrect api key" in combined ->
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
        return e.statusCode == 429 || e.statusCode >= 500 || e.statusCode == 408
      }
      val kind = classifyError(e)
      if (kind == CoachErrorKind.QUOTA_LIMIT) return true
      val combined = "${e::class.simpleName.orEmpty()} ${e.message.orEmpty()}".lowercase()
      return "503" in combined ||
        "500" in combined ||
        "502" in combined ||
        "504" in combined ||
        "unavailable" in combined ||
        "overloaded" in combined
    }

    fun buildDetailedErrorMessage(e: Throwable, language: AppLanguage): String {
      val raw = e.localizedMessage ?: e.message ?: e::class.simpleName.orEmpty()
      return when (classifyError(e)) {
        CoachErrorKind.APP_CHECK, CoachErrorKind.CONTENT_BLOCKED, CoachErrorKind.UNKNOWN, CoachErrorKind.OTHER ->
          if (language == AppLanguage.TH) {
            "การยืนยันสิทธิ์ BYOK App Check ไม่ผ่าน ($raw) คุณสามารถใส่ Key ฟรี (Groq / OpenRouter / AI Studio) หรือใช้ 'คู่มือโค้ชออฟไลน์' ได้ทันที"
          } else {
            "BYOK App Check attestation failed ($raw). You can add a free external API key (Groq/OpenRouter/AI Studio) or use Offline Playbook."
          }
        CoachErrorKind.INVALID_KEY ->
          if (language == AppLanguage.TH) {
            "API Key ที่บันทึกไว้ไม่ถูกต้องหรือหมดสิทธิ์ใช้งาน ($raw) กรุณาตรวจสอบ Key ในหน้าตั้งค่า Key ฟรี"
          } else {
            "The saved external API key was rejected ($raw). Please verify or replace your key."
          }
        CoachErrorKind.QUOTA_LIMIT ->
          if (language == AppLanguage.TH) {
            "โควตาโมเดลนี้เต็มชั่วคราว (ช่วงพีค / Rate Limit) กดสลับไปโมเดลอื่นด้านล่าง, ใส่ Key ฟรีเพิ่มเติม, หรือใช้ 'คู่มือโค้ชออฟไลน์' ได้ทันที ($raw)"
          } else {
            "This model hit a temporary rate/quota limit. Switch to another free model below, add a free API key, or open the Offline Playbook. ($raw)"
          }
        CoachErrorKind.NETWORK ->
          if (language == AppLanguage.TH) {
            "ไม่สามารถเชื่อมต่อเครือข่ายได้ ($raw) กรุณาตรวจสอบอินเทอร์เน็ต หรือใช้ 'คู่มือโค้ชออฟไลน์'"
          } else {
            "Network connection error ($raw). Check your internet connection or use Offline Playbook."
          }
        CoachErrorKind.UNKNOWN, CoachErrorKind.OTHER ->
          if (language == AppLanguage.TH) {
            "เชื่อมต่อ AI Coach ไม่สำเร็จ: $raw"
          } else {
            "AI Coach error: $raw"
          }
        else ->
          if (language == AppLanguage.TH) {
            "เชื่อมต่อ AI Coach ไม่สำเร็จ: $raw"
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
  ): String {
    val langInstruction =
      if (language == AppLanguage.TH) {
        "Respond strictly in clear, concise, practical Thai gaming language (use English champion/item names like Stasis, QSS, Anti-Heal where Thai players naturally use them)."
      } else {
        "Respond strictly in clear, concise, practical English."
      }
    val champContext =
      champion?.let {
        val loadout = it.resolveForLane(lane)
        "Player Champion: ${it.nameEn} (${it.roles.joinToString("/")}, Damage: ${it.damageType.name}, Lane: ${lane.labelEn} [${if (loadout.isPrimaryOrListedLane) "Listed Role" else "Off-Meta Role"}], Power Curve E/M/L: ${it.earlyPower}/${it.midPower}/${it.latePower}, Skill Order: ${loadout.skillOrder}, Keystone: ${loadout.keystoneId}, Spells: ${loadout.spellIds.joinToString(" + ")}, Starter: ${loadout.starterItemId}, Core Items: ${loadout.coreItemIds.joinToString(", ")}, Boots/Active: ${loadout.bootsId} + ${loadout.enchantId}, Lane Condition: ${loadout.conditionNoteEn})."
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
      $langInstruction
      $champContext$champFactSheet
      $enemyContext$memoryBlock
      
      Give actionable, match-winning advice covering laning, lane-specific starter/spells (e.g. Smite for Jungle, Support Quest item + Exhaust for Support), itemization/Active timing, wave control, objective setup, and teamfight positioning as relevant to the player's question. Keep formatting crisp with 4-6 short bullet points so it is fast and easy to read before or during champion select.
      
      Player Question: $question
    """
      .trimIndent()
  }
}
