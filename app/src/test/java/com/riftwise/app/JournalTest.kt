package com.riftwise.app

import com.riftwise.app.data.JournalCodec
import com.riftwise.app.data.Lane
import com.riftwise.app.data.MatchEntry
import com.riftwise.app.data.MatchResult
import com.riftwise.app.data.MistakeTag
import com.riftwise.app.domain.JournalStats
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalTest {
  private fun entry(id: Long, result: MatchResult, champ: String = "ahri", vararg tags: MistakeTag) =
    MatchEntry(id, id, champ, Lane.MID, result, 5, 2, 7, tags.toSet(), "note $id")

  @Test
  fun `codec round trips entries`() {
    val list = listOf(entry(1, MatchResult.WIN, "ahri", MistakeTag.POOR_VISION), entry(2, MatchResult.LOSS))
    assertEquals(list, JournalCodec.decode(JournalCodec.encode(list)))
  }

  @Test
  fun `codec survives corrupt input`() {
    assertEquals(emptyList<MatchEntry>(), JournalCodec.decode("{not json"))
    assertEquals(emptyList<MatchEntry>(), JournalCodec.decode(null))
  }

  @Test
  fun `summary computes win rate streak and focus`() {
    val entries =
      listOf(
        entry(1, MatchResult.WIN, "ahri"),
        entry(2, MatchResult.LOSS, "ahri", MistakeTag.OVEREXTENDED),
        entry(3, MatchResult.LOSS, "zed", MistakeTag.OVEREXTENDED, MistakeTag.TILTED),
        entry(4, MatchResult.LOSS, "zed", MistakeTag.OVEREXTENDED),
      )
    val s = JournalStats.summarize(entries.shuffled())
    assertEquals(4, s.games)
    assertEquals(0.25f, s.winRate, 0.001f)
    assertEquals(-3, s.streak)
    assertEquals(MistakeTag.OVEREXTENDED, s.focus?.tag)
    assertEquals(3, s.focus?.occurrences)
    assertEquals(2, s.champions.first().games)
    assertEquals((20 + 28).toFloat() / 8, s.kda, 0.001f)
  }
}
