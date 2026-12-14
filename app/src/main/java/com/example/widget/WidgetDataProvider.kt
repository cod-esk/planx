package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.core.time.IstClock
import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.core.time.SystemIstClock
import com.example.core.time.formatTime12Hr
import com.example.data.local.MyDayDatabase
import com.example.data.local.entity.TodayClassEntity
import com.example.domain.MyDayRepository
import com.example.domain.StreakEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WidgetItemType {
  HABIT,
  TODO,
  CLASS,
}

data class WidgetPendingItem(
  val id: Long,
  val type: WidgetItemType,
  val title: String,
  val meta: String,
)

data class WidgetSnapshot(
  val today: IstDate,
  val currentMinuteOfDay: Int,
  val streakSummary: StreakEngine.LiveStreakSummary,
  val pendingItems: List<WidgetPendingItem>,
  val nextClasses: List<TodayClassEntity>,
)

object WidgetDataProvider {

  suspend fun loadSnapshot(
    context: Context,
    clock: IstClock = SystemIstClock,
  ): WidgetSnapshot = withContext(Dispatchers.IO) {
    val dao = MyDayDatabase.getInstance(context).myDayDao()
    val repository = MyDayRepository(dao = dao, clock = clock)
    repository.syncWithCurrentDate()

    val today = clock.today()
    val todayIso = today.toIsoString()
    val currentMin = clock.currentMinuteOfDay()

    val meta = dao.getStreakMetaOnce() ?: com.example.data.local.entity.StreakMetaEntity()
    val habits = dao.getActiveHabitsOnce()
    val todayCompletedHabitIds = dao.getCompletionsForDate(todayIso).map { it.habitId }.toSet()
    val todayTodos = dao.getTodosForDate(todayIso)

    val summary = StreakEngine.computeLiveSummary(
      meta = meta,
      today = today,
      habits = habits,
      todayCompletedHabitIds = todayCompletedHabitIds,
      todayTodos = todayTodos,
    )

    val pendingHabits = habits
      .filter {
        RepeatDaysMask.contains(it.repeatDaysMask, today.dayOfWeek) &&
          it.id !in todayCompletedHabitIds
      }
      .map { habit ->
        val time = if (habit.reminderHour != null && habit.reminderMinute != null) {
          formatTime12Hr(habit.reminderHour, habit.reminderMinute)
        } else {
          habit.category.displayLabel
        }
        WidgetPendingItem(
          id = habit.id,
          type = WidgetItemType.HABIT,
          title = habit.title,
          meta = time,
        )
      }

    val pendingTodos = todayTodos
      .filter { !it.isCompleted }
      .map { todo ->
        val time = if (todo.reminderHour != null && todo.reminderMinute != null) {
          formatTime12Hr(todo.reminderHour, todo.reminderMinute)
        } else {
          "To-Do"
        }
        WidgetPendingItem(
          id = todo.id,
          type = WidgetItemType.TODO,
          title = todo.title,
          meta = time,
        )
      }

    val allClassesToday = dao.getClassesForDayOnce(today.dayOfWeek)
    val next3Classes = allClassesToday
      .filter { it.endMinuteOfDay > currentMin }
      .take(3)

    WidgetSnapshot(
      today = today,
      currentMinuteOfDay = currentMin,
      streakSummary = summary,
      pendingItems = pendingHabits + pendingTodos,
      nextClasses = next3Classes,
    )
  }

  suspend fun toggleItemFromWidget(
    context: Context,
    typeName: String,
    itemId: Long,
  ) = withContext(Dispatchers.IO) {
    val dao = MyDayDatabase.getInstance(context).myDayDao()
    val repository = MyDayRepository(dao = dao)
    repository.syncWithCurrentDate()

    when (runCatching { WidgetItemType.valueOf(typeName) }.getOrNull()) {
      WidgetItemType.HABIT -> repository.toggleHabitForToday(itemId)
      WidgetItemType.TODO -> repository.toggleTodo(itemId)
      WidgetItemType.CLASS -> repository.toggleClassForToday(itemId)
      null -> Unit
    }

    WidgetUpdater.updateAllWidgets(context)
  }
}

object WidgetUpdater {
  suspend fun updateAllWidgets(context: Context) {
    val appContext = context.applicationContext
    runCatching { SmallStreakWidget().updateAll(appContext) }
    runCatching { MediumTodayWidget().updateAll(appContext) }
    runCatching { ScheduleWidget().updateAll(appContext) }
  }
}
