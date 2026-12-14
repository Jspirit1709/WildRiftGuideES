package com.riftwise.app

import com.riftwise.app.data.AiProvider
import com.riftwise.app.scan.ScanLayout
import com.riftwise.app.scan.VisionScanProtocol
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisionScanProtocolTest {
  private val champs = TestData.bundled.champions

  @Test
  fun `parses fenced JSON into 10 slots and maps names`() {
    val text =
      "```json\n{\"ally\":[\"Kai'Sa\",\"Vi\",null,\"Wukong\",\"unknown\"],\"enemy\":[\"Viego\",\"Nunu\",\"Kaisa\",null,null]}\n```"
    val slots = VisionScanProtocol.parseAnswer(text, champs)
    assertEquals(10, slots.size)
    assertEquals(5, slots.count { it.ally })
    assertEquals("kaisa", slots[0].top?.championId)
    assertEquals("vi", slots[1].top?.championId)
    assertNull(slots[2].top)
    assertEquals("wukong", slots[3].top?.championId)
    assertNull(slots[4].top)
    assertEquals("viego", slots[5].top?.championId)
    assertEquals("nunu", slots[6].top?.championId)
    assertEquals("kaisa", slots[7].top?.championId)
  }

  @Test
  fun `short or ambiguous names are not guessed`() {
    assertNull(VisionScanProtocol.matchName("V", champs))
    assertNull(VisionScanProtocol.matchName("null", champs))
    assertEquals("vi", VisionScanProtocol.matchName("VI", champs)?.championId)
  }

  @Test
  fun `gemini request carries image and json mime`() {
    val req = VisionScanProtocol.build(AiProvider.GEMINI, "k", "gemini-2.5-flash", "QUJD", ScanLayout.CHAMPION_SELECT)
    assertTrue(req.url.endsWith("gemini-2.5-flash:generateContent"))
    assertEquals("k", req.headers["x-goog-api-key"])
    val body = JSONObject(req.body)
    val parts = body.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
    assertEquals("QUJD", parts.getJSONObject(1).getJSONObject("inline_data").getString("data"))
    assertEquals("application/json", body.getJSONObject("generationConfig").getString("responseMimeType"))
  }

  @Test
  fun `openai request uses data url and reply is parsed`() {
    val req = VisionScanProtocol.build(AiProvider.OPENAI, "k", "gpt-4o-mini", "QUJD", ScanLayout.LOADING_SCREEN)
    assertEquals("Bearer k", req.headers["Authorization"])
    assertTrue(req.body.contains("data:image/jpeg;base64,QUJD"))
    val reply =
      JSONObject()
        .put(
          "choices",
          org.json.JSONArray().put(
            JSONObject().put("message", JSONObject().put("content", "{\"ally\":[\"Vi\"],\"enemy\":[]}"))
          ),
        )
        .toString()
    val slots = VisionScanProtocol.parse(AiProvider.OPENAI, reply, champs)
    assertEquals(10, slots.size)
    assertEquals("vi", slots[0].top?.championId)
    assertTrue(slots.drop(1).all { it.top == null })
  }
}
