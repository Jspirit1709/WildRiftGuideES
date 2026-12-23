package com.riftwise.app.domain

import com.riftwise.app.data.model.ChampionData
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane
import com.riftwise.app.data.model.ThreatTag

object ChampionComboSynergyEngine {
  private val CURATED_COMBOS: Map<String, List<ChampionComboEntry>> by lazy {
    CuratedCombosPart1.entries +
      CuratedCombosPart2.entries +
      CuratedCombosPart3.entries +
      CuratedCombosPart4.entries
  }

  fun getCombosForChampion(champion: ChampionData): List<ChampionComboEntry> {
    CURATED_COMBOS[champion.id]?.let { curated ->
      if (curated.isNotEmpty()) return curated
    }
    return synthesizeCombosFromKit(champion)
  }

  private fun synthesizeCombosFromKit(champion: ChampionData): List<ChampionComboEntry> {
    val qNameEn = champion.abilities.firstOrNull { it.slot.equals("Q", true) }?.nameEn ?: "Skill 1 (Q)"
    val qNameTh = champion.abilities.firstOrNull { it.slot.equals("Q", true) }?.nameTh ?: "Habilidad 1 (Q)"
    val wNameEn = champion.abilities.firstOrNull { it.slot.equals("W", true) }?.nameEn ?: "Skill 2 (W)"
    val wNameTh = champion.abilities.firstOrNull { it.slot.equals("W", true) }?.nameTh ?: "Habilidad 2 (W)"
    val eNameEn = champion.abilities.firstOrNull { it.slot.equals("E", true) }?.nameEn ?: "Skill 3 (E)"
    val eNameTh = champion.abilities.firstOrNull { it.slot.equals("E", true) }?.nameTh ?: "Habilidad 3 (E)"
    val rNameEn = champion.abilities.firstOrNull { it.slot.equals("R", true) }?.nameEn ?: "Ultimate (R)"
    val rNameTh = champion.abilities.firstOrNull { it.slot.equals("R", true) }?.nameTh ?: "Definitiva (R)"

    val isMarksman = ChampionRole.MARKSMAN in champion.roles
    val isSupport = ChampionRole.SUPPORT in champion.roles
    val isTank = ChampionRole.TANK in champion.roles || champion.tankinessRating >= 8
    val isAssassin = ChampionRole.ASSASSIN in champion.roles
    val isMage = ChampionRole.MAGE in champion.roles
    val hasMobility = champion.mobilityRating >= 6
    val hasHighCc = champion.ccRating >= 6

    val basicWaveClear =
      when {
        isMarksman ->
          combo(
            "${champion.id}_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Wave Shove & Last-Hit Loop",
            "Empuje de oleada y last-hit rápido",
            listOf("Q", "AA", "W", "AA"),
            "Sweep the wave with $qNameEn, weave AAs to trim melees first, and drop $wNameEn on casters for fast lane priority.",
            "Barre la oleada con $qNameTh, intercala AA para bajar primero los súbditos cuerpo a cuerpo y usa $wNameTh en los magos para ganar prioridad.",
            "Track enemy support threat before stepping past river mid-line.",
            "Vigila la posición del soporte rival antes de cruzar la mitad del río para empujar.",
          )
        isSupport && !isMage ->
          combo(
            "${champion.id}_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Support Quest & Wave Help",
            "Ayuda de oleada y misión de soporte",
            listOf("Q", "W", "AA"),
            "Help trim caster minions to low HP with $qNameEn/$wNameEn without stealing last-hits, freeing your ADC to recall or rotate.",
            "Deja bajos a los súbditos magos con $qNameTh / $wNameTh sin robar el último golpe, permitiendo que tu ADC vuelva a base o rote.",
            "Use Support Quest stacks on cannon minions for maximum shared gold.",
            "Guarda las cargas de la misión de soporte para los súbditos de asedio y maximizar el oro compartido.",
          )
        else ->
          combo(
            "${champion.id}_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Standard AoE Wave Clear",
            "Combo estándar de limpieza en área",
            listOf("Q", "W", "AA"),
            "Line up $qNameEn through both front and back creeps, then follow with $wNameEn to finish the wave quickly before roaming.",
            "Alinea $qNameTh para golpear tanto la fila delantera como la trasera y sigue con $wNameTh para limpiar rápido antes de rotar.",
            "Save $eNameEn whenever possible so you still have safety or counter-engage if ganked.",
            "Guarda $eNameTh siempre que puedas para mantener seguridad o contra-iniciar si te gankean.",
          )
      }

    val basicTrade =
      when {
        isMarksman ->
          combo(
            "${champion.id}_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "Space & Burst Poke",
            "Hostigamiento y ráfaga a distancia",
            listOf("AA", "Q", "AA", "W"),
            "Punish last-hits with AA -> $qNameEn -> AA animation weave, layering $wNameEn before backing out of counter range.",
            "Castiga el último golpe rival intercalando AA -> $qNameTh -> AA, y añade $wNameTh antes de salir de su rango de respuesta.",
            "Keep maximum auto range; step back during ability recovery animations.",
            "Mantén siempre tu alcance máximo de ataque básico y retrocede durante las animaciones de recuperación.",
          )
        isTank || hasHighCc ->
          combo(
            "${champion.id}_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "CC Lock & Short Trade",
            "Bloqueo de CC e intercambio corto",
            listOf("E", "Q", "W", "AA"),
            "Trigger engage/CC with $eNameEn into guaranteed $qNameEn + $wNameEn + AA, then disengage before extended DPS kicks in.",
            "Inicia el CC con $eNameTh para asegurar $qNameTh + $wNameTh + AA, y retírate antes de que empiecen un intercambio largo.",
            "Trade around Bone Plating / Passive shield cooldowns for zero-loss skirmishes.",
            "Intercambia cuando tengas Revestimiento Óseo (Bone Plating) o tu escudo pasivo disponible para ganar sin perder vida.",
          )
        else ->
          combo(
            "${champion.id}_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "Core 3-Hit Keystone Trade",
            "Intercambio de 3 golpes para runa clave",
            listOf("Q", "W", "AA"),
            "Poke with $qNameEn, confirm follow-up with $wNameEn, and weave 1 Auto Attack to trigger Electrocute/Conqueror stacks.",
            "Hostiga con $qNameTh, confirma con $wNameTh e intercala 1 AA para activar Electrocutar o cargar Conquistador.",
            "Clip the wave simultaneously to build lane priority while harassing.",
            "Golpea la oleada al mismo tiempo para ganar prioridad de línea mientras hostigas.",
          )
      }

    val mediumSoloKill =
      when {
        isAssassin || champion.burstRating >= 7 ->
          combo(
            "${champion.id}_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "Full All-In Burst Execution",
            "Ejecución total de ráfaga (All-In)",
            listOf("E", "Q", "R", "W", "AA"),
            "Close distance with $eNameEn, weave $qNameEn into $rNameEn burst, and finish with $wNameEn + AA before they reach tower.",
            "Acércate con $eNameTh, encadena $qNameTh con la ráfaga de $rNameTh y remata con $wNameTh + AA antes de que lleguen a su torreta.",
            "Confirm enemy Stasis / Flash cooldown first so your $rNameEn isn't negated.",
            "Confirma antes si el rival tiene Estasis o Destello (Flash) en enfriamiento para no desperdiciar tu $rNameTh.",
          )
        isTank ->
          combo(
            "${champion.id}_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "CC Chain Lockdown Kill",
            "Cadena de CC para asegurar la eliminación",
            listOf("R", "AA", "Q", "E", "W"),
            "Initiate with $rNameEn, weave AA + $qNameEn during knockup/stun window, then chain $eNameEn + $wNameEn to prevent any escape.",
            "Inicia con $rNameTh, intercala AA + $qNameTh durante el levantamiento/aturdimiento y encadena $eNameTh + $wNameTh para impedir el escape.",
            "Wait 0.2s between CCs so durations don't overlap needlessly.",
            "Espera 0.2 s entre cada CC para no solapar duraciones y mantener al enemigo inmovilizado el máximo tiempo.",
          )
        else ->
          combo(
            "${champion.id}_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "Ult Spike Duel Combo",
            "Combo de duelo en pico de definitiva",
            listOf("Q", "W", "R", "E", "AA"),
            "Whittle enemy to ~65% HP, lock in with $qNameEn -> $wNameEn -> $rNameEn, then use $eNameEn + AA to chase their retreat.",
            "Baja al rival a ~65% de vida, asegura $qNameTh -> $wNameTh -> $rNameTh y usa $eNameTh + AA para perseguir su retirada.",
            "Hold $eNameEn slightly after $rNameEn to track enemy Flash or dash direction.",
            "Guarda $eNameTh un instante tras $rNameTh para seguir el Destello o deslizamiento enemigo.",
          )
      }

    val mediumEscape =
      when {
        hasMobility ->
          combo(
            "${champion.id}_m_escape",
            ComboDifficulty.MEDIUM,
            ComboSituation.ESCAPE_SURVIVAL,
            "Terrain Kite & Escape",
            "Kiteo y escape sobre muros",
            listOf("Q", "W", "E", "Flash"),
            "Slow or zone pursuers with $qNameEn/$wNameEn, then angle $eNameEn across walls or toward your turret.",
            "Ralentiza o zonea a tus perseguidores con $qNameTh/$wNameTh y orienta $eNameTh para cruzar muros o volver a tu torreta.",
            "Wait for enemy gap-closers to be spent before burning Flash.",
            "Espera a que los enemigos gasten sus habilidades de acercamiento antes de usar Destello (Flash).",
          )
        else ->
          combo(
            "${champion.id}_m_escape",
            ComboDifficulty.MEDIUM,
            ComboSituation.ESCAPE_SURVIVAL,
            "Defensive Self-Peel Kite",
            "Kiteo defensivo y autoprotección",
            listOf("E", "W", "Q", "Flash"),
            "Drop $eNameEn/$wNameEn directly between yourself and divers, counter with $qNameEn, and Flash laterally over terrain if trapped.",
            "Lanza $eNameTh/$wNameTh entre tú y los diveadores, responde con $qNameTh y usa Destello lateralmente sobre un muro si quedas atrapado.",
            "Buy Stasis or Quicksilver Enchant against heavy dive/pick comps.",
            "Compra Estasis o Fajín de Mercurio (QSS) contra composiciones con mucho diveo o control.",
          )
      }

    val hardTeamfight =
      combo(
        "${champion.id}_h_tf",
        ComboDifficulty.HARD,
        ComboSituation.TEAMFIGHT,
        "Flash-Engage Teamfight Peak",
        "Iniciación con Destello en teamfight",
        if (isMarksman) listOf("W", "Q", "AA", "R", "E", "Flash")
        else listOf("Flash", "R", "Q", "W", "E", "AA"),
        if (isMarksman) {
          "Hold $eNameEn/Flash purely to dodge primary engage, melt front-to-back with $qNameEn/$wNameEn + AA, and snipe low carries with $rNameEn."
        } else {
          "Wait for grouped targets in objective fights, chain Flash into $rNameEn -> $qNameEn -> $wNameEn across multiple threats, and reposition with $eNameEn."
        },
        if (isMarksman) {
          "Guarda $eNameTh/Destello solo para esquivar la iniciación rival, derrite de adelante hacia atrás con $qNameTh/$wNameTh + AA y remata carries bajos con $rNameTh."
        } else {
          "Espera a que se agrupen en objetivos, encadena Destello -> $rNameTh -> $qNameTh -> $wNameTh sobre varios objetivos y reposiciónate con $eNameTh."
        },
        "Coordinate with your frontline CC timer so your burst/CC hits without overlap.",
        "Coordina el tiempo con el CC de tu línea frontal para que tu ráfaga y control impacten sin solaparse.",
      )

    return listOf(basicWaveClear, basicTrade, mediumSoloKill, mediumEscape, hardTeamfight)
  }

