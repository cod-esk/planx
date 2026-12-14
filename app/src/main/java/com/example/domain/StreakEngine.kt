package com.example.domain

import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.data.local.entity.DailyStreakRecordEntity
import com.example.data.local.entity.DayStatus
import com.example.data.local.entity.HabitCompletionEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.StreakMetaEntity
import com.example.data.local.entity.TodoTaskEntity
import kotlin.math.max
import kotlin.math.min

/**
 * Pure, deterministic Matiks-inspired streak engine locked to Asia/Kolkata dates.
 */
object StreakEngine {

  val MILESTONES = listOf(7, 30, 100, 200, 365)
  const val MAX_SHIELDS = 2
  const val SHIELD_INTERVAL_DAYS = 7

  data class SettlementResult(
    val updatedMeta: StreakMetaEntity,
    val newDailyRecords: List<DailyStreakRecordEntity>,
  )

  data class LiveStreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val shieldsAvailable: Int,
    val todayScheduledCount: Int,
    val todayCompletedCount: Int,
    val isTodayComplete: Boolean,
    val isTodayRestDay: Boolean,
    val daysToNextShield: Int,
    val unlockedMilestones: Set<Int>,
    val pendingCelebrationMilestone: Int?,
  )

  data class HabitStreakInfo(
    val currentStreak: Int,
    val bestStreak: Int,
    val isScheduledToday: Boolean,
    val isCompletedToday: Boolean,
  )

  /**
   * Counts items scheduled and completed on a given historical date `d`.
   */
  fun evaluateDayCounts(
    date: IstDate,
    habits: List<HabitEntity>,
    completionsOnDate: Set<Long>,
    todosOnDate: List<TodoTaskEntity>,
  ): Pair<Int, Int> {
    val dateIso = date.toIsoString()
    val scheduledHabits = habits.filter { habit ->
      habit.createdDate <= dateIso &&
        RepeatDaysMask.contains(habit.repeatDaysMask, date.dayOfWeek)
    }
    val completedHabitsCount = scheduledHabits.count { it.id in completionsOnDate }
    val scheduledTodosCount = todosOnDate.size
    val completedTodosCount = todosOnDate.count { it.isCompleted }

    return (scheduledHabits.size + scheduledTodosCount) to (completedHabitsCount + completedTodosCount)
  }

  /**
   * Settles all unsettled past dates strictly before `today` (up to `today - 1`).
   * - Rest days (scheduled == 0): neither break nor increase streak.
   * - Completed days (scheduled > 0 && completed == scheduled): streak + 1, earn 1 shield every 7 days (max 2).
   * - Missed days (scheduled > 0 && completed < scheduled): spend 1 shield if available, else reset streak to 0.
   */
  fun settlePastDays(
    meta: StreakMetaEntity,
    today: IstDate,
    habits: List<HabitEntity>,
    allCompletions: List<HabitCompletionEntity>,
    allTodos: List<TodoTaskEntity>,
  ): SettlementResult {
    val yesterday = today.minusDays(1)
    val lastSettled = meta.lastSettledDate?.let { IstDate.fromIsoString(it) }

    if (lastSettled == null) {
      // First run: start settling from yesterday forward so pre-install days aren't marked missed.
      return SettlementResult(
        updatedMeta = meta.copy(lastSettledDate = yesterday.toIsoString()),
        newDailyRecords = emptyList(),
      )
    }

    if (lastSettled >= yesterday) {
      return SettlementResult(updatedMeta = meta, newDailyRecords = emptyList())
    }

    val completionsByDate = allCompletions.groupBy { it.date }
      .mapValues { (_, list) -> list.map { it.habitId }.toSet() }
    val todosByDate = allTodos.groupBy { it.dueDate }

    var streak = meta.settledStreak
    var bestStreak = meta.bestStreak
    var shields = meta.settledShields
    val records = mutableListOf<DailyStreakRecordEntity>()

    var cursor = lastSettled.plusDays(1)
    while (cursor <= yesterday) {
      val iso = cursor.toIsoString()
      val (scheduled, completed) = evaluateDayCounts(
        date = cursor,
        habits = habits,
        completionsOnDate = completionsByDate[iso].orEmpty(),
        todosOnDate = todosByDate[iso].orEmpty(),
      )

      val status = when {
        scheduled == 0 -> {
          DayStatus.REST
        }
        completed >= scheduled -> {
          streak += 1
          bestStreak = max(bestStreak, streak)
          if (streak > 0 && streak % SHIELD_INTERVAL_DAYS == 0 && shields < MAX_SHIELDS) {
            shields += 1
          }
          DayStatus.COMPLETED
        }
        shields > 0 -> {
          shields -= 1
          DayStatus.SHIELDED
        }
        else -> {
          streak = 0
          DayStatus.MISSED
        }
      }

      records.add(
        DailyStreakRecordEntity(
          date = iso,
          scheduledCount = scheduled,
          completedCount = completed,
          status = status,
          streakAfterDay = streak,
        ),
      )

      cursor = cursor.plusDays(1)
    }

    return SettlementResult(
      updatedMeta = meta.copy(
        lastSettledDate = yesterday.toIsoString(),
        settledStreak = streak,
        bestStreak = bestStreak,
        settledShields = shields,
      ),
      newDailyRecords = records,
    )
  }

  /**
   * Computes live streak, shield, and milestone state combining settled history + today's progress.
   */
  fun computeLiveSummary(
    meta: StreakMetaEntity,
    today: IstDate,
    habits: List<HabitEntity>,
    todayCompletedHabitIds: Set<Long>,
    todayTodos: List<TodoTaskEntity>,
  ): LiveStreakSummary {
    val (todayScheduled, todayCompleted) = evaluateDayCounts(
      date = today,
      habits = habits,
      completionsOnDate = todayCompletedHabitIds,
      todosOnDate = todayTodos,
    )

    val isTodayRestDay = todayScheduled == 0
    val isTodayComplete = todayScheduled > 0 && todayCompleted >= todayScheduled

    val currentStreak = meta.settledStreak + if (isTodayComplete) 1 else 0
    val bestStreak = max(meta.bestStreak, currentStreak)

    val earnedProvisionalShield =
      isTodayComplete && currentStreak > 0 && currentStreak % SHIELD_INTERVAL_DAYS == 0
    val shieldsAvailable = min(
      MAX_SHIELDS,
      meta.settledShields + if (earnedProvisionalShield) 1 else 0,
    )

    val remainder = currentStreak % SHIELD_INTERVAL_DAYS
    val daysToNextShield = if (currentStreak == 0 || remainder == 0) {
      SHIELD_INTERVAL_DAYS
    } else {
      SHIELD_INTERVAL_DAYS - remainder
    }

    val unlockedMilestones = MILESTONES.filter { bestStreak >= it }.toSet()
    val pendingCelebration = MILESTONES
      .filter { currentStreak >= it && it > meta.lastCelebratedMilestone }
      .maxOrNull()

    return LiveStreakSummary(
      currentStreak = currentStreak,
      bestStreak = bestStreak,
      shieldsAvailable = shieldsAvailable,
      todayScheduledCount = todayScheduled,
      todayCompletedCount = todayCompleted,
      isTodayComplete = isTodayComplete,
      isTodayRestDay = isTodayRestDay,
      daysToNextShield = daysToNextShield,
      unlockedMilestones = unlockedMilestones,
      pendingCelebrationMilestone = pendingCelebration,
    )
  }

  /**
   * Computes current and best streak for an individual habit based on its repeat days.
   */
  fun computeHabitStreak(
    habit: HabitEntity,
    completedDates: Set<String>,
    today: IstDate,
  ): HabitStreakInfo {
    val created = IstDate.fromIsoString(habit.createdDate)
    val todayIso = today.toIsoString()
    val isScheduledToday = RepeatDaysMask.contains(habit.repeatDaysMask, today.dayOfWeek)
    val isCompletedToday = todayIso in completedDates

    if (habit.repeatDaysMask == 0 || today < created) {
      return HabitStreakInfo(0, 0, isScheduledToday, isCompletedToday)
    }

    // Best streak scan forward from created..today
    var best = 0
    var running = 0
    var scan = created
    while (scan <= today) {
      if (RepeatDaysMask.contains(habit.repeatDaysMask, scan.dayOfWeek)) {
        if (scan.toIsoString() in completedDates) {
          running += 1
          best = max(best, running)
        } else if (scan < today) {
          running = 0
        }
      }
      scan = scan.plusDays(1)
    }

    // Current streak scan backward from today..created
    var current = 0
    var back = today
    while (back >= created) {
      if (RepeatDaysMask.contains(habit.repeatDaysMask, back.dayOfWeek)) {
        if (back.toIsoString() in completedDates) {
          current += 1
        } else if (back < today) {
          break
        }
      }
      back = back.minusDays(1)
    }

    return HabitStreakInfo(
      currentStreak = current,
      bestStreak = max(best, current),
      isScheduledToday = isScheduledToday,
      isCompletedToday = isCompletedToday,
    )
  }
}
