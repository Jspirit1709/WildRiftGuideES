package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.LaneDifficulty
import com.riftwise.app.data.model.MatchupRuleData
import com.riftwise.app.data.model.ThreatTag
import kotlin.math.roundToInt


class MatchupCounterEngine {
  fun analyzeMatchups(
    myChampion: ChampionData,
    myLane: Lane,
    enemies: List<ChampionData>,
    explicitRules: List<MatchupRuleData>,
  ): Pair<List<EnemyMatchupAnalysis>, EnemyTeamThreatProfile> {
    val analyses =
      enemies
        .map { enemy -> analyzeSingleEnemy(myChampion, myLane, enemy, explicitRules) }
        .sortedWith(
          compareByDescending<EnemyMatchupAnalysis> { it.threatScore }
            .thenBy { it.advantageScore }
            .thenByDescending { it.enemy.burstRating }
        )

    val profile = buildTeamThreatProfile(enemies)
    return analyses to profile
  }

  private fun analyzeSingleEnemy(
    myChamp: ChampionData,
    myLane: Lane,
    enemy: ChampionData,
    rules: List<MatchupRuleData>,
  ): EnemyMatchupAnalysis {
    val directRule =
      rules.firstOrNull { it.champAId == myChamp.id && it.champBId == enemy.id }
    val reverseRule =
      rules.firstOrNull { it.champAId == enemy.id && it.champBId == myChamp.id }

    val hasExplicitRule = directRule != null || reverseRule != null
    val isCounterListed = enemy.id in myChamp.counterChampionIds
    val isFavorableListed = enemy.id in myChamp.favorableAgainstIds
    val isVerified = hasExplicitRule || isCounterListed || isFavorableListed

    var score = 0.0
    val reasonsEn = mutableListOf<String>()
    val reasonsTh = mutableListOf<String>()

    when {
      directRule != null -> {
        score = directRule.advantageScore.toDouble()
        reasonsEn.add(directRule.tipEn)
        reasonsTh.add(directRule.tipTh)
      }
      reverseRule != null -> {
        score = -reverseRule.advantageScore.toDouble()
      }
      else -> {
        // Explicit roster counter/favorable relationships
        if (isCounterListed) score -= 2.8
        if (isFavorableListed) score += 2.8

        // Full 144x144 deterministic multi-factor rating matrix
        val (phaseDelta, burstVsTankDelta, ccVsMobilityDelta, sustainDelta, dpsTankDelta) =
          computeRatingDeltas(myChamp, myLane, enemy)

        score += phaseDelta * 0.45
        score += burstVsTankDelta * 0.25
        score += ccVsMobilityDelta * 0.22
        score += sustainDelta * 0.18
        score += dpsTankDelta * 0.20

        when {
          phaseDelta >= 1.8 -> {
            reasonsEn.add("Power curve favors you (${weightedCurve(myChamp, myLane)} vs ${weightedCurve(enemy, myLane)} phase tempo).")
            reasonsTh.add("La curva de poder en el carril te favorece (${weightedCurve(myChamp, myLane)} frente a ${weightedCurve(enemy, myLane)}); busca tomar la iniciativa")
          }
          phaseDelta <= -1.8 -> {
            reasonsEn.add("${enemy.nameEn} out-curves in this lane phase; respect spikes and farm cleanly.")
            reasonsTh.add("${enemy.nameTh} tiene ventaja en este carril; farmea con cuidado y espera tu pico de poder")
          }
        }
        when {
          ccVsMobilityDelta <= -2.0 -> {
            reasonsEn.add("${enemy.nameEn}'s CC (${enemy.ccRating}/10) threatens your mobility (${myChamp.mobilityRating}/10).")
            reasonsTh.add("El control de ${enemy.nameTh} (${enemy.ccRating}/10) limita tus movimientos; considera comprar Mercurio o llevar Purificación")
          }
          sustainDelta >= 2.5 -> {
            reasonsEn.add("Your sustain (${myChamp.sustainRating}/10) lets you win extended trades vs ${enemy.nameEn}.")
            reasonsTh.add("Tu capacidad de supervivencia (${myChamp.sustainRating}/10) te ayuda a ganar intercambios prolongados contra ${enemy.nameTh}")
          }
        }
      }
    }

    // Kit & ThreatTag tactical adjustments (applied across both Verified & Estimate pairs)
    if (
      ThreatTag.ASSASSIN_DIVE in enemy.threatTags &&
        myChamp.mobilityRating <= 4 &&
        myChamp.tankinessRating <= 4
    ) {
      score -= 1.6
      reasonsEn.add("${enemy.nameEn} can dive your immobile kit quickly.")
      reasonsTh.add("${enemy.nameTh} puede lanzarse fácilmente sobre ti si no tienes una habilidad de escape")
    }
    if (
      ThreatTag.HEAVY_CC in enemy.threatTags &&
        ChampionRole.ASSASSIN in myChamp.roles &&
        myChamp.tankinessRating <= 5
    ) {
      score -= 1.0
      reasonsEn.add("${enemy.nameEn}'s hard CC disrupts your dive windows.")
      reasonsTh.add("El control de ${enemy.nameTh} puede interrumpir tus intentos de entrar sobre el rival")
    }
    if (
      myChamp.damageType == DamageType.TRUE &&
        ThreatTag.HIGH_HP_TANK in enemy.threatTags
    ) {
      score += 1.8
      reasonsEn.add("Your True Damage cuts directly through ${enemy.nameEn}'s resistances.")
      reasonsTh.add("Tu daño verdadero atraviesa directamente la armadura y la vida de ${enemy.nameTh}")
    }
    if (
      enemy.id == "rammus" &&
        (ThreatTag.HIGH_ATTACK_SPEED in myChamp.threatTags ||
          ThreatTag.CRIT_HYPERCARRY in myChamp.threatTags)
    ) {
      score -= 2.8
      reasonsEn.add("Rammus W + Thornmail reflects your rapid auto-attacks.")
      reasonsTh.add("La habilidad W y la Malla de espinas de Rammus reflejan el daño de tus ataques consecutivos")
    }
    if (
      enemy.id == "sylas" &&
        myChamp.id in listOf("malphite", "leona", "nautilus", "orianna")
    ) {
      score -= 1.8
      reasonsEn.add("Sylas gains massive value stealing your high-impact teamfight Ultimate.")
      reasonsTh.add("Sylas obtiene mucha ventaja al robar tu definitiva de iniciación y aprovechar su escalado de poder de habilidad")
    }
    if (!hasExplicitRule && myChamp.earlyPower - enemy.earlyPower >= 3) {
      score += 0.8
      reasonsEn.add("You hold stronger early-game priority (${myChamp.earlyPower} vs ${enemy.earlyPower}).")
      reasonsTh.add("Tienes ventaja al principio de la partida (${myChamp.earlyPower} frente a ${enemy.earlyPower})")
    } else if (!hasExplicitRule && enemy.earlyPower - myChamp.earlyPower >= 3) {
      score -= 0.8
      reasonsEn.add("${enemy.nameEn} spikes earlier; respect levels 1-5.")
      reasonsTh.add("${enemy.nameTh} es más fuerte al principio; ten cuidado entre los niveles 1 y 5")
    }

    val clampedScore = score.roundToInt().coerceIn(-5, 5)
    val bothSkillCarry =
      myChamp.mobilityRating >= 6 &&
        enemy.mobilityRating >= 6 &&
        (myChamp.burstRating >= 7 || myChamp.dpsRating >= 7) &&
        (enemy.burstRating >= 7 || enemy.dpsRating >= 7)
    val verdict =
      when {
        clampedScore >= 2 -> LaneDifficulty.EASY
        clampedScore <= -2 -> LaneDifficulty.HARD
        directRule?.laneDifficulty == LaneDifficulty.SKILL || bothSkillCarry -> LaneDifficulty.SKILL
        else -> LaneDifficulty.EVEN
      }

    val isLaneMatch = myLane in enemy.lanes

    // Threat score: combines disadvantage, lane presence, burst/assassin dive/CC danger
    var threat = 42 - (clampedScore * 7)
    if (isLaneMatch) threat += 12
    if (ThreatTag.ASSASSIN_DIVE in enemy.threatTags && myChamp.tankinessRating <= 5) threat += 10
    if (ChampionRole.ASSASSIN in enemy.roles && myChamp.tankinessRating <= 4) threat += 8
    if (enemy.burstRating >= 9 && myChamp.tankinessRating <= 4) threat += 5
    if (ThreatTag.HEAVY_CC in enemy.threatTags) threat += 5
    if (ThreatTag.HEAVY_HEALING in enemy.threatTags) threat += 4
    if (enemy.tierRank.sortOrder <= 1) threat += 4
    val clampedThreat = threat.coerceIn(15, 99)

    val dangerEn = directRule?.dangerAbilitiesEn ?: buildDefaultDangerEn(enemy)
    val dangerTh = directRule?.dangerAbilitiesTh ?: buildDefaultDangerTh(enemy)

    val tipEn =
      reasonsEn.firstOrNull()
        ?: if (clampedScore >= 0) {
          "Press your mid-wave priority and punish ${enemy.nameEn}'s cooldown windows."
        } else {
          "Play around key defensive cooldowns and avoid extended trades when ${enemy.nameEn} spikes."
        }
    val tipTh =
      reasonsTh.firstOrNull()
        ?: if (clampedScore >= 0) {
          "Controla la oleada y presiona a ${enemy.nameTh} cuando sus habilidades principales estén recargándose"
        } else {
          "Mantén la distancia y espera a tener habilidades defensivas u objetos de contraataque antes de enfrentarte a ${enemy.nameTh}"
        }

    val spikeEn =
      directRule?.keySpikeEn
        ?: when {
          enemy.earlyPower >= 8 -> "Early (Lvl 1-5)"
          enemy.midPower >= 9 -> "Mid (1-2 Items)"
          else -> "Tarde (más de 3 artículos)"
        }
    val spikeTh =
      directRule?.keySpikeTh
        ?: when {
          enemy.earlyPower >= 8 -> "Inicio de partida (niveles 1-5)"
          enemy.midPower >= 9 -> "Mitad de partida (1-2 objetos)"
          else -> "Final de partida (3 o más objetos)"
        }

    return EnemyMatchupAnalysis(
      enemy = enemy,
      advantageScore = clampedScore,
      verdict = verdict,
      threatScore = clampedThreat,
      isLikelyLaneOpponent = isLaneMatch,
      dangerAbilitiesEn = dangerEn,
      dangerAbilitiesTh = dangerTh,
      tacticalTipEn = tipEn,
      tacticalTipTh = tipTh,
      keySpikeEn = spikeEn,
      keySpikeTh = spikeTh,
      isVerifiedRule = isVerified,
    )
  }

