package com.riftwise.app

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Riot official fields in tools/overrides/riot_official.json must hold in the bundled data and in the repo pack. */
class RiotOfficialOverrideTest {
  private fun file(vararg candidates: String) = candidates.map(::File).first { it.exists() }

  private val overrides =
    JSONObject(file("../tools/overrides/riot_official.json", "tools/overrides/riot_official.json").readText()).getJSONObject("champions")

  private fun check(championsJson: File) {
    val champs = JSONObject(championsJson.readText()).getJSONArray("champions")
    val byId = (0 until champs.length()).map { champs.getJSONObject(it) }.associateBy { it.getString("id") }
    overrides.keys().forEach { id ->
      val o = overrides.getJSONObject(id)
      val c = byId[id]
      assertNotNull("$id in ${championsJson.path}", c)
      c!!
      if (o.has("roles")) {
        val want = o.getJSONArray("roles").let { a -> (0 until a.length()).map { a.getString(it) } }
        val got = c.getJSONArray("roles").let { a -> (0 until a.length()).map { a.getString(it) } }
        assertEquals("$id roles", want, got)
      }
      if (o.has("difficulty")) assertEquals("$id difficulty", o.getInt("difficulty"), c.getInt("difficulty"))
      if (o.has("officialSource")) assertEquals("$id officialSource", o.getString("officialSource"), c.getString("officialSource"))
      o.optJSONObject("abilities")?.let { names ->
        val abilities = c.getJSONArray("abilities")
        val bySlot = (0 until abilities.length()).map { abilities.getJSONObject(it) }.associateBy { it.getString("slot") }
        names.keys().forEach { slot -> assertEquals("$id $slot", names.getString(slot), bySlot[slot]?.getString("nameEn")) }
      }
    }
  }

  @Test
  fun `overrides list RekSai as Riot shows her`() {
    val r = overrides.getJSONObject("reksai")
    assertEquals(1, r.getInt("difficulty"))
    assertEquals("FIGHTER", r.getJSONArray("roles").getString(0))
    assertTrue(r.getString("officialSource").contains("wildrift.leagueoflegends.com"))
  }

  @Test
  fun `bundled champions keep the Riot official fields`() =
    check(file("src/main/assets/data/champions.json", "app/src/main/assets/data/champions.json"))

  @Test
  fun `repo data pack keeps the Riot official fields`() = check(File(TestData.packDir, "champions.json"))
}
