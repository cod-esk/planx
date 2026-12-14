package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.TodoTaskEntity
import com.example.domain.HabitWithStats
import com.example.domain.MyDayAppState
import com.example.domain.StreakEngine
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors

private enum class HabitsFilter(val label: String) {
  ALL("Sab"),
  HABITS("Habits"),
  TODOS("To-Dos"),
}

private sealed interface DeleteTarget {
  data class Habit(val habit: HabitEntity) : DeleteTarget
  data class Todo(val todo: TodoTaskEntity) : DeleteTarget
}

@Composable
fun HabitsScreen(
  appState: MyDayAppState,
  onAddNewClick: () -> Unit,
  onEditHabit: (HabitEntity) -> Unit,
  onDeleteHabit: (Long) -> Unit,
  onEditTodo: (TodoTaskEntity) -> Unit,
  onDeleteTodo: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  var filter by remember { mutableStateOf(HabitsFilter.ALL) }
  var pendingDelete by remember { mutableStateOf<DeleteTarget?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddNewClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("habits_add_fab"),
      ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = "Add habit or task")
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 620.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Screen Header
        item {
          Column {
            Text(
              text = "Habits & Streak",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Roz 12:00 AM IST pe day reset • Har 7 streak din pe +1 Shield (max 2)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Top 3 Stat Cards
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StreakStatTile(
              title = "Current",
              value = "${appState.streakSummary.currentStreak}d",
              icon = Icons.Filled.LocalFireDepartment,
              accent = extended.flame,
              bgColor = extended.flameContainer,
              modifier = Modifier.weight(1f),
            )
            StreakStatTile(
              title = "Best Streak",
              value = "${appState.streakSummary.bestStreak}d",
              icon = Icons.Filled.EmojiEvents,
              accent = extended.gold,
              bgColor = extended.goldContainer,
              modifier = Modifier.weight(1f),
            )
            StreakStatTile(
              title = "Shields",
              value = "${appState.streakSummary.shieldsAvailable}/${StreakEngine.MAX_SHIELDS}",
              icon = Icons.Filled.Shield,
              accent = extended.shield,
              bgColor = extended.shieldContainer,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Milestone Badges Row (7, 30, 100, 200, 365)
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Milestone Badges",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "${appState.streakSummary.unlockedMilestones.size}/${StreakEngine.MILESTONES.size} unlocked",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(StreakEngine.MILESTONES) { days ->
                val unlocked = days in appState.streakSummary.unlockedMilestones
                MilestoneBadgeCard(
                  days = days,
                  unlocked = unlocked,
                  progress = (appState.streakSummary.bestStreak.toFloat() / days.toFloat()).coerceIn(0f, 1f),
                )
              }
            }
          }
        }

        // Calendar Heatmap
        item {
          CalendarHeatmapCard(
            today = appState.today,
            streakRecords = appState.streakRecords,
            todaySummary = appState.streakSummary,
          )
        }

        // Manager Header + Filter Chips
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Tumhare Habits & Tasks",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              HabitsFilter.entries.forEach { option ->
                FilterChip(
                  selected = filter == option,
                  onClick = { filter = option },
                  label = { Text(option.label) },
                )
              }
            }
          }
        }

        val showHabits = filter == HabitsFilter.ALL || filter == HabitsFilter.HABITS
        val showTodos = filter == HabitsFilter.ALL || filter == HabitsFilter.TODOS

        if (showHabits && appState.allHabits.isNotEmpty()) {
          items(appState.allHabits, key = { "habit_${it.habit.id}" }) { item ->
            HabitManageCard(
              item = item,
              onEdit = { onEditHabit(item.habit) },
              onDelete = { pendingDelete = DeleteTarget.Habit(item.habit) },
            )
          }
        }

        if (showTodos && appState.allTodos.isNotEmpty()) {
          items(appState.allTodos, key = { "todo_${it.id}" }) { todo ->
            TodoManageCard(
              todo = todo,
              today = appState.today,
              onEdit = { onEditTodo(todo) },
              onDelete = { pendingDelete = DeleteTarget.Todo(todo) },
            )
          }
        }

        val isEmptyFiltered = (showHabits && appState.allHabits.isEmpty() && !showTodos) ||
          (showTodos && appState.allTodos.isEmpty() && !showHabits) ||
          (filter == HabitsFilter.ALL && appState.allHabits.isEmpty() && appState.allTodos.isEmpty())

        if (isEmptyFiltered) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, extended.cardBorder),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "Abhi kuch add nahi kiya gaya hai",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Nayi habit ya task jodne ke liye '+' button dabao.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { target ->
    val title = when (target) {
      is DeleteTarget.Habit -> target.habit.title
      is DeleteTarget.Todo -> target.todo.title
    }
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("Delete Karna Hai?") },
      text = { Text("\"$title\" permanently delete ho jayega.") },
      confirmButton = {
        Button(
          onClick = {
            when (target) {
              is DeleteTarget.Habit -> onDeleteHabit(target.habit.id)
              is DeleteTarget.Todo -> onDeleteTodo(target.todo.id)
            }
            pendingDelete = null
          },
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text("Haan, Delete Karo")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text("Nahi")
        }
      },
    )
  }
}

