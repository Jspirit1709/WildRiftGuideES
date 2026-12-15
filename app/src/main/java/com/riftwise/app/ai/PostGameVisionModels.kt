package com.riftwise.app.ai

import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ItemData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.domain.BuildAccuracyReport

data class PostGameScanDraft(
  val isWin: Boolean,
  val myChampion: ChampionData?,
  val detectedLane: Lane,
  val kills: Int,
  val deaths: Int,
  val assists: Int,
  val goldEarned: Int,
  val durationMinutes: Int,
  val boughtItems: List<ItemData>,
  val enemyChampions: List<ChampionData>,
  val lessons: List<String>,
  val spokenBriefing: String,
  val usedModelLabel: String = "",
  val confidenceNote: String = "",
)

data class PostGameEvaluationResult(
  val draft: PostGameScanDraft,
  val accuracyReport: BuildAccuracyReport?,
)

sealed interface PostGameScanOutcome {
  data class Success(val result: PostGameEvaluationResult) : PostGameScanOutcome

  data class Failure(val message: String) : PostGameScanOutcome
}

