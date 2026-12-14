package com.riftwise.app

import com.riftwise.app.data.Champion
import com.riftwise.app.data.ChampionProfile
import com.riftwise.app.data.DamageType
import com.riftwise.app.data.GameData
import com.riftwise.app.data.GameDataParser
import com.riftwise.app.data.Lane
import com.riftwise.app.data.Role
import com.riftwise.app.data.Txt
import java.io.File

object TestData {
  /** Repo-root datapack/ folder (signed with the production key by tools/sign_pack.sh). */
  val packDir: File by lazy { listOf(File("../datapack"), File("datapack")).first { File(it, "manifest.json").exists() } }

  /** The real bundled data pack, read straight from src/main/assets. */
  val bundled: GameData by lazy {
    val dir = listOf(File("src/main/assets/data"), File("app/src/main/assets/data")).first { it.exists() }
    GameDataParser.parse(
      File(dir, "champions.json").readText(),
      File(dir, "patches.json").readText(),
      File(dir, "items.json").readText(),
    )
  }

  fun champ(
    id: String,
    damage: DamageType = DamageType.AD,
    lanes: List<Lane> = listOf(Lane.MID),
    tank: Int = 3,
    cc: Int = 3,
    early: Int = 5,
    late: Int = 5,
    tags: List<String> = emptyList(),
    counters: List<String> = emptyList(),
    favorable: List<String> = emptyList(),
  ) =
    Champion(
      id = id,
      nameEn = id.replaceFirstChar { it.uppercase() },
      nameTh = id,
      titleEn = "",
      titleTh = "",
      roles = listOf(Role.FIGHTER),
      lanes = lanes,
      damageType = damage,
      difficulty = 2,
      profile = ChampionProfile(early, 5, late, 5, 5, tank, cc, 5, 5),
      strengths = emptyList(),
      weaknesses = emptyList(),
      earlyPlan = Txt("", ""),
      midPlan = Txt("", ""),
      latePlan = Txt("", ""),
      threatTags = tags,
      counterIds = counters,
      favorableAgainstIds = favorable,
      abilities = emptyList(),
    )
}
