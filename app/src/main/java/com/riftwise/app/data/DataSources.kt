package com.riftwise.app.data

data class DataSourceAttribution(
  val badge: String,
  val titleTh: String,
  val titleEn: String,
  val detailTh: String,
  val detailEn: String,
)

/** Centralized constants for all data source badges, attributions, and notices shown in AboutScreen. */
object DataSources {
  const val BADGE_OFFICIAL = "OFFICIAL"
  const val BADGE_COMMUNITY = "COMMUNITY"
  const val BADGE_WRTRUEMETA = "WRTRUEMETA"
  const val BADGE_CHINA_CHALLENGER = "CN CHALLENGER"

  const val RIOT_DISCLAIMER_EN =
    "RiftWise is a fan-made utility and isn't endorsed by Riot Games. It doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games, League of Legends, and Wild Rift are trademarks or registered trademarks of Riot Games, Inc."

  const val RIOT_DISCLAIMER_TH =
    "RiftWise es una aplicación de apoyo al juego creada por fans. No está avalada por Riot Games ni refleja las opiniones oficiales de Riot Games o de sus afiliados"

  const val ESTIMATES_NOTE_TH =
    "La eficiencia de oro, la vida efectiva, la puntuación de selección y los picos de poder se calculan a partir de los datos incluidos en la aplicación y se muestran como estimaciones"

  const val ESTIMATES_NOTE_EN =
    "Gold efficiency, Effective HP, draft scores, and power spike indicators are computed from bundled game data and labeled as estimates where shown."

  val ALL: List<DataSourceAttribution> =
    listOf(
      DataSourceAttribution(
        badge = BADGE_OFFICIAL,
        titleTh = "Notas oficiales de parches de Riot Wild Rift",
        titleEn = "Notas oficiales del parche de Riot Wild Rift",
        detailTh = "Detalles de parches, estadísticas base de campeones y descripciones de objetos y runas de las notas oficiales",
        detailEn = "Cambios oficiales en el parche, estadísticas básicas de campeones y descripciones de objetos/runas.",
      ),
      DataSourceAttribution(
        badge = BADGE_COMMUNITY,
        titleTh = "Guías y datos de la comunidad",
        titleEn = "Guías de la comunidad y referencias de emparejamientos",
        detailTh = "Configuraciones recomendadas, contraataques y consejos de carril recopilados y adaptados para la aplicación",
        detailEn = "Construcciones recomendadas, contranotas y sugerencias de carriles seleccionadas de las guías de la comunidad de Wild Rift.",
      ),
      DataSourceAttribution(
        badge = BADGE_WRTRUEMETA,
        titleTh = "WrTrueMeta (clasificación)",
        titleEn = "WrTrueMeta Estadísticas de clasificación",
        detailTh = "Porcentaje de victorias y clasificación de los mejores jugadores de cada campeón (servidor de la UE)",
        detailEn = "Las tasas de victorias de los mejores jugadores de la tabla de clasificación y las clasificaciones de niveles se capturan en el juego.",
      ),
      DataSourceAttribution(
        badge = BADGE_CHINA_CHALLENGER,
        titleTh = "Estadísticas de Challenger del servidor chino (cambios del parche)",
        titleEn = "Estadísticas del Challenger de China (Patch Movers)",
        detailTh = "Variación del porcentaje de victorias y de selección antes y después del parche, para la sección de cambios del parche",
        detailEn = "Tasa de victorias antes y después del parche y deltas de tasa de selección para los Movers de parches.",
      ),
    )
}
