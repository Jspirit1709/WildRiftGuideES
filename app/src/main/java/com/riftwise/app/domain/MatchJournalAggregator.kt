package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.MatchJournalEntryData
import kotlin.math.roundToInt

data class ChampionJournalStats(
  val championId: String,
  val championName: String,
  val games: Int,
  val wins: Int,
  val winRatePct: Int,
  val avgKda: Double,
  val avgBuildAccuracyPct: Int,
)

data class LaneJournalStats(
  val lane: Lane,
  val games: Int,
  val wins: Int,
  val winRatePct: Int,
  val avgBuildAccuracyPct: Int,
)

data class RecurringMistakeStat(
  val tag: String,
  val count: Int,
  val labelEn: String,
  val labelES: String,
  val fixTipEn: String,
  val fixTipTh: String,
) {
  fun label(lang: AppLanguage) = if (lang == AppLanguage.ES) labelES else labelEn

  fun fixTip(lang: AppLanguage) = if (lang == AppLanguage.ES) fixTipTh else fixTipEn
}

data class MatchJournalSummary(
  val totalGames: Int = 0,
  val wins: Int = 0,
  val losses: Int = 0,
  val winRatePct: Int = 0,
  val avgKda: Double = 0.0,
  val avgBuildAccuracyPct: Int = 0,
  val perChampionStats: List<ChampionJournalStats> = emptyList(),
  val perLaneStats: List<LaneJournalStats> = emptyList(),
  val recurringMistakes: List<RecurringMistakeStat> = emptyList(),
)

object MatchJournalAggregator {
  fun summarize(
    entries: List<MatchJournalEntryData>,
    championsById: Map<String, ChampionData>,
    language: AppLanguage,
  ): MatchJournalSummary {
    if (entries.isEmpty()) return MatchJournalSummary()

    val total = entries.size
    val wins = entries.count { it.isWin }
    val losses = total - wins
    val wr = ((wins.toDouble() / total) * 100.0).roundToInt()
    val avgKda = entries.map { kdaRatio(it.kills, it.deaths, it.assists) }.average()
    val avgAcc = entries.map { it.buildAccuracyPct }.average().roundToInt()

    val champStats =
      entries
        .groupBy { it.championId }
        .map { (champId, list) ->
          val champWins = list.count { it.isWin }
          val champName = championsById[champId]?.displayName(language) ?: champId
          ChampionJournalStats(
            championId = champId,
            championName = champName,
            games = list.size,
            wins = champWins,
            winRatePct = ((champWins.toDouble() / list.size) * 100.0).roundToInt(),
            avgKda = list.map { kdaRatio(it.kills, it.deaths, it.assists) }.average(),
            avgBuildAccuracyPct = list.map { it.buildAccuracyPct }.average().roundToInt(),
          )
        }
        .sortedWith(compareByDescending<ChampionJournalStats> { it.games }.thenByDescending { it.winRatePct })

    val laneStats =
      entries
        .groupBy { it.lane }
        .map { (lane, list) ->
          val lWins = list.count { it.isWin }
          LaneJournalStats(
            lane = lane,
            games = list.size,
            wins = lWins,
            winRatePct = ((lWins.toDouble() / list.size) * 100.0).roundToInt(),
            avgBuildAccuracyPct = list.map { it.buildAccuracyPct }.average().roundToInt(),
          )
        }
        .sortedByDescending { it.games }

    val mistakeCounts =
      entries
        .flatMap { it.mistakeTags }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { (tag, count) -> mapMistakeStat(tag, count) }

    return MatchJournalSummary(
      totalGames = total,
      wins = wins,
      losses = losses,
      winRatePct = wr,
      avgKda = avgKda,
      avgBuildAccuracyPct = avgAcc,
      perChampionStats = champStats,
      perLaneStats = laneStats,
      recurringMistakes = mistakeCounts,
    )
  }

  /** Compact 2-line player memory block injected into AI Coach prompts for personalized advice. */
  fun buildCoachPlayerMemory(
    entries: List<MatchJournalEntryData>,
    championsById: Map<String, ChampionData>,
    championFilterId: String?,
  ): String {
    if (entries.isEmpty()) return ""
    val recent = entries.take(20)
    val summary = summarize(recent, championsById, AppLanguage.ES)
    val topChamps =
      summary.perChampionStats.take(3).joinToString(", ") {
        "${it.championName} (${it.wins}W-${it.games - it.wins}L, ${it.avgBuildAccuracyPct}% build)"
      }
    val topMistakes =
      summary.recurringMistakes.take(2).joinToString("; ") { "${it.labelEn} (${it.count}x)" }
    val champFocus =
      championFilterId?.let { id ->
        summary.perChampionStats.firstOrNull { it.championId == id }?.let {
          " On current champion ${it.championName}: ${it.games} games, ${it.winRatePct}% WR, ${"%.1f".format(it.avgKda)} KDA."
        }.orEmpty()
      }.orEmpty()

    return buildString {
      append(
        "Player Match Journal (${summary.totalGames} recent games: ${summary.winRatePct}% WR, avg ${"%.1f".format(summary.avgKda)} KDA, avg ${summary.avgBuildAccuracyPct}% Build Accuracy)."
      )
      if (topChamps.isNotBlank()) append(" Top Picks: $topChamps.")
      if (topMistakes.isNotBlank()) append(" Recurring Habits to Coach: $topMistakes.")
      append(champFocus)
    }.trim()
  }

