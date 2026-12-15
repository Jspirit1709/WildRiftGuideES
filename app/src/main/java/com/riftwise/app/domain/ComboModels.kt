package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.ThreatTag

enum class ComboDifficulty(val labelEn: String, val labelTh: String) {
  BASIC("Basic", "Basic • พื้นฐาน"),
  MEDIUM("Medium", "Medium • ระดับกลาง"),
  HARD("Hard", "Hard • ขั้นสูง"),
}

enum class ComboSituation(val labelEn: String, val labelTh: String) {
  WAVE_CLEAR("Wave Clear", "เคลียร์เวฟ"),
  LANE_TRADE("Lane Trade", "เทรดเลน"),
  SOLO_KILL("Solo Kill", "โซโล่คิล"),
  TEAMFIGHT("Teamfight", "ทีมไฟต์"),
  ESCAPE_SURVIVAL("Escape / Survival", "เอาตัวรอด / หนีตาย"),
}

data class ChampionComboEntry(
  val id: String,
  val difficulty: ComboDifficulty,
  val situation: ComboSituation,
  val titleEn: String,
  val titleTh: String,
  val sequence: List<String>,
  val summaryEn: String,
  val summaryTh: String,
  val timingTipEn: String,
  val timingTipTh: String,
)

data class TeamSynergyPartner(
  val champion: ChampionData,
  val synergyScore: Int,
  val tagEn: String,
  val tagTh: String,
  val comboSequenceLabel: String,
  val reasonEn: String,
  val reasonTh: String,
)


internal fun combo(
  id: String,
  diff: ComboDifficulty,
  sit: ComboSituation,
  titleEn: String,
  titleTh: String,
  seq: List<String>,
  summaryEn: String,
  summaryTh: String,
  tipEn: String = "",
  tipTh: String = "",
) = ChampionComboEntry(
  id = id,
  difficulty = diff,
  situation = sit,
  titleEn = titleEn,
  titleTh = titleTh,
  sequence = seq,
  summaryEn = summaryEn,
  summaryTh = summaryTh,
  timingTipEn = tipEn,
  timingTipTh = tipTh,
)
