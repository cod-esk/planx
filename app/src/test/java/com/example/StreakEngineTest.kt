package com.example

import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.data.local.entity.DayStatus
import com.example.data.local.entity.HabitCompletionEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.StreakMetaEntity
import com.example.domain.StreakEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakEngineTest {

  @Test
  fun `streak increments only when all scheduled items are completed`() {
    val start = IstDate(2026, 12, 1) // Tuesday
    val h1 = HabitEntity(id = 1L, title = "DSA", repeatDaysMask = RepeatDaysMask.ALL_DAYS, createdDate = start.toIsoString())
    val h2 = HabitEntity(id = 2L, title = "Notes", repeatDaysMask = RepeatDaysMask.ALL_DAYS, createdDate = start.toIsoString())

    val meta = StreakMetaEntity(lastSettledDate = start.minusDays(1).toIsoString())
    // Day 1: both completed -> streak = 1
    // Day 2: only 1 of 2 completed -> missed -> streak = 0
    val completions = listOf(
      HabitCompletionEntity(1L, start.toIsoString(), 1000L),
      HabitCompletionEntity(2L, start.toIsoString(), 1000L),
      HabitCompletionEntity(1L, start.plusDays(1).toIsoString(), 2000L),
    )

    val result = StreakEngine.settlePastDays(
      meta = meta,
      today = start.plusDays(2),
      habits = listOf(h1, h2),
      allCompletions = completions,
      allTodos = emptyList(),
    )

    assertEquals(2, result.newDailyRecords.size)
    assertEquals(DayStatus.COMPLETED, result.newDailyRecords[0].status)
    assertEquals(1, result.newDailyRecords[0].streakAfterDay)
    assertEquals(DayStatus.MISSED, result.newDailyRecords[1].status)
    assertEquals(0, result.newDailyRecords[1].streakAfterDay)
    assertEquals(0, result.updatedMeta.settledStreak)
    assertEquals(1, result.updatedMeta.bestStreak)
  }

  @Test
  fun `earn shield every 7 streak days max 2 and shield saves missed day`() {
    val start = IstDate(2026, 11, 1)
    val h1 = HabitEntity(id = 1L, title = "DSA", repeatDaysMask = RepeatDaysMask.ALL_DAYS, createdDate = start.toIsoString())

    // Complete 15 straight days -> should earn shields at day 7 and day 14 (max 2)
    // Skip day 16 -> 1 shield consumed, streak stays 15
    val completions = (0 until 15).map { offset ->
      HabitCompletionEntity(1L, start.plusDays(offset).toIsoString(), 1000L)
    }

    val result = StreakEngine.settlePastDays(
      meta = StreakMetaEntity(lastSettledDate = start.minusDays(1).toIsoString()),
      today = start.plusDays(16), // settles day 0..15 (16 days total)
      habits = listOf(h1),
      allCompletions = completions,
      allTodos = emptyList(),
    )

    assertEquals(15, result.updatedMeta.settledStreak)
    assertEquals(1, result.updatedMeta.settledShields) // 2 earned, 1 consumed on day 16
    assertEquals(DayStatus.SHIELDED, result.newDailyRecords.last().status)
  }

  @Test
  fun `shields cap at maximum 2 even after 21 streak days`() {
    val start = IstDate(2026, 11, 1)
    val h1 = HabitEntity(id = 1L, title = "Study", repeatDaysMask = RepeatDaysMask.ALL_DAYS, createdDate = start.toIsoString())
    val completions = (0 until 21).map { offset ->
      HabitCompletionEntity(1L, start.plusDays(offset).toIsoString(), 1000L)
    }

    val result = StreakEngine.settlePastDays(
      meta = StreakMetaEntity(lastSettledDate = start.minusDays(1).toIsoString()),
      today = start.plusDays(21),
      habits = listOf(h1),
      allCompletions = completions,
      allTodos = emptyList(),
    )

    assertEquals(21, result.updatedMeta.settledStreak)
    assertEquals(2, result.updatedMeta.settledShields)
  }

  @Test
  fun `rest days with nothing scheduled neither break nor increase streak`() {
    // 2026-12-07 is Monday
    val monday = IstDate(2026, 12, 7)
    val weekdayHabit = HabitEntity(
      id = 1L,
      title = "Weekday Study",
      repeatDaysMask = RepeatDaysMask.WEEKDAYS,
      createdDate = monday.toIsoString(),
    )

    // Complete Mon..Fri (offsets 0..4), skip Sat(5) & Sun(6) which are unscheduled
    val completions = (0..4).map { offset ->
      HabitCompletionEntity(1L, monday.plusDays(offset).toIsoString(), 1000L)
    }

    val result = StreakEngine.settlePastDays(
      meta = StreakMetaEntity(lastSettledDate = monday.minusDays(1).toIsoString()),
      today = monday.plusDays(7), // next Monday
      habits = listOf(weekdayHabit),
      allCompletions = completions,
      allTodos = emptyList(),
    )

    assertEquals(5, result.updatedMeta.settledStreak)
    assertEquals(DayStatus.REST, result.newDailyRecords[5].status)
    assertEquals(DayStatus.REST, result.newDailyRecords[6].status)
  }

  @Test
  fun `live summary triggers milestone 7 celebration and provisional shield`() {
    val today = IstDate(2026, 12, 13)
    val h1 = HabitEntity(id = 1L, title = "DSA", repeatDaysMask = RepeatDaysMask.ALL_DAYS, createdDate = today.minusDays(6).toIsoString())
    val meta = StreakMetaEntity(
      lastSettledDate = today.minusDays(1).toIsoString(),
      settledStreak = 6,
      bestStreak = 6,
      settledShields = 0,
      lastCelebratedMilestone = 0,
    )

    val beforeComplete = StreakEngine.computeLiveSummary(
      meta = meta,
      today = today,
      habits = listOf(h1),
      todayCompletedHabitIds = emptySet(),
      todayTodos = emptyList(),
    )
    assertFalse(beforeComplete.isTodayComplete)
    assertEquals(6, beforeComplete.currentStreak)
    assertEquals(0, beforeComplete.shieldsAvailable)
    assertNull(beforeComplete.pendingCelebrationMilestone)

    val afterComplete = StreakEngine.computeLiveSummary(
      meta = meta,
      today = today,
      habits = listOf(h1),
      todayCompletedHabitIds = setOf(1L),
      todayTodos = emptyList(),
    )
    assertTrue(afterComplete.isTodayComplete)
    assertEquals(7, afterComplete.currentStreak)
    assertEquals(1, afterComplete.shieldsAvailable)
    assertEquals(7, afterComplete.pendingCelebrationMilestone)
    assertTrue(7 in afterComplete.unlockedMilestones)
  }

  @Test
  fun `per habit streak skips unscheduled days cleanly`() {
    val monday = IstDate(2026, 12, 7)
    // Mon, Wed, Fri mask (bits 0, 2, 4)
    val mwfMask = (1 shl 0) or (1 shl 2) or (1 shl 4)
    val habit = HabitEntity(
      id = 1L,
      title = "Gym",
      repeatDaysMask = mwfMask,
      createdDate = monday.toIsoString(),
    )
    val completed = setOf(
      monday.toIsoString(),             // Mon
      monday.plusDays(2).toIsoString(), // Wed
      monday.plusDays(4).toIsoString(), // Fri
    )

    // Evaluate on Sunday (offset 6)
    val info = StreakEngine.computeHabitStreak(
      habit = habit,
      completedDates = completed,
      today = monday.plusDays(6),
    )

    assertEquals(3, info.currentStreak)
    assertEquals(3, info.bestStreak)
    assertFalse(info.isScheduledToday)
  }
}
