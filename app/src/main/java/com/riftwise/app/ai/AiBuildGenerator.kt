package com.riftwise.app.ai

import android.content.Context
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.core.SecureApiKeyStore
import com.riftwise.app.data.ai.AiModelCatalog
import com.riftwise.app.data.ai.AiModelSpec
import com.riftwise.app.data.ai.AiProviderId
import com.riftwise.app.data.ai.ExternalApiKeyStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Generador de builds de IA que recomienda items por fase (early, mid, late)
 * usando Gemini, Groq u otros modelos de visión/texto.
 */
sealed class AiBuildOutcome {
    data class Success(
        val earlyItems: List<String>,
        val midItems: List<String>,
        val lateItems: List<String>,
        val recommendedBoots: String,
        val recommendedEnchant: String,
        val explanation: String
    ) : AiBuildOutcome()

    data class Failure(val message: String) : AiBuildOutcome()
}

data class GamePhase(
    val name: String,
    val description: String,
    val goldTarget: Int
) {
    companion object {
        val EARLY = GamePhase("early", "Línea (0-10 min)", 2000)
        val MID = GamePhase("mid", "Mid game (10-20 min)", 6000)
        val LATE = GamePhase("late", "Late game (20+ min)", 12000)
    }
}

class AiBuildGenerator(private val context: Context) {
    private val externalClient by lazy { ExternalAiProvidersClient() }

