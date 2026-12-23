package com.riftwise.app.domain


internal object CuratedCombosPart4 {
  val entries: Map<String, List<ChampionComboEntry>> = mapOf(
      "jinx" to
        listOf(
          combo(
            "jnx_b_wc",
            ComboDifficulty.BASIC,
            ComboSituation.WAVE_CLEAR,
            "Fishbones Rocket Shove",
            "Limpia la oleada con el cañón Q",
            listOf("Q (Rocket)", "AA", "Q (Minigun)"),
            "Switch to Fishbones Rockets for splash clear on grouped minions, then swap back to Pow-Pow Minigun to save mana.",
            "Cambia al cañón Q para golpear a varios súbditos y vuelve a la ametralladora para ahorrar maná",
            "One rocket splashes all 3 caster minions once you have Runaan's or IE.",
            "Dispara solo dos o tres veces con el cañón y vuelve a la ametralladora para avanzar rápido sin desperdiciar maná",
          ),
          combo(
            "jnx_b_trade",
            ComboDifficulty.BASIC,
            ComboSituation.LANE_TRADE,
            "Range Poke & Zap",
            "Hostiga desde lejos con el cañón y W",
            listOf("Q (Rocket)", "AA", "W", "Q (Minigun)"),
            "Abuse rocket bonus range when enemy ADC steps up to last-hit, follow with Zap (W) only if minion line clears.",
            "Dispara con el cañón cuando el tirador rival se acerque a dar el último golpe; si el camino está despejado, repite con W",
            "Rockets get 110% AD scaling and longer range — harass freely out of short-range ADC reach.",
            "El cañón tiene más alcance que la mayoría de los tiradores; aprovecha cada último golpe enemigo para acertar gratis",
          ),
          combo(
            "jnx_m_solo",
            ComboDifficulty.MEDIUM,
            ComboSituation.SOLO_KILL,
            "Chompers Snare & Mega Rocket",
            "Atrapa con E y remata con la definitiva",
            listOf("E", "W", "AA", "R"),
            "Drop Flame Chompers (E) slightly behind the enemy's retreat path, hit W slow into rocket autos, and snipe with Super Mega Death Rocket (R).",
            "Coloca la trampa E en la ruta de escape, ralentiza con W para empujar al enemigo hacia ella y remata con el cohete R",
            "Layer E directly under CC'd targets from your support so Chompers arm in time.",
            "Espera a que tu apoyo inicie el control y coloca E bajo el enemigo para que la trampa se active a tiempo",
          ),
          combo(
            "jnx_m_escape",
            ComboDifficulty.MEDIUM,
            ComboSituation.ESCAPE_SURVIVAL,
            "Self-Chompers & Zap Kite",
            "Coloca E para defenderte y escapar",
            listOf("E", "W", "Flash"),
            "Drop Chompers directly at your own feet between you and the assassin, shoot W behind to slow, and kite back.",
            "Coloca E a tus pies para frenar al asesino que se acerca; ralentízalo con W mientras te retiras",
            "Jinx E stops dashes like Lee Sin Q2, Leona E, and Vi Q mid-flight!",
            "La trampa E interrumpe muchos desplazamientos en el aire; colócala delante de ti para protegerte",
          ),
          combo(
            "jnx_h_tf",
            ComboDifficulty.HARD,
            ComboSituation.TEAMFIGHT,
            "Get Excited Reset Snowball",
            "Activa la pasiva para acelerar y barrer el combate",
            listOf("E", "W", "R", "AA", "Q (Rocket)"),
            "Stay max range behind tanks, fire R onto any sub-35% target or assist to trigger Get Excited!, then rocket-splash the entire team at warp speed.",
            "Quédate al máximo alcance detrás del tanque. Usa R para eliminar a un enemigo con poca vida o conseguir una asistencia, activa ¡A tope! y barre al equipo con disparos acelerados",
            "Get Excited! triggers on Epic Monster kills & Towers too — use Drake/Tower resets to chase!",
            "La pasiva también se activa al ayudar a destruir una torreta o al dragón; aprovecha la velocidad para perseguir y atacar durante el combate",
          ),
        )
  )
}