  private data class RatingDeltaTuple(
    val phaseDelta: Double,
    val burstVsTankDelta: Double,
    val ccVsMobilityDelta: Double,
    val sustainDelta: Double,
    val dpsTankDelta: Double,
  )

  private fun computeRatingDeltas(
    myChamp: ChampionData,
    myLane: Lane,
    enemy: ChampionData,
  ): RatingDeltaTuple {
    val phaseDelta = weightedCurveScore(myChamp, myLane) - weightedCurveScore(enemy, myLane)
    val myKillPressure = (myChamp.burstRating - enemy.tankinessRating).toDouble()
    val enemyKillPressure = (enemy.burstRating - myChamp.tankinessRating).toDouble()
    val burstVsTankDelta = (myKillPressure - enemyKillPressure) * 0.5
    val ccVsMobilityDelta =
      ((myChamp.ccRating - enemy.mobilityRating) - (enemy.ccRating - myChamp.mobilityRating)) * 0.45
    val sustainDelta = (myChamp.sustainRating - enemy.sustainRating).toDouble() * 0.55
    val dpsTankDelta =
      when {
        enemy.tankinessRating >= 7 && myChamp.dpsRating >= 7 -> 1.6
        enemy.tankinessRating >= 8 && myChamp.dpsRating <= 4 -> -1.4
        myChamp.tankinessRating >= 8 && enemy.dpsRating <= 4 -> 1.4
        else -> 0.0
      }
    return RatingDeltaTuple(phaseDelta, burstVsTankDelta, ccVsMobilityDelta, sustainDelta, dpsTankDelta)
  }

