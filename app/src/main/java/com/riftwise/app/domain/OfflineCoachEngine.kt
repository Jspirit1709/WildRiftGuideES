package com.riftwise.app.domain

import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.Lane

data class CoachPlaybookSection(
  val titleEn: String,
  val titleTh: String,
  val bodyEn: String,
  val bodyTh: String,
) {
  fun title(lang: AppLanguage) = if (lang == AppLanguage.ES) titleTh else titleEn

  fun body(lang: AppLanguage) = if (lang == AppLanguage.ES) bodyTh else bodyEn
}

class OfflineCoachEngine {
  fun buildPlaybook(
    champion: ChampionData,
    lane: Lane,
    enemies: List<ChampionData> = emptyList(),
  ): List<CoachPlaybookSection> {
    val waveTipEn =
      when (lane) {
        Lane.BARON ->
          "Wave Management: Pull wave toward your tower against stronger lvl 1–3 duelists; slow-push 2 waves before Herald spawns at 5:00 to gain roam priority."
        Lane.MID ->
          "Wave Management: Shove cannon waves quickly before rotating to Dragon/Scuttle; hold freeze only when enemy jungler lacks dive threat."
        Lane.DRAGON ->
          "Wave Management: Hit level 2 off the first 2 waves (first wave + 1 melee minion) to establish brush control and early poke priority."
        Lane.SUPPORT ->
          "Lane & Vision: Secure lane brush control early, roam mid on cannon resets, and drop wards 45s before Dragon spawns."
        Lane.JUNGLE ->
          "Pathing & Tempo: Plan your first clear toward the lane with the best CC setup; contest Scuttle at 1:25 only with lane priority."
      }
    val waveTipTh =
      when (lane) {
        Lane.BARON ->
          "Gestión de oleadas: arrastra la oleada hacia tu torre contra duelistas fuertes de niveles 1–3; haz doble empuje de 2 oleadas antes de que aparezca Herald al minuto 5:00 para ganar prioridad de roaming."
        Lane.MID ->
          "Gestión de oleadas: despeja rápido las oleadas de cañón antes de rotar a Dragón/Ribera; mantén la oleada congelada solo cuando el jungla enemigo no tenga amenaza de dive."
        Lane.DRAGON ->
          "Gestión de oleadas: consigue nivel 2 con las primeras 2 oleadas (primera oleada + 1 súbdito de melee) para establecer control del arbusto y prioridad de poke temprano."
        Lane.SUPPORT ->
          "Línea y visión: asegura el control del arbusto lateral temprano, haz roam por mid en los resets de cañón y coloca wards 45s antes de que aparezca el Dragón."
        Lane.JUNGLE ->
          "Ruta y tempo: planifica tu primer clear hacia la línea con mejor setup de CC para el gank; disputa la Ribera al minuto 1:25 solo con prioridad de línea."
      }

    val positioningEn =
      when {
        ChampionRole.MARKSMAN in champion.roles || ChampionRole.MAGE in champion.roles ->
          "Teamfight Positioning: Attack the closest safe target behind your frontline; save Flash/mobility purely for enemy dive ultimates."
        ChampionRole.ASSASSIN in champion.roles ->
          "Teamfight Positioning: Sweep flanks from fog of war; wait until enemy hard CC & Stasis are spent before committing."
        ChampionRole.TANK in champion.roles ->
          "Teamfight Positioning: Decide whether to dive enemy carries or peel for your own fed ADC based on who is stronger."
        else ->
          "Posicionamiento en combate en equipo: desplaza el cursor sobre los ángulos laterales o libra una escaramuza junto a tu tanque de combate; rastrea las heridas graves del enemigo antes de sumergirte profundamente."
      }
    val positioningTh =
      when {
        ChampionRole.MARKSMAN in champion.roles || ChampionRole.MAGE in champion.roles ->
          "Posicionamiento en peleas: ataca al objetivo seguro más cercano detrás de tu frontline; guarda Flash/movilidad solo para las ultis de dive enemigas."
        ChampionRole.ASSASSIN in champion.roles ->
          "Posicionamiento en peleas: barre los flancos desde la niebla de guerra; espera a que el CC duro y la Stasis enemigos se hayan gastado antes de comprometerte."
        ChampionRole.TANK in champion.roles ->
          "Posicionamiento en peleas: decide si hacer dive a los carries enemigos o proteger a tu propio ADC alimentado según quién sea más fuerte."
        else ->
          "Posicionamiento en peleas: mantente en ángulos laterales o pelea junto a tu tanque iniciador; vigila el Grievous Wounds enemigo antes de adentrarte."
      }

    val matchupNoteEn =
      if (enemies.isEmpty()) {
        "Strengths: ${champion.strengthsEn.joinToString(" • ")}"
      } else {
        "Active Matchup Focus vs ${enemies.joinToString(", ") { it.nameEn }}: Track key CC and burst windows before overextending."
      }
    val matchupNoteTh =
      if (enemies.isEmpty()) {
        "Puntos fuertes clave: ${champion.strengthsTh.joinToString(" • ")}"
      } else {
        "Enfoque del enfrentamiento vs ${enemies.joinToString(", ") { it.nameTh }}: cuenta los enfriamientos de CC y las ventanas de burst enemigas antes de sobreextenderte."
      }

    val laneLoadout = champion.resolveForLane(lane)
    val laneSetupEn =
      "${laneLoadout.conditionNoteEn} (Orden de habilidades: ${laneLoadout.skillOrder} • Hechizos: ${laneLoadout.spellIds.joinToString(" + ")} • Core: ${laneLoadout.coreItemIds.take(3).joinToString(" -> ")})"
    val laneSetupTh =
      "${laneLoadout.conditionNoteTh} (Orden de habilidades: ${laneLoadout.skillOrder} • Hechizos: ${laneLoadout.spellIds.joinToString(" + ")})"

    return listOf(
      CoachPlaybookSection(
        titleEn = "Juego temprano y carriles",
        titleTh = "Plan de juego de la fase temprana (Early)",
        bodyEn = "${champion.earlyPlanEn}\n\n$laneSetupEn\n\n$waveTipEn",
        bodyTh = "${champion.earlyPlanTh}\n\n$laneSetupTh\n\n$waveTipTh",
      ),
      CoachPlaybookSection(
        titleEn = "Mitad del juego y objetivos",
        titleTh = "Plan de juego de la fase media y objetivos (Mid)",
        bodyEn = "${champion.midPlanEn}\n\n$matchupNoteEn",
        bodyTh = "${champion.midPlanTh}\n\n$matchupNoteTh",
      ),
      CoachPlaybookSection(
        titleEn = "Juego tardío y peleas en equipo",
        titleTh = "Plan de juego de la fase tardía y peleas de equipo (Late)",
        bodyEn = "${champion.latePlanEn}\n\n$positioningEn",
        bodyTh = "${champion.latePlanTh}\n\n$positioningTh",
      ),
    )
  }
}
