package com.riftwise.app

import com.riftwise.app.data.Lang
import com.riftwise.app.domain.ResultNotificationText
import com.riftwise.app.domain.ResultNoticeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultNotificationTextTest {
  @Test
  fun scanResultShowsFoundCountInThaiAndEnglish() {
    val th = ResultNotificationText.forScanResult(Lang.TH, matchedCount = 9, totalCount = 10)
    assertEquals(ResultNoticeKind.SCAN, th.kind)
    assertEquals(9, th.badgeCount)
    assertTrue("Thai notice should include 9/10", th.body.contains("9/10"))

    val en = ResultNotificationText.forScanResult(Lang.EN, matchedCount = 9, totalCount = 10)
    assertEquals(ResultNoticeKind.SCAN, en.kind)
    assertEquals(9, en.badgeCount)
    assertTrue("English notice should include 9/10", en.body.contains("9/10"))
  }

  @Test
  fun scanZeroFoundUsesDedicatedEmptyMessage() {
    val th = ResultNotificationText.forScanResult(Lang.TH, matchedCount = 0, totalCount = 10)
    assertEquals(0, th.badgeCount)
    assertTrue("Thai 0/10 should report no champion found", th.body.contains("ไม่พบแชมเปี้ยน") && th.body.contains("0/10"))

    val en = ResultNotificationText.forScanResult(Lang.EN, matchedCount = 0, totalCount = 10)
    assertEquals(0, en.badgeCount)
    assertTrue("English 0/10 should report 0/10 champions", en.body.contains("0/10") && en.title.contains("No champions"))
  }

  @Test
  fun coachReplyNormalizesWhitespaceAndTruncatesLongMessages() {
    val longReply = "1. Build Anti-heal first.\n\n2. Respect Darius level 6 all-in around dragon pit and keep flash up for the teamfight."
    val en = ResultNotificationText.forCoachReply(Lang.EN, longReply, maxChars = 48)
    assertEquals(ResultNoticeKind.COACH, en.kind)
    assertEquals(1, en.badgeCount)
    assertTrue("Truncated body must fit maxChars: ${en.body}", en.body.length <= 48)
    assertTrue("Truncated body should end with ellipsis", en.body.endsWith("…"))
    assertEquals(longReply, en.fullText)

    val thBlank = ResultNotificationText.forCoachReply(Lang.TH, "   \n  ")
    assertTrue("Blank reply should use Thai fallback", thBlank.body.contains("โค้ชตอบกลับแล้ว"))
  }

  @Test
  fun coachAndScanErrorsAreReportedInSelectedLanguage() {
    val scanErr = ResultNotificationText.forScanError(Lang.EN)
    assertEquals(ResultNoticeKind.ERROR, scanErr.kind)
    assertEquals("Scan failed", scanErr.title)

    val coachErr = ResultNotificationText.forCoachError(Lang.TH, "Timeout")
    assertEquals(ResultNoticeKind.ERROR, coachErr.kind)
    assertEquals("โค้ช AI ผิดพลาด", coachErr.title)
    assertEquals("Timeout", coachErr.body)
  }
}