  private fun weightedCurveScore(champ: ChampionData, lane: Lane): Double =
    when (lane) {
      Lane.DRAGON -> champ.earlyPower * 0.25 + champ.midPower * 0.35 + champ.latePower * 0.40
      Lane.JUNGLE -> champ.earlyPower * 0.40 + champ.midPower * 0.40 + champ.latePower * 0.20
      Lane.BARON, Lane.MID, Lane.SUPPORT ->
        champ.earlyPower * 0.45 + champ.midPower * 0.35 + champ.latePower * 0.20
    }

  private fun weightedCurve(champ: ChampionData, lane: Lane): String =
    "%.1f".format(weightedCurveScore(champ, lane))

  private fun buildDefaultDangerEn(enemy: ChampionData): String {
    val firstTag = enemy.threatTags.firstOrNull()?.labelEn ?: enemy.damageType.labelEn
    val ult = enemy.abilities.lastOrNull()?.nameEn ?: "Ultimate"
    return "$firstTag • Watch out for $ult"
  }

  private fun buildDefaultDangerTh(enemy: ChampionData): String {
    val firstTag = enemy.threatTags.firstOrNull()?.labelES ?: enemy.damageType.labelES
    val ult = enemy.abilities.lastOrNull()?.nameTh ?: "definitiva"
    return "$firstTag • cuidado con la habilidad $ult"
  }

