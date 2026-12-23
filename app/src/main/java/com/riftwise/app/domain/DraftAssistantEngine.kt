package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchupRuleData
import kotlin.math.roundToInt

data class DraftWarning(
  val severityCritical: Boolean,
  val titleEn: String,
  val titleTh: String,
  val detailEn: String,
  val detailTh: String,
) {
  fun title(lang: AppLanguage) = if (lang == AppLanguage.ES) titleTh else titleEn

  fun detail(lang: AppLanguage) = if (lang == AppLanguage.ES) detailTh else detailEn
}

data class DraftPickSuggestion(
  val champion: ChampionData,
  val totalScore: Int,
  val reasonEn: String,
  val reasonTh: String,
) {
  fun reason(lang: AppLanguage) = if (lang == AppLanguage.ES) reasonTh else reasonEn
}

data class LaneCounterPickGroup(
  val lane: Lane,
  val targetEnemy: ChampionData,
  val counters: List<DraftPickSuggestion>,
)

data class DraftAnalysisReport(
  val physicalSharePct: Int,
  val magicSharePct: Int,
  val trueHybridSharePct: Int,
  val frontlineScore: Int,
  val ccScore: Int,
  val engageScore: Int,
  val disengageScore: Int,
  val teamfightScore: Int,
  val splitPushScore: Int,
  val warnings: List<DraftWarning>,
  val recommendedPicks: List<DraftPickSuggestion>,
  val laneCounterPicks: List<LaneCounterPickGroup> = emptyList(),
  val teamNeedPicks: List<DraftPickSuggestion> = emptyList(),
)

