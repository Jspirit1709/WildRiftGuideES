package com.riftwise.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.riftwise.app.data.local.SecureApiKeyStore
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchupRuleData
import com.riftwise.app.data.model.RuneData
import com.riftwise.app.data.model.SpellData
import com.riftwise.app.domain.engine.BuildAccuracyEngine
import com.riftwise.app.domain.engine.BuildAccuracyReport
import com.riftwise.app.domain.engine.ChampionScanMatcher
import com.riftwise.app.domain.engine.RawChampionScanPayload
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

  private val postGameSchema =
    Schema.obj(
      properties =
        mapOf(
          "result" to Schema.enumeration(values = listOf("WIN", "LOSS"), description = "Match outcome"),
          "myChampionName" to Schema.string(description = "Player champion name in English"),
          "detectedLane" to
            Schema.enumeration(
              values = listOf("BARON", "MID", "DRAGON", "SUPPORT", "JUNGLE", "UNKNOWN"),
              description = "Player lane",
            ),
          "kills" to Schema.integer(description = "Player kills"),
          "deaths" to Schema.integer(description = "Player deaths"),
          "assists" to Schema.integer(description = "Player assists"),
          "goldEarned" to Schema.integer(description = "Player total gold earned, 0 if unreadable"),
          "durationMinutes" to Schema.integer(description = "Match duration in whole minutes, 18 if unreadable"),
          "boughtItems" to
            Schema.array(
              items = Schema.string(),
              description = "Exact English Wild Rift item, boot, and enchant names bought by the player",
            ),
          "enemyChampions" to
            Schema.array(
              items = Schema.string(),
              description = "Enemy team champion names visible on scoreboard",
            ),
          "lessons" to
            Schema.array(
              items = Schema.string(),
              description = "Exactly 3 concise actionable post-game lessons",
            ),
          "spokenBriefing" to
            Schema.string(description = "2-3 sentence spoken summary of the 3 post-game lessons"),
          "confidenceNote" to Schema.string(description = "Short extraction note"),
        ),
      optionalProperties = listOf("goldEarned", "durationMinutes", "confidenceNote"),
    )

  private val postGameConfig by lazy {
    generationConfig {
      temperature = 0.25f
      maxOutputTokens = 1200
      responseMimeType = "application/json"
      responseSchema = postGameSchema
    }
  }

  private val primaryVisionModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AiModelCatalog.FIREBASE_FLASH.remoteModelId,
      generationConfig = postGameConfig,
    )
  }

  private val fallbackVisionModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AiModelCatalog.FIREBASE_FLASH_LITE.remoteModelId,
      generationConfig = postGameConfig,
    )
  }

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
  ): PostGameScanOutcome {
    val bitmap =
      withContext(Dispatchers.IO) { decodeScaledBitmapFromUri(uri) }
        ?: return PostGameScanOutcome.Failure(
          if (language == AppLanguage.TH) "ไม่สามารถเปิดไฟล์ภาพสกอร์บอร์ดได้" else "Unable to decode scoreboard screenshot."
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
  ): PostGameScanOutcome {
    val appCtx = context.applicationContext
    if (FirebaseApp.getApps(appCtx).isEmpty()) {
      try {
        FirebaseApp.initializeApp(appCtx)
      } catch (_: Exception) {
        // Handled cleanly below
      }
    }
    val keyStatus = secureKeyStore?.keyStatusFlow?.value ?: ExternalApiKeyStatus()
    val candidates = buildVisionCandidates(preferredModelId, keyStatus)
    if (candidates.isEmpty()) {
      return PostGameScanOutcome.Failure(
        if (language == AppLanguage.TH) {
          "ไม่พบโมเดล Vision ที่พร้อมใช้งาน กรุณาใส่ Key (AI Studio / Groq) หรือสลับกลับ Auto"
        } else {
          "No vision-capable model available. Add an AI Studio / Groq key or switch to Auto."
        }
      )
    }

    val scaledBitmap = withContext(Dispatchers.Default) { prepareScaledBitmap(sourceBitmap) }
    val prompt = buildScoreboardPrompt(fallbackChampion, fallbackLane, patchVersion, language)
    val isManualLock = preferredModelId != AiModelCatalog.AUTO_MODEL_ID
    var lastError: Exception? = null

    for (spec in candidates) {
      try {
        val rawJson =
          if (spec.provider == AiProviderId.FIREBASE_AI) {
            val fbModel =
              if (spec.id == AiModelCatalog.FIREBASE_FLASH_LITE.id) fallbackVisionModel
              else primaryVisionModel
            val contentInput = content {
              image(scaledBitmap)
              text(prompt)
            }
            withTimeout(40_000L) { fbModel.generateContent(contentInput) }.text?.trim().orEmpty()
          } else {
            val apiKey = secureKeyStore?.getKey(spec.provider).orEmpty()
            if (apiKey.isBlank()) throw ExternalAiHttpException(401, spec.provider, "Missing API key")
            withTimeout(40_000L) {
              externalClient.generateVisionJson(spec, apiKey, scaledBitmap, prompt)
            }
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
          if (isManualLock) break
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "Post-game scan failed on ${spec.displayName}: ${e.message}", e)
        lastError = e
        if (isManualLock) break
      }
    }

    val msg =
      lastError?.let { GeminiCoachService.buildDetailedErrorMessage(it, language) }
        ?: if (language == AppLanguage.TH) {
          "ไม่สามารถอ่านผลสกอร์บอร์ดได้ ลองเลือกภาพที่เห็นไอเทมและ KDA ชัดเจน"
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

  @Suppress("UNCHECKED_CAST")
  internal fun parseScoreboardDraft(jsonString: String, catalog: List<ChampionData>): PostGameScanDraft =
    PostGameVisionHelpers.parseScoreboardDraft(jsonString, catalog, matcher)

  private fun buildOfflineThreeLessons(
    draft: PostGameScanDraft,
    language: AppLanguage,
  ): List<String> = PostGameVisionHelpers.buildOfflineThreeLessons(draft, language)

  private fun buildVisionCandidates(
    preferredModelId: String,
    keyStatus: ExternalApiKeyStatus,
  ): List<AiModelSpec> = PostGameVisionHelpers.buildVisionCandidates(preferredModelId, keyStatus)

  private fun decodeScaledBitmapFromUri(uri: Uri): Bitmap? =
    PostGameVisionHelpers.decodeScaledBitmapFromUri(context, uri)

  private fun prepareScaledBitmap(source: Bitmap): Bitmap =
    PostGameVisionHelpers.prepareScaledBitmap(source)

  private fun buildScoreboardPrompt(language: AppLanguage): String =
    PostGameVisionHelpers.buildScoreboardPrompt(language)
}
