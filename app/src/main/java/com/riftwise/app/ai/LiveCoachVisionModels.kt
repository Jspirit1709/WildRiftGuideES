package com.riftwise.app.ai

import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane

enum class LiveScreenPhase(val labelES: String, val labelEn: String) {
  CHAMP_SELECT("Selección de campeones / draft", "Champ Select / Draft"),
  LOADING_SCREEN("Pantalla de carga", "Loading Screen"),
  IN_GAME("En partida / marcador", "In-Game / Scoreboard"),
  UNKNOWN("Analizar pantalla del juego", "Live Screen Scan"),
}

data class LivePickSuggestion(
  val championName: String,
  val resolvedChampion: ChampionData?,
  val reason: String,
)

data class LiveCoachAnalysisResult(
  val phase: LiveScreenPhase,
  val myChampion: ChampionData?,
  val detectedLane: Lane,
  val allies: List<ChampionData>,
  val enemies: List<ChampionData>,
  val skippedUnpickedCount: Int,
  val headline: String,
  val recommendedPicks: List<LivePickSuggestion>,
  val recommendedItems: List<String>,
  val earlyLanePlan: String,
  val threatAlert: String,
  val spokenBriefing: String,
  val usedModelLabel: String = "",
)

sealed interface LiveCoachOutcome {
  data class Success(val result: LiveCoachAnalysisResult) : LiveCoachOutcome

  data class Failure(val message: String) : LiveCoachOutcome
}