    suspend fun generateBuild(
        champion: ChampionData,
        lane: Lane,
        language: AppLanguage = AppLanguage.ES,
        preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID
    ): AiBuildOutcome {
        val keyStore = SecureApiKeyStore(context.applicationContext)
        val keyStatus = keyStore.keyStatusFlow.value

        val candidates = buildTextCandidates(preferredModelId, keyStatus)
        if (candidates.isEmpty()) {
            return AiBuildOutcome.Failure(
                if (language == AppLanguage.ES) {
                    "No has configurado una clave de API (Gemini, Groq u OpenRouter). Añádela en Ajustes"
                } else {
                    "No API key configured. Add a Gemini, Groq, or OpenRouter key in Settings."
                }
            )
        }

        val prompt = buildBuildPrompt(champion, lane, language)
        var lastError: Exception? = null

        for (spec in candidates) {
            val apiKey = keyStore.getKey(spec.provider).orEmpty().trim()
            if (apiKey.isEmpty()) continue

            try {
                val rawJson = withTimeout(30_000L) {
                    externalClient.generateTextJson(
                        spec = spec,
                        apiKey = apiKey,
                        prompt = prompt
                    )
                }.trim()

                if (rawJson.isNotEmpty()) {
                    val parsed = parseBuildResponse(rawJson, champion, lane)
                    return AiBuildOutcome.Success(
                        earlyItems = parsed.earlyItems,
                        midItems = parsed.midItems,
                        lateItems = parsed.lateItems,
                        recommendedBoots = parsed.boots,
                        recommendedEnchant = parsed.enchant,
                        explanation = parsed.explanation
                    )
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = e
                } else {
                    throw e
                }
            } catch (e: Exception) {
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
            AiBuildOutcome.Failure(GeminiCoachService.buildDetailedErrorMessage(err, language))
        } else {
            AiBuildOutcome.Failure(
                if (language == AppLanguage.ES) {
                    "No se pudo generar la build. Intenta de nuevo o usa el modo manual."
                } else {
                    "Could not generate build. Try again or use manual mode."
                }
            )
        }
    }

    private fun buildTextCandidates(
        preferredModelId: String,
        keyStatus: ExternalApiKeyStatus
    ): List<AiModelSpec> {
        val autoPool = buildList {
            if (keyStatus.hasAiStudioKey) {
                add(AiModelCatalog.AI_STUDIO_FLASH)
                add(AiModelCatalog.AI_STUDIO_FLASH_LITE)
            }
            if (keyStatus.hasGroqKey) {
                add(AiModelCatalog.GROQ_LLAMA4_SCOUT)
            }
            if (keyStatus.hasOpenRouterKey) {
                add(AiModelCatalog.OPENROUTER_GEMMA_FREE)
                add(AiModelCatalog.OPENROUTER_NEMOTRON_VL_FREE)
            }
            AiModelCatalog.allKnownModels()
                .filter { keyStatus.hasKeyFor(it.provider) }
                .forEach { spec ->
                    if (!contains(spec)) add(spec)
                }
        }

        if (preferredModelId != AiModelCatalog.AUTO_MODEL_ID) {
            val spec = AiModelCatalog.findById(preferredModelId)
            if (spec.id != AiModelCatalog.AUTO_MODEL_ID && keyStatus.hasKeyFor(spec.provider)) {
                return listOf(spec) + autoPool.filter { it.id != spec.id }
            }
        }

        return autoPool
    }

    private fun buildBuildPrompt(champion: ChampionData, lane: Lane, language: AppLanguage): String {
        val lang = if (language == AppLanguage.ES) "Spanish" else "English"
        val champName = champion.displayName(language)
        val laneName = lane.labelES

        return """
You are a League of Legends: Wild Rift expert. Generate an optimal item build for $champName in $laneName lane.

Champion info:
- Name: ${champion.nameEn} (${champion.nameTh})
- Role: ${champion.roles.joinToString(", ")}
- Damage type: ${champion.damageType.labelEn}
- Primary lane: ${champion.lanes.firstOrNull()?.labelEn ?: lane.labelEn}
- Difficulty: ${champion.difficulty}/10
- Early power: ${champion.earlyPower}/10
- Mid power: ${champion.midPower}/10
- Late power: ${champion.latePower}/10

Current default build:
- Starter: ${champion.starterItemId}
- Core: ${champion.coreItemIds.joinToString(", ")}
- Boots: ${champion.defaultBootsId}
- Enchant: ${champion.defaultEnchantId}
- Keystone: ${champion.defaultKeystoneId}

Your task:
1. Recommend 3-4 items for EARLY phase (0-10 min, ~2000g). Include the starter and first core item.
2. Recommend 3-4 items for MID phase (10-20 min, ~6000g). Include boots and enchant.
3. Recommend 3-4 items for LATE phase (20+ min, ~12000g). Include final core items.
4. Recommend specific boots and enchant based on the matchup.
5. Provide a brief explanation in $lang why this build works.

Rules:
- Use EXACT item IDs from Wild Rift (e.g., "infinity_orb", "rabadons_deathcap", "sunfire_aegis").
- Prioritize items that counter the enemy team's damage type.
- Consider the champion's power spikes (early=${champion.earlyPower}, mid=${champion.midPower}, late=${champion.latePower}).
- For AP champs, prioritize magic penetration and ability power.
- For AD champs, prioritize attack damage, crit, or armor penetration.
- For tanks, prioritize health, armor, magic resist, and utility.
- For supports, prioritize utility, healing, shielding, and active items.

Return ONLY valid JSON in this exact format:
{
  "earlyItems": ["item_id_1", "item_id_2", "item_id_3"],
  "midItems": ["item_id_1", "item_id_2", "item_id_3"],
  "lateItems": ["item_id_1", "item_id_2", "item_id_3"],
  "boots": "item_id",
  "enchant": "item_id",
  "explanation": "Brief explanation in $lang"
}
        """.trimIndent()
    }

    private data class ParsedBuildResponse(
        val earlyItems: List<String>,
        val midItems: List<String>,
        val lateItems: List<String>,
        val boots: String,
        val enchant: String,
        val explanation: String
    )

    private fun parseBuildResponse(jsonString: String, champion: ChampionData, lane: Lane): ParsedBuildResponse {
        val cleanJson = ExternalAiModelDiscoveryUtils.extractJsonBlock(jsonString)
        val json = JSONObject(cleanJson)

        val earlyItems = json.optJSONArray("earlyItems")?.let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        } ?: listOf(champion.starterItemId)

        val midItems = json.optJSONArray("midItems")?.let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        } ?: champion.coreItemIds.take(3)

        val lateItems = json.optJSONArray("lateItems")?.let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        } ?: champion.coreItemIds.takeLast(3)

        val boots = json.optString("boots").takeIf { it.isNotBlank() } ?: champion.defaultBootsId
        val enchant = json.optString("enchant").takeIf { it.isNotBlank() } ?: champion.defaultEnchantId
        val explanation = json.optString("explanation", "Build optimizada para ${champion.nameEn}")

        return ParsedBuildResponse(
            earlyItems = earlyItems,
            midItems = midItems,
            lateItems = lateItems,
            boots = boots,
            enchant = enchant,
            explanation = explanation
        )
    }
}