  private data class CuratedSynergyRule(
    val partnerId: String,
    val score: Int,
    val tagEn: String,
    val tagTh: String,
    val comboLabel: String,
    val reasonEn: String,
    val reasonTh: String,
  )

  private val CURATED_SYNERGIES: Map<String, List<CuratedSynergyRule>> =
    mapOf(
      "yasuo" to
        listOf(
          CuratedSynergyRule("malphite", 99, "Instant Knockup", "Levantamiento garantizado", "Malphite R → Yasuo R", "Malphite's Unstoppable Force guarantees multi-target R for Yasuo from fog.", "La Fuerza Imparable de Malphite garantiza una R múltiple de Yasuo desde la niebla."),
          CuratedSynergyRule("yone", 96, "Wind Brothers Chain", "Cadena de los hermanos", "Yone R/Q3 → Yasuo R", "Double AoE knockups + mixed crit/true burst melts front-to-back.", "Doble levantamiento en área + daño crítico y verdadero mixto para derretir teamfights."),
          CuratedSynergyRule("alistar", 95, "Frontline Knockup", "Levantamiento de línea frontal", "Alistar W-Q → Yasuo R", "Alistar W-Q engages reliably every 12s to feed Yasuo Ult resets.", "Alistar inicia con W-Q cada 12 s de forma fiable para alimentar la definitiva de Yasuo."),
          CuratedSynergyRule("wukong", 95, "Double Cyclone", "Doble Ciclón", "Wukong R → Yasuo R", "Wukong clone + Cyclone spins lift entire backlines for easy Ult chains.", "El clon + Ciclón de Wukong levantan a toda la línea trasera para encadenar definitivas fácilmente."),
          CuratedSynergyRule("nautilus", 93, "Point-Click Knockup", "Levantamiento apuntado", "Nautilus R → Yasuo R", "Point-and-click Depth Charge removes all juking against carry targets.", "Carga de Profundidad apuntada elimina cualquier evasión contra el carry objetivo."),
        ),
      "xayah" to
        listOf(
          CuratedSynergyRule("rakan", 99, "Lovers Duo Bonus", "Bono del dúo de amantes", "Rakan R-W → Xayah W+E", "Shared recall, extended E dash range, and dual W attack-speed buffs in Dragon Lane.", "Retirada compartida, alcance extendido en la E y doble mejora de velocidad de ataque con W en el carril del Dragón."),
          CuratedSynergyRule("nautilus", 94, "Lineup Snare Setup", "Preparación de inmovilización", "Nautilus Q/R → Xayah Q-E", "Long CC locks targets directly inside Xayah's feather recall line.", "El CC prolongado de Nautilus fija al objetivo justo en la línea de plumas de Xayah."),
          CuratedSynergyRule("thresh", 93, "Lantern + Hook", "Linterna + Gancho", "Thresh Q/E → Xayah Q-E", "Lantern saves Xayah between R cooldowns while Flay sets up 3-feather roots.", "La linterna salva a Xayah sin su R mientras Despellejar prepara inmovilizaciones con 3 plumas."),
          CuratedSynergyRule("braum", 92, "Wall + Feather Lockdown", "Muro + bloqueo con plumas", "Xayah W → Braum P → E", "Fast W autos stack Braum Passive instantaneously to trap divers.", "Los básicos rápidos de la W acumulan al instante la pasiva de Braum para atrapar diveadores."),
        ),
      "rakan" to
        listOf(
          CuratedSynergyRule("xayah", 99, "Lovers Duo Bonus", "Bono del dúo de amantes", "Rakan E-W → Xayah W+E", "Massive E range extension to Xayah plus shared W Attack Speed & recall.", "Enorme extensión de alcance de E hacia Xayah, además de compartir velocidad de ataque de W y retirada."),
          CuratedSynergyRule("samira", 95, "All-In Dive Buddy", "Dúo de diveo total", "Rakan R-W → Samira E-R", "Rakan clusters enemies with R-W so Samira hits 5-man Inferno Trigger safely.", "Rakan agrupa a los enemigos con R-W para que Samira conecte un Gatillo Infernal de 5 objetivos."),
          CuratedSynergyRule("kaisa", 94, "Instant Plasma Dive", "Diveo instantáneo con Plasma", "Rakan W → Kai'Sa R", "Rakan's W+Q adds Plasma stacks immediately so Kai'Sa Ults straight onto the carry.", "La W+Q de Rakan aplica cargas de Plasma al instante para que Kai'Sa entre con su R sobre el carry."),
          CuratedSynergyRule("yasuo", 94, "W Knockup → Ult", "Levantamiento de W → Definitiva", "Rakan R-W → Yasuo R", "Grand Entrance sets up grouped knockups for Yasuo Ult & Windwall cover.", "Entrada Triunfal prepara levantamientos agrupados para la R de Yasuo con cobertura de Muro de Viento."),
        ),
      "lucian" to
        listOf(
          CuratedSynergyRule("nami", 98, "Iconic Electrocute Lane", "Dúo icónico de Electrocutar", "Nami E → Lucian E-AA-Q", "Nami Tidecaller's Blessing (E) procs instantly on Lucian's passive double-shot for burst & slow.", "La Bendición de la Marea (E) de Nami se activa al instante con el doble disparo pasivo de Lucian para ráfaga y ralentización."),
          CuratedSynergyRule("braum", 95, "Instant Passive Stun", "Aturdimiento pasivo instantáneo", "Braum Q → Lucian E-AA-Q-AA", "Lucian double-shots stack Braum's Concussive Blows faster than any ADC.", "El doble disparo de Lucian acumula Golpes Concusivos de Braum más rápido que cualquier otro ADC."),
          CuratedSynergyRule("lulu", 93, "Hyper Skirmisher", "Hiper escaramuzador", "Lulu W/E → Lucian E-R", "Lulu shields & speeds Lucian during Culling so he kites and melts cleanly.", "Lulu otorga escudo y velocidad durante El Sacrificio para que Lucian kitee y derrita con facilidad."),
          CuratedSynergyRule("thresh", 91, "Aggressive 2v2 Pick", "2v2 agresivo temprano", "Thresh Q → Lucian E-Q-R", "Early hook catches let Lucian unleash full passive burst at level 2–3.", "Los ganchos tempranos permiten a Lucian soltar toda su ráfaga pasiva en nivel 2–3."),
        ),
      "samira" to
        listOf(
          CuratedSynergyRule("nautilus", 98, "Zero-Escape CC Chain", "Cadena de CC sin escape", "Nautilus Q-R → Samira P-R", "Every Nautilus CC extends via Samira's knockup Passive, feeding free Style & Ult.", "Cada CC de Nautilus se extiende con la pasiva de Samira, cargando Estilo y definitiva gratis."),
          CuratedSynergyRule("leona", 97, "Sunlight Dive Duo", "Dúo de diveo solar", "Leona E-Q-R → Samira E-R", "Leona tanks turret and chains 3 stuns while Samira dives in with Inferno Trigger.", "Leona tanquea la torreta y encadena 3 aturdimientos mientras Samira entra con Gatillo Infernal."),
          CuratedSynergyRule("alistar", 96, "Tower-Dive Tank", "Tanque de diveo bajo torreta", "Alistar W-Q → Samira P-E-R", "Knockup triggers Samira Passive and Alistar's Ult soaks focus during R.", "El levantamiento activa la pasiva de Samira y la R de Alistar absorbe el foco durante su definitiva."),
          CuratedSynergyRule("rakan", 94, "Grouped Backline R", "R agrupada en línea trasera", "Rakan R-W → Samira E-R", "Rakan's fast Charm pulls carries tight together for maximum Samira Ult hits.", "El rápido encanto de Rakan junta a los carries para maximizar el daño de la R de Samira."),
        ),
      "jinx" to
        listOf(
          CuratedSynergyRule("lulu", 98, "Hypercarry Peel & Polymorph", "Peel y polimorfia para hipercarry", "Lulu R/W → Jinx W-Q", "Lulu Polymorph stops assassins while Wild Growth + Pix let Jinx trigger Get Excited!.", "La polimorfia de Lulu frena asesinos mientras ¡Enorme! + Pix permiten a Jinx activar ¡A toda marcha!."),
          CuratedSynergyRule("thresh", 96, "Lantern Safety Net", "Red de seguridad con Linterna", "Thresh W/E → Jinx E-Q", "Lantern solves Jinx's lack of dashes, and Flay/Hook hold targets inside Flame Chompers.", "La linterna cubre la falta de movilidad de Jinx y Despellejar/Gancho meten enemigos en sus Mascafuegos."),
          CuratedSynergyRule("braum", 94, "Shield Wall + AoE Rockets", "Muro de escudo + cohetes en área", "Braum E/R → Jinx Q-E", "Braum blocks burst projectiles and slows whole teams for Jinx's splash rockets.", "Braum bloquea proyectiles de ráfaga y ralentiza al equipo rival para los cohetes de área de Jinx."),
          CuratedSynergyRule("milio", 94, "Extreme Rocket Range", "Alcance extremo de cohetes", "Milio W/R → Jinx Q+AA", "Extra attack range + AoE cleanse let Jinx shred from off-screen safety.", "El alcance extra + limpieza en área dejan a Jinx arrasar desde fuera de peligro."),
        ),
      "miss_fortune" to
        listOf(
          CuratedSynergyRule("amumu", 98, "Curse + Bullet Time", "Maldición + Lluvia de Balas", "Amumu R → MF E-R", "Amumu's huge AoE stun traps 4–5 enemies inside the entire Bullet Time cone.", "El enorme aturdimiento en área de Amumu atrapa a 4–5 rivales dentro de toda Lluvia de Balas."),
          CuratedSynergyRule("leona", 96, "Solar Flare Lock", "Bloqueo de Llamarada Solar", "Leona R → MF E-R", "Long-range Solar Flare sets up instant E slow + R wave-melt.", "Llamarada Solar a distancia prepara la ralentización de E + R para borrar la pelea."),
          CuratedSynergyRule("jarvan_iv", 95, "Cataclysm Cage Combo", "Jaula de Cataclismo", "J4 R → MF E-R", "Jarvan's Cataclysm traps dashless carries inside the exact width of Bullet Time.", "El Cataclismo de Jarvan atrapa carries sin escape justo en el ancho de Lluvia de Balas."),
          CuratedSynergyRule("seraphine", 94, "Encore + Double Slow", "Bis + doble ralentización", "MF E → Seraphine R → MF R", "MF's Make It Rain guarantees Seraphine E root, chaining Encore into Bullet Time.", "Que Llueva de MF asegura la raíz de E de Seraphine, encadenando Bis con Lluvia de Balas."),
        ),
      "katarina" to
        listOf(
          CuratedSynergyRule("amumu", 97, "CC Absorb + Reset", "Absorción de CC + reinicios", "Amumu R → Katarina E-W-Q-R", "Amumu forces enemy stuns on himself and locks the backline so Katarina spins undisturbed.", "Amumu atrae los aturdimientos y fija la línea trasera para que Katarina gire sin interrupciones."),
          CuratedSynergyRule("malphite", 95, "Engage Distraction", "Distracción de iniciación", "Malphite R → Katarina E-R", "Malphite bursts squishies to reset threshold immediately for Katarina.", "Malphite baja la vida de los frágiles al umbral inmediato de reinicio de Katarina."),
          CuratedSynergyRule("galio", 95, "Hero's Entrance Dive Cover", "Cobertura con Entrada Heroica", "Katarina E-W → Galio R → Kat R", "Galio Ults onto Katarina mid-dive for magic shield + AoE Taunt.", "Galio cae con R sobre Katarina dando escudo mágico + provocación en área."),
          CuratedSynergyRule("yuumi", 93, "Speed + Heal Reset", "Velocidad + curación en reinicios", "Yuumi R/E → Katarina E-R", "Yuumi anchors onto Katarina with movespeed, heal, and root waves during resets.", "Yuumi se ancla a Katarina aportando velocidad, curación y ondas inmovilizadoras durante los reinicios."),
        ),
      "ori" to emptyList(),
    )