  private fun buildTeamThreatProfile(enemies: List<ChampionData>): EnemyTeamThreatProfile {
    if (enemies.isEmpty()) {
      return EnemyTeamThreatProfile(
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        0,
        emptyList(),
        emptyList(),
        emptyList(),
        emptyList(),
        emptyList(),
        emptyList(),
        emptyList(),
        emptyList(),
      )
    }

    val apThreats =
      enemies.filter {
        it.damageType == DamageType.AP ||
          it.damageType == DamageType.HYBRID ||
          ThreatTag.HIGH_AP_BURST in it.threatTags
      }
    val adThreats =
      enemies.filter {
        it.damageType == DamageType.AD ||
          it.damageType == DamageType.TRUE ||
          ThreatTag.HIGH_AD_DPS in it.threatTags
      }
    val healingThreats =
      enemies.filter { ThreatTag.HEAVY_HEALING in it.threatTags || it.sustainRating >= 8 }
    val tankThreats =
      enemies.filter { ThreatTag.HIGH_HP_TANK in it.threatTags || it.tankinessRating >= 8 }
    val attackSpeedThreats =
      enemies.filter { ThreatTag.HIGH_ATTACK_SPEED in it.threatTags || it.dpsRating >= 8 }
    val ccThreats = enemies.filter { ThreatTag.HEAVY_CC in it.threatTags || it.ccRating >= 8 }
    val critThreats = enemies.filter { ThreatTag.CRIT_HYPERCARRY in it.threatTags }
    val diveThreats = enemies.filter { ThreatTag.ASSASSIN_DIVE in it.threatTags }

    val apScore =
      ((apThreats.sumOf { it.burstRating } / 32.0) * 100.0).roundToInt().coerceIn(0, 100)
    val adScore =
      ((adThreats.sumOf { maxOf(it.dpsRating, it.burstRating) } / 35.0) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)
    val healScore = (healingThreats.size * 34).coerceIn(0, 100)
    val tankScore =
      ((tankThreats.sumOf { it.tankinessRating } / 24.0) * 100.0).roundToInt().coerceIn(0, 100)
    val asScore = (attackSpeedThreats.size * 32).coerceIn(0, 100)
    val ccScore =
      ((enemies.sumOf { it.ccRating } / 34.0) * 100.0).roundToInt().coerceIn(0, 100)
    val critScore = (critThreats.size * 38).coerceIn(0, 100)
    val diveScore = (diveThreats.size * 35).coerceIn(0, 100)

    return EnemyTeamThreatProfile(
      apBurstScore = apScore,
      adDpsScore = adScore,
      healingScore = healScore,
      tankinessScore = tankScore,
      attackSpeedScore = asScore,
      ccScore = ccScore,
      critScore = critScore,
      diveScore = diveScore,
      apThreats = apThreats,
      adThreats = adThreats,
      healingThreats = healingThreats,
      tankThreats = tankThreats,
      attackSpeedThreats = attackSpeedThreats,
      ccThreats = ccThreats,
      critThreats = critThreats,
      diveThreats = diveThreats,
    )
  }
}
