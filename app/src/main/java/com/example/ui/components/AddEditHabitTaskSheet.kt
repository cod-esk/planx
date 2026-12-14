package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.HabitCategory
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.TodoTaskEntity

sealed interface AddEditSheetTarget {
  data class NewItem(val initialIsHabit: Boolean = true) : AddEditSheetTarget
  data class EditHabit(val habit: HabitEntity) : AddEditSheetTarget
  data class EditTodo(val todo: TodoTaskEntity) : AddEditSheetTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitTaskSheet(
  target: AddEditSheetTarget,
  today: IstDate,
  onDismiss: () -> Unit,
  onSaveHabit: (
    id: Long?,
    title: String,
    note: String,
    category: HabitCategory,
    repeatDaysMask: Int,
    reminderHour: Int?,
    reminderMinute: Int?,
  ) -> Unit,
  onSaveTodo: (
    id: Long?,
    title: String,
    note: String,
    dueDate: IstDate,
    reminderHour: Int?,
    reminderMinute: Int?,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEditing = target !is AddEditSheetTarget.NewItem

  var isHabitMode by remember(target) {
    mutableStateOf(
      when (target) {
        is AddEditSheetTarget.NewItem -> target.initialIsHabit
        is AddEditSheetTarget.EditHabit -> true
        is AddEditSheetTarget.EditTodo -> false
      },
    )
  }

  var title by remember(target) {
    mutableStateOf(
      when (target) {
        is AddEditSheetTarget.EditHabit -> target.habit.title
        is AddEditSheetTarget.EditTodo -> target.todo.title
        is AddEditSheetTarget.NewItem -> ""
      },
    )
  }

  var note by remember(target) {
    mutableStateOf(
      when (target) {
        is AddEditSheetTarget.EditHabit -> target.habit.note
        is AddEditSheetTarget.EditTodo -> target.todo.note
        is AddEditSheetTarget.NewItem -> ""
      },
    )
  }

  var category by remember(target) {
    mutableStateOf(
      when (target) {
        is AddEditSheetTarget.EditHabit -> target.habit.category
        else -> HabitCategory.STUDY
      },
    )
  }

  var repeatDaysMask by remember(target) {
    mutableIntStateOf(
      when (target) {
        is AddEditSheetTarget.EditHabit -> target.habit.repeatDaysMask
        else -> RepeatDaysMask.ALL_DAYS
      },
    )
  }

  var dueDateOffset by remember(target) {
    mutableIntStateOf(
      when (target) {
        is AddEditSheetTarget.EditTodo -> {
          val targetDate = IstDate.fromIsoString(target.todo.dueDate)
          when (targetDate) {
            today -> 0
            today.plusDays(1) -> 1
            today.plusDays(2) -> 2
            else -> 0
          }
        }
        else -> 0
      },
    )
  }

  val initialHour = when (target) {
    is AddEditSheetTarget.EditHabit -> target.habit.reminderHour
    is AddEditSheetTarget.EditTodo -> target.todo.reminderHour
    is AddEditSheetTarget.NewItem -> null
  }
  val initialMinute = when (target) {
    is AddEditSheetTarget.EditHabit -> target.habit.reminderMinute
    is AddEditSheetTarget.EditTodo -> target.todo.reminderMinute
    is AddEditSheetTarget.NewItem -> null
  }

  var reminderEnabled by remember(target) { mutableStateOf(initialHour != null) }
  var reminderHour by remember(target) { mutableIntStateOf(initialHour ?: 7) }
  var reminderMinute by remember(target) { mutableIntStateOf(initialMinute ?: 30) }
  var showTimePicker by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = when (target) {
            is AddEditSheetTarget.EditHabit -> "Habit Edit Karo"
            is AddEditSheetTarget.EditTodo -> "Task Edit Karo"
            is AddEditSheetTarget.NewItem -> if (isHabitMode) "Nayi Habit Jodo" else "Naya To-Do Jodo"
          },
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = "Close sheet")
        }
      }

      if (!isEditing) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = isHabitMode,
            onClick = { isHabitMode = true },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("mode_habit_button"),
          ) {
            Text("Habit (Repeat)")
          }
          SegmentedButton(
            selected = !isHabitMode,
            onClick = { isHabitMode = false },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("mode_todo_button"),
          ) {
            Text("To-Do (Ek Baar)")
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(if (isHabitMode) "Habit ka naam (jaise DSA Practice)" else "Task kya hai?") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("item_title_input"),
      )

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text("Note / target (optional)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("item_note_input"),
      )

      if (isHabitMode) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Category",
            style = MaterialTheme.typography.titleSmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            HabitCategory.entries.forEach { item ->
              FilterChip(
                selected = category == item,
                onClick = { category = item },
                label = { Text(item.displayLabel) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Repeat Days",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = RepeatDaysMask.formatSummary(repeatDaysMask),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            RepeatDaysMask.DAY_LABELS.forEachIndexed { idx, label ->
              val dayOfWeek = idx + 1
              val selected = RepeatDaysMask.contains(repeatDaysMask, dayOfWeek)
              Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .clickable {
                    val next = RepeatDaysMask.toggle(repeatDaysMask, dayOfWeek)
                    if (next != 0) repeatDaysMask = next
                  }
                  .testTag("repeat_day_${dayOfWeek}"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = repeatDaysMask == RepeatDaysMask.ALL_DAYS,
              onClick = { repeatDaysMask = RepeatDaysMask.ALL_DAYS },
              label = { Text("Rozana") },
            )
            FilterChip(
              selected = repeatDaysMask == RepeatDaysMask.WEEKDAYS,
              onClick = { repeatDaysMask = RepeatDaysMask.WEEKDAYS },
              label = { Text("Mon–Fri") },
            )
            FilterChip(
              selected = repeatDaysMask == RepeatDaysMask.WEEKENDS,
              onClick = { repeatDaysMask = RepeatDaysMask.WEEKENDS },
              label = { Text("Weekends") },
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Kab complete karna hai?",
            style = MaterialTheme.typography.titleSmall,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              0 to "Aaj",
              1 to "Kal",
              2 to "Parso",
            ).forEach { (offset, label) ->
              val date = today.plusDays(offset)
              FilterChip(
                selected = dueDateOffset == offset,
                onClick = { dueDateOffset = offset },
                label = { Text("$label (${date.day} ${date.monthShortName()})") },
              )
            }
          }
        }
      }

      // Reminder Time Row
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Alarm,
                contentDescription = "Reminder time",
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "Reminder Time",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = if (reminderEnabled) {
                    "Set: ${formatTime12Hr(reminderHour, reminderMinute)} IST"
                  } else {
                    "Koi reminder time set nahi"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = reminderEnabled,
              onCheckedChange = { reminderEnabled = it },
              modifier = Modifier.testTag("reminder_time_switch"),
            )
          }

          if (reminderEnabled) {
            OutlinedButton(
              onClick = { showTimePicker = true },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Time Badlo (${formatTime12Hr(reminderHour, reminderMinute)})")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = {
          val hour = if (reminderEnabled) reminderHour else null
          val min = if (reminderEnabled) reminderMinute else null
          if (isHabitMode) {
            val habitId = (target as? AddEditSheetTarget.EditHabit)?.habit?.id
            onSaveHabit(habitId, title, note, category, repeatDaysMask, hour, min)
          } else {
            val todoId = (target as? AddEditSheetTarget.EditTodo)?.todo?.id
            val due = if (target is AddEditSheetTarget.EditTodo && dueDateOffset == 0) {
              today
            } else {
              today.plusDays(dueDateOffset)
            }
            onSaveTodo(todoId, title, note, due, hour, min)
          }
        },
        enabled = title.trim().isNotEmpty(),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_item_button"),
      ) {
        Text(if (isEditing) "Changes Save Karo" else "Add Karo")
      }
    }
  }

  if (showTimePicker) {
    val pickerState = rememberTimePickerState(
      initialHour = reminderHour,
      initialMinute = reminderMinute,
      is24Hour = false,
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            reminderHour = pickerState.hour
            reminderMinute = pickerState.minute
            showTimePicker = false
          },
        ) {
          Text("Theek Hai")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) {
          Text("Cancel")
        }
      },
      title = { Text("Reminder Time Chuno (IST)") },
      text = { TimePicker(state = pickerState) },
    )
  }
}