  internal fun curatedPartnersFor(
    champion: ChampionData,
    byId: Map<String, ChampionData>,
  ): List<TeamSynergyPartner> {
    val rules = CURATED_SYNERGIES[champion.id].orEmpty()
    if (rules.isNotEmpty()) {
      return rules.mapNotNull { rule ->
        val partner = byId[rule.partnerId] ?: return@mapNotNull null
        TeamSynergyPartner(
          champion = partner,
          synergyScore = rule.score,
          tagEn = rule.tagEn,
          tagTh = rule.tagTh,
          comboSequenceLabel = rule.comboLabel,
          reasonEn = rule.reasonEn,
          reasonTh = rule.reasonTh,
        )
      }
    }
    return emptyList()
  }

  fun getTeamSynergies(
    myChampion: ChampionData,
    allChampions: List<ChampionData>,
    limit: Int = 5,
  ): List<TeamSynergyPartner> = TeamSynergyEngine.getTeamSynergies(myChampion, allChampions, limit)

  fun getTeamSynergies(
    myChampion: ChampionData,
    myLane: Lane,
    allChampions: List<ChampionData>,
    limit: Int = 5,
  ): List<TeamSynergyPartner> = TeamSynergyEngine.getTeamSynergies(myChampion, allChampions, limit)
}