  fun kdaRatio(kills: Int, deaths: Int, assists: Int): Double =
    (kills + assists).toDouble() / deaths.coerceAtLeast(1).toDouble()

  fun mapMistakeStat(tag: String, count: Int): RecurringMistakeStat =
    when (tag) {
      BuildAccuracyEngine.MISTAKE_MISSED_ANTI_HEAL ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Anti-curación perdida",
          labelES = "Falta un objeto anti-curación",
          fixTipEn = "Agarra Oblivion Orb / Verdugo / Chaleco de zarzas (800 g) antes de Dragon 2.",
          fixTipTh = "Compra un componente anti-curación de 800 de oro antes del segundo combate por el dragón contra campeones con mucho robo de vida o curación",
        )
      BuildAccuracyEngine.MISTAKE_MISSED_ANTI_SHIELD ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Antiescudo perdido",
          labelES = "Falta penetración de escudos",
          fixTipEn = "Construye el Colmillo de la Serpiente o el Tridente de la Oceánida frente a las composiciones de Lulu/Janna/Lux.",
          fixTipTh = "Compra Colmillo de serpiente o Tridente de Oceanid para contrarrestar los escudos del apoyo o de los campeones con escudo",
        )
      BuildAccuracyEngine.MISTAKE_MISSED_STASIS_QSS ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Estasis retardada / QSS",
          labelES = "Estasis o Mercurio comprado tarde o de forma incorrecta",
          fixTipEn = "Priorice la estasis frente a la ráfaga/inmersión o Quicksilver frente al bloqueo inevitable.",
          fixTipTh = "Mejora el encantamiento de botas a Estasis contra el daño explosivo o a Mercurio contra los aturdimientos",
        )
      BuildAccuracyEngine.MISTAKE_NO_ENCHANT ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Falta el encantamiento de arranque",
          labelES = "Falta mejorar el encantamiento de botas",
          fixTipEn = "Termina tu Boot Enchant activo con el segundo elemento/lucha objetivo.",
          fixTipTh = "No dejes las botas sin mejorar; compra pronto el encantamiento activo, alrededor del segundo objeto",
        )
      BuildAccuracyEngine.MISTAKE_MISSED_PEN ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Faltaba penetración en el tanque",
          labelES = "Falta penetración o daño porcentual contra tanques",
          fixTipEn = "Agregue Mortal Reminder, Serylda's, Liandry's o Infinity Orb vs tanques.",
          fixTipTh = "Contra una primera línea resistente, compra penetración de armadura o de magia como tercer o cuarto objeto",
        )
      BuildAccuracyEngine.MISTAKE_HIGH_DEATHS ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Sobre-Trading / Altas Muertes",
          labelES = "Demasiadas muertes (retrasan el pico de poder)",
          fixTipEn = "Sigue al jungla enemigo en el minimapa antes de pasar por el río.",
          fixTipTh = "Comprueba dónde está el jungla rival antes de avanzar más allá de la mitad del carril y espera a que se recarguen tus habilidades antes de volver a entrar",
        )
      BuildAccuracyEngine.MISTAKE_LOW_GPM ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Bajo nivel de oro por minuto",
          labelES = "GPM por debajo de lo esperado",
          fixTipEn = "Atrapa olas laterales entre escaramuzas en lugar de ARAMing en el carril central.",
          fixTipTh = "Farmea súbditos en los carriles laterales mientras esperas una pelea, en vez de agruparte sin objetivo en el carril central",
        )
      else ->
        RecurringMistakeStat(
          tag = tag,
          count = count,
          labelEn = "Construcción central sobre plano",
          labelES = "La configuración principal no se adapta al contraataque",
          fixTipEn = "Revise 1v5 Smart Build directamente en la pantalla de carga.",
          fixTipTh = "Consulta la configuración de contraataque en el Analizador 1v5 durante la pantalla de carga, antes de comprar",
        )
    }
}
