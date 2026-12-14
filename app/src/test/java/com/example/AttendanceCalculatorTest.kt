package com.example

import com.example.core.time.IstZone
import com.example.data.local.entity.AttendanceLogEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.AttendanceSubjectEntity
import com.example.data.local.entity.TodayClassEntity
import com.example.domain.AttendanceCalculator
import com.example.notifications.ClassReminderScheduler
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceCalculatorTest {

  @Test
  fun `bunk count is exact when above 75 percent`() {
    val subject = AttendanceSubjectEntity(
      id = 1L,
      subjectName = "DBMS",
      targetPercent = 75,
      initialPresent = 15,
      initialAbsent = 2,
      initialCancelled = 3,
      createdAtMillis = 0L,
    )
    val summary = AttendanceCalculator.computeSubjectSummary(subject, emptyList())
    assertTrue(summary.isSafe)
    assertEquals(17, summary.totalConducted) // cancelled excluded
    assertEquals(3, summary.canBunkCount) // 15 / 20 = 75%
    assertEquals("3 classes bunk kar sakte ho", summary.adviceText)
  }

  @Test
  fun `must attend count is exact when below 75 percent`() {
    val subject = AttendanceSubjectEntity(
      id = 2L,
      subjectName = "OS",
      targetPercent = 75,
      initialPresent = 7,
      initialAbsent = 3,
      initialCancelled = 0,
      createdAtMillis = 0L,
    )
    val summary = AttendanceCalculator.computeSubjectSummary(subject, emptyList())
    assertFalse(summary.isSafe)
    assertEquals(2, summary.mustAttendCount) // (7+2)/(10+2) = 9/12 = 75%
    assertEquals("2 lagatar classes attend karni padegi", summary.adviceText)
  }

  @Test
  fun `logs combine with initial counts and cancelled does not reduce percentage`() {
    val subject = AttendanceSubjectEntity(
      id = 3L,
      subjectName = "CN",
      targetPercent = 75,
      initialPresent = 3,
      initialAbsent = 1,
      initialCancelled = 0,
      createdAtMillis = 0L,
    )
    val logs = listOf(
      AttendanceLogEntity(id = 1L, subjectId = 3L, date = "2026-12-13", status = AttendanceStatus.CANCELLED, loggedAtMillis = 1L),
      AttendanceLogEntity(id = 2L, subjectId = 3L, date = "2026-12-13", status = AttendanceStatus.PRESENT, loggedAtMillis = 2L),
    )
    val summary = AttendanceCalculator.computeSubjectSummary(subject, logs)
    assertEquals(4, summary.presentCount)
    assertEquals(1, summary.absentCount)
    assertEquals(1, summary.cancelledCount)
    assertEquals(5, summary.totalConducted)
    assertTrue(summary.isSafe)
    assertEquals(0, summary.canBunkCount) // 4/5 = 80%; 4/6 = 66.7% < 75%
  }

  @Test
  fun `class reminder schedules 15 minutes before class in Asia Kolkata`() {
    // Monday 2026-12-14 09:00 AM IST
    val nowCal = IstZone.calendar().apply {
      set(2026, Calendar.DECEMBER, 14, 9, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val slot = TodayClassEntity(
      id = 10L,
      subject = "DBMS",
      dayOfWeek = 1, // Monday
      startMinuteOfDay = 10 * 60, // 10:00 AM
      endMinuteOfDay = 10 * 60 + 55,
    )

    val triggerMillis = ClassReminderScheduler.computeNextTriggerMillis(
      slot = slot,
      minutesBefore = 15,
      nowMillis = nowCal.timeInMillis,
    )
    val triggerCal = IstZone.calendar(triggerMillis)
    assertEquals(14, triggerCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(9, triggerCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(45, triggerCal.get(Calendar.MINUTE))
  }
}
