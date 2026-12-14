package com.example

import com.example.core.time.IstDate
import com.example.data.local.entity.InboxEventType
import com.example.inbox.WhatsAppMessageParser
import com.example.inbox.WhatsAppNotificationListenerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsAppParserTest {

  private val today = IstDate(2026, 12, 14) // Monday

  @Test
  fun `parses hinglish class message with kal time subject and room`() {
    val msg = "kal 10 baje DBMS ki class hogi room 204"
    val parsed = WhatsAppMessageParser.parse(msg, today)
    assertNotNull(parsed)
    assertEquals(InboxEventType.CLASS, parsed!!.detectedType)
    assertEquals("DBMS", parsed.subject)
    assertEquals("2026-12-15", parsed.dateIso)
    assertEquals(10 * 60, parsed.startMinuteOfDay)
    assertEquals("Room 204", parsed.venue)
  }

  @Test
  fun `parses cancellation message in hinglish`() {
    val msg = "aaj 2:30 PM OS lab cancel ho gayi hai"
    val parsed = WhatsAppMessageParser.parse(msg, today)
    assertNotNull(parsed)
    assertEquals(InboxEventType.CANCEL, parsed!!.detectedType)
    assertEquals("OS Lab", parsed.subject)
    assertEquals("2026-12-14", parsed.dateIso)
    assertEquals(14 * 60 + 30, parsed.startMinuteOfDay)
  }

  @Test
  fun `parses reschedule message with new time and room`() {
    val msg = "DBMS class shifted to 11:15 AM room 302"
    val parsed = WhatsAppMessageParser.parse(msg, today)
    assertNotNull(parsed)
    assertEquals(InboxEventType.RESCHEDULE, parsed!!.detectedType)
    assertEquals("DBMS", parsed.subject)
    assertEquals(11 * 60 + 15, parsed.startMinuteOfDay)
    assertEquals("Room 302", parsed.venue)
  }

  @Test
  fun `parses hindi devanagari class notification`() {
    val msg = "कल सुबह 9 बजे CN लेक्चर LT-2 में होगा"
    val parsed = WhatsAppMessageParser.parse(msg, today)
    assertNotNull(parsed)
    assertEquals(InboxEventType.CLASS, parsed!!.detectedType)
    assertEquals("CN", parsed.subject)
    assertEquals("2026-12-15", parsed.dateIso)
    assertEquals(9 * 60, parsed.startMinuteOfDay)
    assertEquals("LT-2", parsed.venue)
  }

  @Test
  fun `parses evening viva event with parso and lab venue`() {
    val msg = "parso sham 4 baje DSA viva hoga CSE Lab 2"
    val parsed = WhatsAppMessageParser.parse(msg, today)
    assertNotNull(parsed)
    assertEquals(InboxEventType.EVENT, parsed!!.detectedType)
    assertEquals("DSA Viva", parsed.subject)
    assertEquals("2026-12-16", parsed.dateIso)
    assertEquals(16 * 60, parsed.startMinuteOfDay)
    assertEquals("CSE Lab 2", parsed.venue)
  }

  @Test
  fun `ignores casual non-academic chat messages`() {
    assertNull(WhatsAppMessageParser.parse("Good morning bhai log, chai peene chale?", today))
    assertNull(WhatsAppMessageParser.parse("Happy birthday Rahul!", today))
    assertNull(WhatsAppMessageParser.parse("ok", today))
  }

  @Test
  fun `deduplication hash normalizes whitespace and casing`() {
    val h1 = WhatsAppMessageParser.computeMessageHash(
      "BEU CSE 5th",
      "CR",
      "kal   10 baje DBMS class hogi",
    )
    val h2 = WhatsAppMessageParser.computeMessageHash(
      "beu cse 5th ",
      "cr",
      "Kal 10 baje DBMS class hogi",
    )
    val h3 = WhatsAppMessageParser.computeMessageHash(
      "BEU CSE 5th",
      "CR",
      "kal 11 baje DBMS class hogi",
    )
    assertEquals(h1, h2)
    assertNotEquals(h1, h3)
  }

  @Test
  fun `normalizes grouped whatsapp notification titles cleanly`() {
    assertEquals(
      "BEU CSE 5th Sem",
      WhatsAppNotificationListenerService.normalizeWhatsAppGroupTitle("BEU CSE 5th Sem (4 messages)"),
    )
  }

  @Test
  fun `sanitizes control characters and bounds oversized messages`() {
    val huge = "kal 10 baje DBMS class room 204 " + "x".repeat(5000)
    val sanitized = WhatsAppMessageParser.sanitizeInput("hello\u0000\u0007 world")
    assertEquals("hello world", sanitized)
    assertEquals(2000, WhatsAppMessageParser.sanitizeInput(huge).length)
    val parsed = WhatsAppMessageParser.parse(huge, today)
    assertNotNull(parsed)
    assertEquals("DBMS", parsed!!.subject)
  }
}
