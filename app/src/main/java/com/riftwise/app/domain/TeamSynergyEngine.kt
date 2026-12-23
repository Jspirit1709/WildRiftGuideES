package com.riftwise.app.domain

import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.ThreatTag

internal object TeamSynergyEngine {
  fun getTeamSynergies(
    champion: ChampionData,
    allChampions: List<ChampionData>,
    limit: Int = 5,
  ): List<TeamSynergyPartner> {
    if (allChampions.isEmpty()) return emptyList()
    val byId = allChampions.associateBy { it.id }

    val curated = ChampionComboSynergyEngine.curatedPartnersFor(champion, byId)
    val curatedIds = curated.map { it.champion.id }.toSet()

    val myPrimaryLane = champion.lanes.firstOrNull()
    val isAdc = ChampionRole.MARKSMAN in champion.roles || myPrimaryLane == Lane.DRAGON
    val isSupport = ChampionRole.SUPPORT in champion.roles || myPrimaryLane == Lane.SUPPORT
    val isEngageTank =
      (ChampionRole.TANK in champion.roles || champion.tankinessRating >= 7) && champion.ccRating >= 7
    val isAssassin = ChampionRole.ASSASSIN in champion.roles
    val isMage = ChampionRole.MAGE in champion.roles

    val dynamicCandidates =
      allChampions
        .asSequence()
        .filter { it.id != champion.id && it.id !in curatedIds }
        .mapNotNull { cand ->
          val candPrimaryLane = cand.lanes.firstOrNull()
          // Prefer distinct roles / non-overlapping main lane unless Jungler/Support flex
          if (candPrimaryLane == myPrimaryLane && candPrimaryLane != Lane.JUNGLE) {
            return@mapNotNull null
          }

          var score = 70
          var tagEn = "Compensación equilibrada"
          var tagTh = "Composición equilibrada"
          var seqLabel = "${cand.nameEn} CC → ${champion.nameEn} Burst"
          var reasonEn = ""
          var reasonTh = ""

          val candIsTankCc = (ChampionRole.TANK in cand.roles || cand.tankinessRating >= 7) && cand.ccRating >= 7
          val candIsEnchanter =
            ChampionRole.SUPPORT in cand.roles && cand.ccRating <= 6 && cand.tankinessRating <= 6
          val candIsAdc = ChampionRole.MARKSMAN in cand.roles
          val candIsDive = ChampionRole.ASSASSIN in cand.roles || (ChampionRole.FIGHTER in cand.roles && cand.mobilityRating >= 7)

          // Damage split bonus (AD + AP)
          if (champion.damageType != cand.damageType &&
            champion.damageType != DamageType.HYBRID &&
            cand.damageType != DamageType.HYBRID
          ) {
            score += 6
          }

          when {
            isAdc && (cand.id in listOf("lulu", "nami", "thresh", "nautilus", "leona", "braum", "milio", "yuumi", "rakan")) -> {
              score += 18
              if (cand.ccRating >= 7) {
                tagEn = "CC Despegue y configuración"
                tagTh = "Tank con CC para fijar objetivos"
                seqLabel = "${cand.nameEn} CC → ${champion.nameEn} DPS"
                reasonEn = "${cand.nameEn} absorbe las amenazas de primera línea y bloquea los objetivos en su lugar para que ${champion.nameEn} cause DPS sostenido y seguro."
                reasonTh = "${cand.nameTh} absorbe la amenaza del frente y fija los objetivos para que ${champion.nameTh} inflija DPS sostenido con seguridad."
              } else {
                tagEn = "Enchanter Pelar y pulir"
                tagTh = "Apoyo: mejoras y protección contra asesinos"
                seqLabel = "${cand.nameEn} Shield/Buff → ${champion.nameEn}"
                reasonEn = "${cand.nameEn} aumenta la velocidad de ataque/escudos y desactiva a los asesinos que intentan sumergirse ${champion.nameEn}."
                reasonTh = "${cand.nameTh} aporta escudos, velocidad y protección contra asesinos para que ${champion.nameTh} sobreviva al combate de equipo"
              }
            }
            isAdc && candIsTankCc -> {
              score += 14
              tagEn = "Cerradura de primera línea"
              tagTh = "Primera línea: iniciar y proteger"
              seqLabel = "${cand.nameEn} Engage → ${champion.nameEn}"
              reasonEn = "El fuerte CC de primera línea absorbe los tiempos de reutilización de enfrentamientos, mientras que ${champion.nameEn} derrite a los enemigos de adelante hacia atrás."
              reasonTh = "${cand.nameTh} atrae la atención y controla la primera línea para que ${champion.nameTh} elimine a los enemigos uno a uno"
            }
            isSupport && candIsAdc -> {
              score += 15
              tagEn = "Socio de Dragon Lane\nLa utilidad/CC de"
              tagTh = "Buena sinergia en el carril del dragón"
              seqLabel = "${champion.nameEn} Setup → ${cand.nameEn} DPS"
              reasonEn = "${champion.nameEn} cubre directamente el posicionamiento de ${cand.nameEn} y amplifica las muertes en el carril 2 contra 2."
              reasonTh = "Las habilidades de ${champion.nameTh} compensan los problemas de posicionamiento y aumentan el daño en los enfrentamientos 2 contra 2 junto a ${cand.nameTh} en el carril del dragón"
            }
            (isAssassin || isMage) && candIsTankCc -> {
              score += 16
              tagEn = "Configuración de Wombo CC\nEl control de masas de"
              tagTh = "Iniciar el combate para habilitar daño explosivo"
              seqLabel = "${cand.nameEn} R/CC → ${champion.nameEn} Full Combo"
              reasonEn = "${cand.nameEn} devora el QSS/Estasis enemigo y retiene a los portadores dentro del combo completo de ${champion.nameEn}."
              reasonTh = "El control de ${cand.nameTh} obliga al rival a gastar Mercurio o Estasis y deja una oportunidad para que ${champion.nameTh} ejecute su combo completo"
            }
            isEngageTank && (cand.burstRating >= 8 || cand.dpsRating >= 8) -> {
              score += 16
              tagEn = "Transporte de seguimiento de AoE"
              tagTh = "Daño de seguimiento potente"
              seqLabel = "${champion.nameEn} Engage → ${cand.nameEn} R"
              reasonEn = "Tu CC ataca a grupos enemigos con fuerza para que ${champion.nameEn} cause un daño AoE masivo antes de que los objetivos se recuperen."
              reasonTh = "La iniciación de ${champion.nameTh} agrupa a los enemigos para que ${champion.nameTh} los remate enseguida"
            }
            isAssassin && (cand.id in listOf("shen", "galio", "tf", "yuumi", "ori", "orianna", "lulu")) -> {
              score += 17
              tagEn = "Cubierta de buceo global"
              tagTh = "Encadenar definitivas durante la incursión"
              seqLabel = "${champion.nameEn} Dive → ${cand.nameEn} R"
              reasonEn = "${cand.nameEn} protege y sigue la profunda zambullida en la retaguardia de ${champion.nameEn} para realizar imparables asesinatos de dos hombres."
              reasonTh = "${cand.nameTh} añade un escudo o se lanza con su definitiva junto a ${champion.nameTh} para eliminar al tirador en un 2 contra 1"
            }
            cand.id == "yasuo" && champion.ccRating >= 7 -> {
              score += 18
              tagEn = "Cadena Knockup Ult\nEl CC/aerotransportado de"
              tagTh = "Levantar al rival para enlazar con la R de Yasuo"
              seqLabel = "${champion.nameEn} CC → Yasuo R"
              reasonEn = "${champion.nameEn} abre Last Breath instantáneamente para doble presión en la línea de fondo."
              reasonTh = "Las habilidades de ${champion.nameTh} que levantan o inician el combate permiten a Yasuo enlazar enseguida su definitiva Último aliento"
            }
            isMage && cand.ccRating >= 7 && cand.id in listOf("jarvan_iv", "amumu", "sejuani", "maokai", "vi", "maokai") -> {
              score += 15
              tagEn = "Cadena de ráfaga de bloqueo"
              tagTh = "Controlar al objetivo para encadenar daño mágico"
              seqLabel = "${cand.nameEn} Lock → ${champion.nameEn} Combo"
              reasonEn = "El CC garantizado de Jungle/Frontline garantiza que los tiros de habilidad de ${champion.nameEn} acierten limpiamente."
              reasonTh = "Un iniciador como ${cand.nameTh} inmoviliza al enemigo y permite que los disparos de habilidad de ${champion.nameTh} acierten"
            }
            isSupport && candIsDive && cand.burstRating >= 7 -> {
              score += 13
              tagEn = "Dúo de escaramuzas"
              tagTh = "Rotaciones junto al jungla o al medio"
              seqLabel = "${champion.nameEn} + ${cand.nameEn} Roam"
              reasonEn = "Fuerte dúo de escaramuza río/objetivo; deambulan juntos por el medio o la jungla según el tiempo."
              reasonTh = "Las rotaciones por el río y el control del dragón junto a ${cand.nameTh} permiten presionar y cerrar la partida pronto"
            }
            else -> {
              if (cand.ccRating >= 7 && champion.burstRating >= 7) {
                score += 8
                tagEn = "CC + Emparejamiento de ráfaga"
                tagTh = "Combo de control y daño explosivo"
                seqLabel = "${cand.nameEn} CC → ${champion.nameEn}"
                reasonEn = "${cand.nameEn} proporciona una configuración confiable para convertir la ráfaga de ${champion.nameEn} de manera confiable."
                reasonTh = "${cand.nameTh} inicia con control para que ${champion.nameTh} consiga eliminaciones más fácilmente en el combate de equipo"
              } else {
                return@mapNotNull null
              }
            }
          }

          // Bonus for strong meta tier synergy
          score += when (cand.tierRank.sortOrder) {
            0 -> 4
            1 -> 2
            else -> 0
          }
          val boundedScore = score.coerceIn(72, 97)
          TeamSynergyPartner(
            champion = cand,
            synergyScore = boundedScore,
            tagEn = tagEn,
            tagTh = tagTh,
            comboSequenceLabel = seqLabel,
            reasonEn = reasonEn,
            reasonTh = reasonTh,
          )
        }
        .sortedWith(
          compareByDescending<TeamSynergyPartner> { it.synergyScore }
            .thenBy { it.champion.tierRank.sortOrder }
        )
        .toList()

    val combined = (curated + dynamicCandidates).distinctBy { it.champion.id }.take(limit)
    if (combined.size >= 3) return combined

    // Safety fallback if pool is small (e.g. partial unit test list)
    val fallback =
      allChampions
        .filter { it.id != champion.id && it.id !in combined.map { c -> c.champion.id } }
        .sortedBy { it.tierRank.sortOrder }
        .take(limit - combined.size)
        .map { cand ->
          val dmgBalance =
            if (champion.damageType != cand.damageType) 86 else 80
          TeamSynergyPartner(
            champion = cand,
            synergyScore = dmgBalance.roundToIntOrZero(),
            tagEn = "Equilibrio del equipo",
            tagTh = "Equilibrar la composición",
            comboSequenceLabel = "${champion.nameEn} + ${cand.nameEn}",
            reasonEn = "Complementa la producción ${champion.damageType.labelEn} de ${champion.nameEn} en escaramuzas y peleas objetivas.",
            reasonTh = "Mejora el ritmo de los combates y el equilibrio de daño junto a ${champion.nameTh} al disputar el dragón o el Barón",
          )
        }
    return combined + fallback
  }

  private fun Int.roundToIntOrZero(): Int = this
}
