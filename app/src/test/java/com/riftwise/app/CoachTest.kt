package com.riftwise.app

import com.riftwise.app.coach.ChatMessage
import com.riftwise.app.coach.CoachContext
import com.riftwise.app.coach.CoachProtocol
import com.riftwise.app.data.AiProvider
import com.riftwise.app.data.Lang
import com.riftwise.app.domain.DraftAnalyzer
import com.riftwise.app.domain.JournalStats
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachTest {
  private val history = listOf(ChatMessage(true, "hi"), ChatMessage(false, "hello"), ChatMessage(true, "plan?"))

  @Test
  fun `gemini request uses header key and model roles`() {
    val req = CoachProtocol.build(AiProvider.GEMINI, "KEY", "gemini-2.5-flash", "SYS", history)
    assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent", req.url)
    assertEquals("KEY", req.headers["x-goog-api-key"])
    val body = JSONObject(req.body)
    val contents = body.getJSONArray("contents")
    assertEquals(3, contents.length())
    assertEquals("model", contents.getJSONObject(1).getString("role"))
    assertEquals("SYS", body.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text"))
    assertTrue("key must not be in the URL", !req.url.contains("KEY"))
  }

  @Test
  fun `openai request puts system first`() {
    val req = CoachProtocol.build(AiProvider.OPENAI, "KEY", "gpt-4o-mini", "SYS", history)
    assertEquals("Bearer KEY", req.headers["Authorization"])
    val messages = JSONObject(req.body).getJSONArray("messages")
    assertEquals(4, messages.length())
    assertEquals("system", messages.getJSONObject(0).getString("role"))
    assertEquals("assistant", messages.getJSONObject(2).getString("role"))
  }

  @Test
  fun `responses are parsed for both providers`() {
    val gemini = """{"candidates":[{"content":{"parts":[{"text":"Push "},{"text":"bot."}]}}]}"""
    assertEquals("Push bot.", CoachProtocol.parse(AiProvider.GEMINI, gemini))
    val openai = """{"choices":[{"message":{"role":"assistant","content":" Ward river. "}}]}"""
    assertEquals("Ward river.", CoachProtocol.parse(AiProvider.OPENAI, openai))
  }

  @Test(expected = IllegalStateException::class)
  fun `api error body throws`() {
    CoachProtocol.parse(AiProvider.GEMINI, """{"error":{"message":"API key not valid"}}""")
  }

  @Test
  fun `system prompt carries patch draft and language`() {
    val d = TestData.bundled
    val allies = listOf("darius").mapNotNull(d::champion)
    val enemies = listOf("garen", "soraka").mapNotNull(d::champion)
    val report = DraftAnalyzer.analyze(allies, enemies, d.champions, items = d.items)
    val prompt = CoachContext.system(Lang.TH, d, allies, enemies, report, JournalStats.summarize(emptyList())) { it }
    assertTrue(prompt.contains("Always answer in Thai"))
    assertTrue(prompt.contains("7.3g"))
    assertTrue(prompt.contains("Ally: Darius"))
    assertTrue(prompt.contains("never invent patch numbers"))
  }
}
