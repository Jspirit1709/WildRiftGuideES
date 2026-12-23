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


class PostGameVisionService(
  private val context: Context,
  private val matcher: ChampionScanMatcher = ChampionScanMatcher(),
  private val accuracyEngine: BuildAccuracyEngine = BuildAccuracyEngine(),
  private val secureKeyStore: SecureApiKeyStore? = null,
  private val externalClient: ExternalAiProvidersClient = ExternalAiProvidersClient(),
) {
  private val moshi: Moshi = Moshi.Builder().build()
  private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
  private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)

  suspend fun scanScoreboardUri(
    uri: Uri,
    champions: List<ChampionData>,
    items: List<ItemData>,
    runes: List<RuneData>,
    spells: List<SpellData>,
    matchupRules: List<MatchupRuleData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
    playerName: String = "",
  ): PostGameScanOutcome {
    val bitmap =
      withContext(Dispatchers.IO) { decodeScaledBitmapFromUri(uri) }
        ?: return PostGameScanOutcome.Failure(
          if (language == AppLanguage.ES) "No se pudo decodificar la captura del marcador." else "No se puede decodificar la captura de pantalla del marcador."
        )
    return scanScoreboardBitmap(
      sourceBitmap = bitmap,
      champions = champions,
      items = items,
      runes = runes,
      spells = spells,
      matchupRules = matchupRules,
      fallbackChampion = fallbackChampion,
      fallbackLane = fallbackLane,
      patchVersion = patchVersion,
      language = language,
      preferredModelId = preferredModelId,
      playerName = playerName,
    )
  }

  suspend fun scanScoreboardBitmap(
    sourceBitmap: Bitmap,
    champions: List<ChampionData>,
    items: List<ItemData>,
    runes: List<RuneData>,
    spells: List<SpellData>,
    matchupRules: List<MatchupRuleData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    preferredModelId: String = AiModelCatalog.AUTO_MODEL_ID,
    playerName: String = "",
  ): PostGameScanOutcome {
    val keyStatus = secureKeyStore?.keyStatusFlow?.value ?: ExternalApiKeyStatus()
    val candidates = buildVisionCandidates(preferredModelId, keyStatus)
    if (candidates.isEmpty()) {
      return PostGameScanOutcome.Failure(
        if (language == AppLanguage.ES) {
          "No hay modelo de visión disponible. Añade una clave de AI Studio / Groq o vuelve a Auto."
        } else {
          "No vision-capable model available. Add an AI Studio / Groq key or switch to Auto."
        }
      )
    }

    val scaledBitmap = withContext(Dispatchers.Default) { prepareScaledBitmap(sourceBitmap) }
    val prompt = buildScoreboardPrompt(fallbackChampion, fallbackLane, patchVersion, language, playerName)
    val isManualLock = preferredModelId != AiModelCatalog.AUTO_MODEL_ID
    var lastError: Exception? = null

    for (spec in candidates) {
      try {
        val apiKey = secureKeyStore?.getKey(spec.provider).orEmpty()
        if (apiKey.isBlank()) throw ExternalAiHttpException(401, spec.provider, "Missing API key")
        val rawJson =
          withTimeout(40_000L) {
            externalClient.generateVisionJson(spec, apiKey, scaledBitmap, prompt)
          }

        if (rawJson.isNotEmpty()) {
          val draft =
            parseScoreboardDraft(
              jsonString = rawJson,
              champions = champions,
              items = items,
              fallbackChampion = fallbackChampion,
              fallbackLane = fallbackLane,
              usedModelLabel = spec.displayName,
              language = language,
            )
          val report =
            draft.myChampion?.let { champ ->
              accuracyEngine.evaluate(
                myChampion = champ,
                lane = draft.detectedLane,
                enemies = draft.enemyChampions,
                boughtItems = draft.boughtItems,
                kills = draft.kills,
                deaths = draft.deaths,
                assists = draft.assists,
                goldEarned = draft.goldEarned,
                durationMinutes = draft.durationMinutes,
                allItems = items,
                allRunes = runes,
                allSpells = spells,
                explicitMatchupRules = matchupRules,
              )
            }
          val enrichedDraft =
            if (draft.lessons.isEmpty() && report != null) {
              draft.copy(
                lessons = buildOfflineThreeLessons(draft, report, language),
                spokenBriefing = buildOfflineThreeLessons(draft, report, language).joinToString(" "),
              )
            } else {
              draft
            }
          return PostGameScanOutcome.Success(PostGameEvaluationResult(enrichedDraft, report))
        }
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          lastError = e
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "Post-game scan failed on ${spec.displayName}: ${e.message}", e)
        lastError = e
        if (!GeminiCoachService.shouldFallbackToSecondaryModel(e) &&
          GeminiCoachService.classifyError(e) == CoachErrorKind.NETWORK
        ) {
          break
        }
      }
    }

    val msg =
      lastError?.let { GeminiCoachService.buildDetailedErrorMessage(it, language) }
        ?: if (language == AppLanguage.ES) {
          "No se pudieron extraer los datos del marcador. Prueba una captura más clara."
        } else {
          "Could not extract scoreboard details. Try a clearer post-game screenshot."
        }
    return PostGameScanOutcome.Failure(msg)
  }

  /** Re-evaluates build accuracy & generates 3 personalized lessons after manual edits or entry. */
  fun evaluateManualOrEdited(
    draft: PostGameScanDraft,
    items: List<ItemData>,
    runes: List<RuneData>,
    spells: List<SpellData>,
    matchupRules: List<MatchupRuleData>,
    language: AppLanguage,
    regenerateLessonsFromEngine: Boolean = false,
  ): PostGameEvaluationResult {
    val report =
      draft.myChampion?.let { champ ->
        accuracyEngine.evaluate(
          myChampion = champ,
          lane = draft.detectedLane,
          enemies = draft.enemyChampions,
          boughtItems = draft.boughtItems,
          kills = draft.kills,
          deaths = draft.deaths,
          assists = draft.assists,
          goldEarned = draft.goldEarned,
          durationMinutes = draft.durationMinutes,
          allItems = items,
          allRunes = runes,
          allSpells = spells,
          explicitMatchupRules = matchupRules,
        )
      }
    val finalLessons =
      if (regenerateLessonsFromEngine || draft.lessons.isEmpty()) {
        buildOfflineThreeLessons(draft, report, language)
      } else {
        draft.lessons.take(3)
      }
    val spoken =
      if (regenerateLessonsFromEngine || draft.spokenBriefing.isBlank()) {
        finalLessons.joinToString(". ")
      } else {
        draft.spokenBriefing
      }
    return PostGameEvaluationResult(
      draft = draft.copy(lessons = finalLessons, spokenBriefing = spoken),
      accuracyReport = report,
    )
  }

  private fun parseScoreboardDraft(
    jsonString: String,
    champions: List<ChampionData>,
    items: List<ItemData>,
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    usedModelLabel: String,
    language: AppLanguage,
  ): PostGameScanDraft =
    PostGameVisionHelpers.parseScoreboardDraft(
      jsonString = jsonString,
      champions = champions,
      items = items,
      fallbackChampion = fallbackChampion,
      fallbackLane = fallbackLane,
      usedModelLabel = usedModelLabel,
      language = language,
    )

  private fun buildOfflineThreeLessons(
    draft: PostGameScanDraft,
    report: BuildAccuracyReport?,
    language: AppLanguage,
  ): List<String> = PostGameVisionHelpers.buildOfflineThreeLessons(draft, report, language)

  private fun buildVisionCandidates(
    preferredModelId: String,
    keyStatus: ExternalApiKeyStatus,
  ): List<AiModelSpec> = PostGameVisionHelpers.buildVisionCandidates(preferredModelId, keyStatus)

  private fun decodeScaledBitmapFromUri(uri: Uri): Bitmap? =
    PostGameVisionHelpers.decodeScaledBitmapFromUri(context, uri)

  private fun prepareScaledBitmap(source: Bitmap): Bitmap =
    PostGameVisionHelpers.prepareScaledBitmap(source)

  private fun buildScoreboardPrompt(
    fallbackChampion: ChampionData?,
    fallbackLane: Lane,
    patchVersion: String,
    language: AppLanguage,
    playerName: String = "",
  ): String =
    PostGameVisionHelpers.buildScoreboardPrompt(
      fallbackChampion = fallbackChampion,
      fallbackLane = fallbackLane,
      patchVersion = patchVersion,
      language = language,
      playerName = playerName,
    )
}
