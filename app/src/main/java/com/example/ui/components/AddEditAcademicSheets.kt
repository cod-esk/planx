package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.time.RepeatDaysMask
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.AttendanceSubjectEntity
import com.example.data.local.entity.TodayClassEntity

sealed interface ClassSheetTarget {
  data class NewClass(val initialDayOfWeek: Int) : ClassSheetTarget
  data class EditClass(val slot: TodayClassEntity) : ClassSheetTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditClassSheet(
  target: ClassSheetTarget,
  onDismiss: () -> Unit,
  onSave: (
    id: Long?,
    subject: String,
    teacher: String,
    room: String,
    dayOfWeek: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    alsoAddToAttendance: Boolean,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val editingSlot = (target as? ClassSheetTarget.EditClass)?.slot

  var subject by remember(target) { mutableStateOf(editingSlot?.subject.orEmpty()) }
  var teacher by remember(target) { mutableStateOf(editingSlot?.teacher.orEmpty()) }
  var room by remember(target) { mutableStateOf(editingSlot?.room.orEmpty()) }
  var dayOfWeek by remember(target) {
    mutableIntStateOf(
      editingSlot?.dayOfWeek ?: (target as ClassSheetTarget.NewClass).initialDayOfWeek,
    )
  }
  var startMinute by remember(target) { mutableIntStateOf(editingSlot?.startMinuteOfDay ?: (10 * 60)) }
  var endMinute by remember(target) { mutableIntStateOf(editingSlot?.endMinuteOfDay ?: (10 * 60 + 55)) }
  var addToAttendance by remember(target) { mutableStateOf(editingSlot == null) }

  var pickingStart by remember { mutableStateOf(false) }
  var pickingEnd by remember { mutableStateOf(false) }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (editingSlot == null) "Nayi Class Jodo" else "Class Edit Karo",
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = "Close")
        }
      }

      OutlinedTextField(
        value = subject,
        onValueChange = { subject = it },
        label = { Text("Subject (jaise DBMS, OS, Maths-III)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("class_subject_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = room,
          onValueChange = { room = it },
          label = { Text("Room / Lab") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("class_room_input"),
        )
        OutlinedTextField(
          value = teacher,
          onValueChange = { teacher = it },
          label = { Text("Teacher (optional)") },
          singleLine = true,
          modifier = Modifier.weight(1.3f).testTag("class_teacher_input"),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Din", style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          RepeatDaysMask.DAY_SHORT_NAMES.forEachIndexed { idx, name ->
            val dayNum = idx + 1
            FilterChip(
              selected = dayOfWeek == dayNum,
              onClick = { dayOfWeek = dayNum },
              label = { Text(name) },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { pickingStart = true },
          modifier = Modifier.weight(1f).testTag("class_start_time_btn"),
        ) {
          Text("Start: ${formatTime12Hr(startMinute / 60, startMinute % 60)}")
        }
        OutlinedButton(
          onClick = { pickingEnd = true },
          modifier = Modifier.weight(1f).testTag("class_end_time_btn"),
        ) {
          Text("End: ${formatTime12Hr(endMinute / 60, endMinute % 60)}")
        }
      }

      if (editingSlot == null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = addToAttendance,
            onCheckedChange = { addToAttendance = it },
          )
          Text(
            text = "Attendance tracker mein bhi add karo",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Button(
        onClick = {
          onSave(
            editingSlot?.id,
            subject,
            teacher,
            room,
            dayOfWeek,
            startMinute,
            endMinute.coerceAtLeast(startMinute + 15),
            addToAttendance,
          )
        },
        enabled = subject.trim().isNotEmpty(),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("save_class_button"),
      ) {
        Text(if (editingSlot == null) "Class Save Karo" else "Changes Save Karo")
      }
    }
  }

  if (pickingStart || pickingEnd) {
    val initialMin = if (pickingStart) startMinute else endMinute
    val pickerState = rememberTimePickerState(
      initialHour = initialMin / 60,
      initialMinute = initialMin % 60,
      is24Hour = false,
    )
    AlertDialog(
      onDismissRequest = {
        pickingStart = false
        pickingEnd = false
      },
      title = { Text(if (pickingStart) "Start Time" else "End Time") },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            val mins = pickerState.hour * 60 + pickerState.minute
            if (pickingStart) {
              startMinute = mins
              if (endMinute <= startMinute) {
                endMinute = (startMinute + 55).coerceAtMost(23 * 60 + 55)
              }
            } else {
              endMinute = mins.coerceAtLeast(startMinute + 15)
            }
            pickingStart = false
            pickingEnd = false
          },
        ) {
          Text("Theek Hai")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            pickingStart = false
            pickingEnd = false
          },
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

sealed interface AttendanceSheetTarget {
  data object NewSubject : AttendanceSheetTarget
  data class EditSubject(val subject: AttendanceSubjectEntity) : AttendanceSheetTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAttendanceSubjectSheet(
  target: AttendanceSheetTarget,
  onDismiss: () -> Unit,
  onSave: (
    id: Long?,
    subjectName: String,
    targetPercent: Int,
    initialPresent: Int,
    initialAbsent: Int,
    initialCancelled: Int,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val editing = (target as? AttendanceSheetTarget.EditSubject)?.subject

  var subjectName by remember(target) { mutableStateOf(editing?.subjectName.orEmpty()) }
  var targetPercentText by remember(target) { mutableStateOf((editing?.targetPercent ?: 75).toString()) }
  var initialPresentText by remember(target) { mutableStateOf((editing?.initialPresent ?: 0).toString()) }
  var initialAbsentText by remember(target) { mutableStateOf((editing?.initialAbsent ?: 0).toString()) }
  var initialCancelledText by remember(target) { mutableStateOf((editing?.initialCancelled ?: 0).toString()) }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (editing == null) "Subject Add Karo" else "Subject Edit Karo",
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = "Close")
        }
      }

      OutlinedTextField(
        value = subjectName,
        onValueChange = { subjectName = it },
        label = { Text("Subject Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("attendance_subject_input"),
      )

      OutlinedTextField(
        value = targetPercentText,
        onValueChange = { targetPercentText = it.filter { ch -> ch.isDigit() }.take(2) },
        label = { Text("Target % (BEU standard: 75)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("attendance_target_input"),
      )

      Text(
        text = "Pehle se hui classes (optional baseline)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = initialPresentText,
          onValueChange = { initialPresentText = it.filter { ch -> ch.isDigit() }.take(3) },
          label = { Text("Present") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = initialAbsentText,
          onValueChange = { initialAbsentText = it.filter { ch -> ch.isDigit() }.take(3) },
          label = { Text("Absent") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = initialCancelledText,
          onValueChange = { initialCancelledText = it.filter { ch -> ch.isDigit() }.take(3) },
          label = { Text("Cancel") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = {
          onSave(
            editing?.id,
            subjectName,
            targetPercentText.toIntOrNull() ?: 75,
            initialPresentText.toIntOrNull() ?: 0,
            initialAbsentText.toIntOrNull() ?: 0,
            initialCancelledText.toIntOrNull() ?: 0,
          )
        },
        enabled = subjectName.trim().isNotEmpty(),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("save_attendance_subject_button"),
      ) {
        Text(if (editing == null) "Subject Add Karo" else "Changes Save Karo")
      }
    }
  }
}
