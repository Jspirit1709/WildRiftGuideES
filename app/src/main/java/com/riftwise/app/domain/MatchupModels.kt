package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.LaneDifficulty

data class EnemyMatchupAnalysis(
  val enemy: ChampionData,
  val advantageScore: Int,
  val verdict: LaneDifficulty,
  val threatScore: Int,
  val isLikelyLaneOpponent: Boolean,
  val dangerAbilitiesEn: String,
  val dangerAbilitiesTh: String,
  val tacticalTipEn: String,
  val tacticalTipTh: String,
  val keySpikeEn: String,
  val keySpikeTh: String,
  val isVerifiedRule: Boolean = false,
) {
  fun dangerAbilities(lang: AppLanguage) =
    if (lang == AppLanguage.ES) dangerAbilitiesTh else dangerAbilitiesEn

  fun tacticalTip(lang: AppLanguage) = if (lang == AppLanguage.ES) tacticalTipTh else tacticalTipEn

  fun keySpike(lang: AppLanguage) = if (lang == AppLanguage.ES) keySpikeTh else keySpikeEn
}

data class EnemyTeamThreatProfile(
  val apBurstScore: Int,
  val adDpsScore: Int,
  val healingScore: Int,
  val tankinessScore: Int,
  val attackSpeedScore: Int,
  val ccScore: Int,
  val critScore: Int,
  val diveScore: Int,
  val apThreats: List<ChampionData>,
  val adThreats: List<ChampionData>,
  val healingThreats: List<ChampionData>,
  val tankThreats: List<ChampionData>,
  val attackSpeedThreats: List<ChampionData>,
  val ccThreats: List<ChampionData>,
  val critThreats: List<ChampionData>,
  val diveThreats: List<ChampionData>,
)