@Composable
private fun StreakStatTile(
  title: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  @Suppress("UNUSED_PARAMETER") bgColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, LocalMyDayColors.current.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MilestoneBadgeCard(
  days: Int,
  unlocked: Boolean,
  progress: Float,
) {
  val extended = LocalMyDayColors.current
  Card(
    modifier = Modifier
      .width(100.dp)
      .testTag("milestone_badge_$days"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      0.75.dp,
      if (unlocked) extended.gold.copy(alpha = 0.65f) else extended.cardBorder,
    ),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
        contentDescription = "$days days badge",
        tint = if (unlocked) extended.gold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = "${days}d",
        style = MaterialTheme.typography.titleSmall.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (unlocked) "Unlocked" else "${(progress * 100).toInt()}%",
        style = MaterialTheme.typography.labelSmall,
        color = if (unlocked) extended.gold else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun HabitManageCard(
  item: HabitWithStats,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  val habit = item.habit
  val timeText = if (habit.reminderHour != null && habit.reminderMinute != null) {
    formatTime12Hr(habit.reminderHour, habit.reminderMinute)
  } else {
    null
  }
  val metaLine = listOfNotNull(
    habit.category.displayLabel,
    RepeatDaysMask.formatSummary(habit.repeatDaysMask),
    timeText,
  ).joinToString(" · ")

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("habit_manage_card_${habit.id}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = habit.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = metaLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${item.streakInfo.currentStreak}d streak · Best ${item.streakInfo.bestStreak}d",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
          ),
          color = if (item.streakInfo.currentStreak > 0) extended.flame else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = onEdit,
        modifier = Modifier.testTag("edit_habit_${habit.id}"),
      ) {
        Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit habit", modifier = Modifier.size(19.dp))
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_habit_${habit.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Delete habit",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}

@Composable
private fun TodoManageCard(
  todo: TodoTaskEntity,
  today: IstDate,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  val due = IstDate.fromIsoString(todo.dueDate)
  val dueLabel = when (due) {
    today -> "Aaj"
    today.plusDays(1) -> "Kal"
    else -> due.formatReadable()
  }
  val timeText = if (todo.reminderHour != null && todo.reminderMinute != null) {
    formatTime12Hr(todo.reminderHour, todo.reminderMinute)
  } else {
    null
  }
  val metaLine = listOfNotNull(
    if (todo.isCompleted) "Done" else "To-Do",
    dueLabel,
    timeText,
  ).joinToString(" · ")

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("todo_manage_card_${todo.id}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = todo.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = metaLine,
          style = MaterialTheme.typography.bodySmall,
          color = if (todo.isCompleted) extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = onEdit,
        modifier = Modifier.testTag("edit_todo_${todo.id}"),
      ) {
        Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit task", modifier = Modifier.size(19.dp))
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_todo_${todo.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Delete task",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}