class DraftAssistantEngine {
  fun analyzeDraft(
    allies: List<ChampionData>,
    enemies: List<ChampionData>,
    intendedLane: Lane,
    preferredRole: ChampionRole?,
    allChampions: List<ChampionData>,
    rules: List<MatchupRuleData>,
  ): DraftAnalysisReport {
    val adCount = allies.count { it.damageType == DamageType.AD }
    val apCount = allies.count { it.damageType == DamageType.AP }
    val hybridTrueCount =
      allies.count { it.damageType == DamageType.HYBRID || it.damageType == DamageType.TRUE }
    val total = allies.size.coerceAtLeast(1)

    val physicalPct = ((adCount * 100.0) / total).roundToInt()
    val magicPct = ((apCount * 100.0) / total).roundToInt()
    val hybridPct = (100 - physicalPct - magicPct).coerceAtLeast(0)

    val frontlineScore =
      if (allies.isEmpty()) 0
      else ((allies.sumOf { it.tankinessRating } / (allies.size * 8.0)) * 100.0).roundToInt().coerceIn(0, 100)
    val ccScore =
      if (allies.isEmpty()) 0
      else ((allies.sumOf { it.ccRating } / (allies.size * 7.5)) * 100.0).roundToInt().coerceIn(0, 100)
    val engageScore =
      if (allies.isEmpty()) 0
      else
        ((allies.count { it.ccRating >= 7 && (it.tankinessRating >= 6 || it.mobilityRating >= 7) } *
            38))
          .coerceIn(0, 100)
    val disengageScore =
      if (allies.isEmpty()) 0
      else
        ((allies.count {
            it.id in listOf("lulu", "braum", "thresh", "ahri", "lux", "orianna", "jinx")
          } * 34))
          .coerceIn(0, 100)
    val teamfightScore =
      if (allies.isEmpty()) 0
      else
        (((allies.sumOf { it.midPower + it.latePower } / (allies.size * 18.0)) * 70 + ccScore * 0.3))
          .roundToInt()
          .coerceIn(0, 100)
    val splitPushScore =
      if (allies.isEmpty()) 0
      else
        ((allies.count {
            it.id in listOf("fiora", "camille", "zed", "yasuo", "darius", "garen")
          } * 35))
          .coerceIn(0, 100)

    val warnings = mutableListOf<DraftWarning>()
    if (
      allies.size >= 3 &&
        apCount == 0 &&
        allies.none { it.damageType == DamageType.HYBRID } &&
        adCount >= allies.size - 1
    ) {
      warnings.add(
        DraftWarning(
          severityCritical = true,
          titleEn = "Riesgo de composición All-AD",
          titleTh = "Riesgo de composición todo AD",
          detailEn = "Los tanques enemigos pueden atacar libremente a los Plateados Steelcaps, Thornmail y Frozen Heart.",
          detailTh = "Los tanques rivales pueden comprar Botas Blindadas, Cota de Espinas y Corazón Helado sin penalización.",
        )
      )
    }
    if (allies.size >= 3 && adCount == 0 && hybridTrueCount == 0) {
      warnings.add(
        DraftWarning(
          severityCritical = true,
          titleEn = "Sobrecarga pesada de AP",
          titleTh = "Exceso de daño AP",
          detailEn = "Force of Nature + Mercury's Treads cerrará el daño de tu equipo.",
          detailTh = "Fuerza de la Naturaleza + Botas de Mercurio anularán el daño de tu equipo.",
        )
      )
    }
    if (allies.size >= 2 && frontlineScore < 45) {
      warnings.add(
        DraftWarning(
          severityCritical = true,
          titleEn = "Tanque perdido en primera línea",
          titleTh = "Falta línea frontal tanque",
          detailEn = "Tus carry carecen de una esponja de primera línea para los controles faciales de Dragon/Baron.",
          detailTh = "A tus carries les falta un tanque delantero para asegurar visión en Dragón/Barón.",
        )
      )
    }
    if (allies.size >= 2 && ccScore < 45) {
      warnings.add(
        DraftWarning(
          severityCritical = false,
          titleEn = "Control de multitudes bajo y duro",
          titleTh = "Poco control de masas (CC)",
          detailEn = "Los portadores móviles o asesinos del equipo enemigo pueden sumergirse libremente.",
          detailTh = "Los carries móviles o asesinos enemigos podrán divear libremente.",
        )
      )
    }

    val pickedIds = (allies.map { it.id } + enemies.map { it.id }).toSet()
    val candidates =
      allChampions.filter { champ ->
        champ.id !in pickedIds &&
          intendedLane in champ.lanes &&
          (preferredRole == null || preferredRole in champ.roles)
      }

    val scoredSuggestions =
      candidates
        .map { cand ->
          var score = 50 + (4 - cand.tierRank.sortOrder) * 6
          val reasonsEn = mutableListOf<String>()
          val reasonsTh = mutableListOf<String>()

          // Fix AD/AP imbalance
          if (apCount == 0 && cand.damageType == DamageType.AP) {
            score += 22
            reasonsEn.add("Balances team damage with strong AP.")
            reasonsTh.add("Equilibra el daño del equipo con fuerte AP.")
          } else if (adCount == 0 && cand.damageType == DamageType.AD) {
            score += 20
            reasonsEn.add("Adds needed physical DPS.")
            reasonsTh.add("Aporta el DPS físico necesario.")
          }

          // Fix frontline gap
          if (frontlineScore < 50 && cand.tankinessRating >= 8) {
            score += 20
            reasonsEn.add("Supplies crucial frontline durability.")
            reasonsTh.add("Suministra resistencia frontal clave.")
          }

          // Fix CC gap
          if (ccScore < 50 && cand.ccRating >= 7) {
            score += 15
            reasonsEn.add("Brings reliable engage/peel CC.")
            reasonsTh.add("Aporta CC fiable para iniciar o proteger.")
          }

          // Enemy counters
          val counteredEnemies =
            enemies.filter { enemy ->
              enemy.id in cand.favorableAgainstIds ||
                rules.any {
                  it.champAId == cand.id && it.champBId == enemy.id && it.advantageScore >= 2
                }
            }
          if (counteredEnemies.isNotEmpty()) {
            score += counteredEnemies.size * 12
            val namesEn = counteredEnemies.joinToString(", ") { it.nameEn }
            val namesTh = counteredEnemies.joinToString(", ") { it.nameTh }
            reasonsEn.add("Counters enemy $namesEn.")
            reasonsTh.add("Contrarresta al enemigo ($namesTh).")
          }

          // Penalize if countered by enemies
          val dangerEnemies = enemies.filter { enemy -> enemy.id in cand.counterChampionIds }
          score -= dangerEnemies.size * 10

          DraftPickSuggestion(
            champion = cand,
            totalScore = score.coerceIn(10, 99),
            reasonEn =
              reasonsEn.joinToString(" ").ifBlank {
                "Strong ${cand.tierRank.label}-tier ${intendedLane.labelEn} pick."
              },
            reasonTh =
              reasonsTh.joinToString(" ").ifBlank {
                "Sólida elección Tier ${cand.tierRank.label} en ${intendedLane.labelES}."
              },
          )
        }
        .sortedByDescending { it.totalScore }
        .take(5)

    val assignedEnemies = mutableSetOf<String>()
    val laneCounterPicks =
      if (enemies.isEmpty()) emptyList()
      else {
        Lane.entries.mapNotNull { lane ->
          val target =
            enemies.firstOrNull { lane in it.lanes && it.id !in assignedEnemies }
              ?: enemies.firstOrNull { lane in it.lanes }
              ?: return@mapNotNull null
          assignedEnemies.add(target.id)
          val laneCounters =
            allChampions
              .filter { cand -> cand.id !in pickedIds && lane in cand.lanes }
              .mapNotNull { cand ->
                val hasExplicitCounter =
                  rules.any {
                    it.champAId == cand.id && it.champBId == target.id && it.advantageScore >= 2
                  }
                val isDirectCounter =
                  target.id in cand.favorableAgainstIds || cand.id in target.counterChampionIds
                if (!hasExplicitCounter && !isDirectCounter) return@mapNotNull null

                var counterScore = 62 + (4 - cand.tierRank.sortOrder) * 5
                if (hasExplicitCounter) counterScore += 18
                if (target.id in cand.favorableAgainstIds) counterScore += 14
                if (cand.id in target.counterChampionIds) counterScore += 12
                val dangerOthers = enemies.count { it.id != target.id && it.id in cand.counterChampionIds }
                counterScore -= dangerOthers * 8

                DraftPickSuggestion(
                  champion = cand,
                  totalScore = counterScore.coerceIn(10, 99),
                  reasonEn = "Contadores ${target.nameEn} en ${lane.labelEn}",
                  reasonTh = "Counter de ${target.nameTh} en ${lane.labelES}",
                )
              }
              .sortedByDescending { it.totalScore }
              .take(3)
          if (laneCounters.isEmpty()) null
          else LaneCounterPickGroup(lane = lane, targetEnemy = target, counters = laneCounters)
        }
      }

    val needsTeamfight = teamfightScore < 62 || engageScore < 50
    val needsFrontline = frontlineScore < 55
    val needsAp = allies.isNotEmpty() && apCount == 0 && allies.none { it.damageType == DamageType.HYBRID }
    val needsAd = allies.isNotEmpty() && adCount == 0 && hybridTrueCount == 0
    val needsCc = ccScore < 55
    val needsPeel =
      disengageScore < 40 &&
        enemies.any { ChampionRole.ASSASSIN in it.roles || it.mobilityRating >= 8 }

    val teamNeedPool =
      candidates.ifEmpty {
        allChampions.filter { champ ->
          champ.id !in pickedIds && (preferredRole == null || preferredRole in champ.roles)
        }
      }
    val teamNeedPicks =
      teamNeedPool
        .mapNotNull { cand ->
          var needScore = 45 + (4 - cand.tierRank.sortOrder) * 5
          val tagsTh = mutableListOf<String>()
          val tagsEn = mutableListOf<String>()

          if (needsTeamfight && cand.ccRating >= 7 && (cand.midPower + cand.latePower) >= 14) {
            needScore += 22
            tagsTh.add("Teamfight 5v5")
            tagsEn.add("Teamfight")
          }
          if (needsFrontline && cand.tankinessRating >= 8) {
            needScore += 22
            tagsTh.add("Línea frontal")
            tagsEn.add("Frontline")
          }
          if (needsAp && cand.damageType == DamageType.AP) {
            needScore += 20
            tagsTh.add("Daño AP")
            tagsEn.add("AP Damage")
          }
          if (needsAd && cand.damageType == DamageType.AD) {
            needScore += 20
            tagsTh.add("Daño AD")
            tagsEn.add("AD Damage")
          }
          if (needsCc && cand.ccRating >= 7 && "Teamfight 5v5" !in tagsTh) {
            needScore += 15
            tagsTh.add("CC duro")
            tagsEn.add("Hard CC")
          }
          if (
            needsPeel &&
              (cand.id in listOf("lulu", "braum", "thresh", "ahri", "lux", "orianna") ||
                cand.ccRating >= 8)
          ) {
            needScore += 14
            tagsTh.add("Peel")
            tagsEn.add("Peel")
          }

          if (tagsTh.isEmpty()) return@mapNotNull null

          DraftPickSuggestion(
            champion = cand,
            totalScore = needScore.coerceIn(10, 99),
            reasonEn = "Rellenos: ${tagsEn.joinToString(" • ")}",
            reasonTh = "Cubre: ${tagsTh.joinToString(" • ")}",
          )
        }
        .sortedByDescending { it.totalScore }
        .take(5)

    return DraftAnalysisReport(
      physicalSharePct = physicalPct,
      magicSharePct = magicPct,
      trueHybridSharePct = hybridPct,
      frontlineScore = frontlineScore,
      ccScore = ccScore,
      engageScore = engageScore,
      disengageScore = disengageScore,
      teamfightScore = teamfightScore,
      splitPushScore = splitPushScore,
      warnings = warnings,
      recommendedPicks = scoredSuggestions,
      laneCounterPicks = laneCounterPicks,
      teamNeedPicks = teamNeedPicks,
    )
  }
}
