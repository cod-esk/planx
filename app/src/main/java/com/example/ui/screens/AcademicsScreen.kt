package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.time.RepeatDaysMask
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.AttendanceSubjectEntity
import com.example.data.local.entity.TodayClassEntity
import com.example.domain.AttendanceSummary
import com.example.domain.MyDayAppState
import com.example.notifications.NotificationHelper
import com.example.ui.components.AddEditAttendanceSubjectSheet
import com.example.ui.components.AddEditClassSheet
import com.example.ui.components.AttendanceSheetTarget
import com.example.ui.components.ClassSheetTarget
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors
import java.util.Locale

private enum class AcademicsSubTab(val label: String) {
  TIMETABLE("Timetable"),
  ATTENDANCE("Attendance"),
}

private sealed interface AcademicDeleteTarget {
  data class ClassSlot(val slot: TodayClassEntity) : AcademicDeleteTarget
  data class Subject(val subject: AttendanceSubjectEntity) : AcademicDeleteTarget
}

@Composable
fun AcademicsScreen(
  appState: MyDayAppState,
  onSaveClassSlot: (Long?, String, String, String, Int, Int, Int, Boolean) -> Unit,
  onDeleteClassSlot: (Long) -> Unit,
  onSaveAttendanceSubject: (Long?, String, Int, Int, Int, Int) -> Unit,
  onDeleteAttendanceSubject: (Long) -> Unit,
  onLogAttendance: (Long, AttendanceStatus) -> Unit,
  onUndoAttendance: (Long) -> Unit,
  onOpenBatteryHelp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extended = LocalMyDayColors.current
  var activeSubTab by remember { mutableStateOf(AcademicsSubTab.TIMETABLE) }
  var selectedDayOfWeek by remember(appState.today.dayOfWeek) {
    mutableIntStateOf(appState.today.dayOfWeek)
  }

  var classSheetTarget by remember { mutableStateOf<ClassSheetTarget?>(null) }
  var attendanceSheetTarget by remember { mutableStateOf<AttendanceSheetTarget?>(null) }
  var pendingDelete by remember { mutableStateOf<AcademicDeleteTarget?>(null) }

  var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
  val notifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotifPerm = granted
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          if (activeSubTab == AcademicsSubTab.TIMETABLE) {
            classSheetTarget = ClassSheetTarget.NewClass(selectedDayOfWeek)
          } else {
            attendanceSheetTarget = AttendanceSheetTarget.NewSubject
          }
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(2.dp, 4.dp),
        modifier = Modifier.testTag("academics_add_fab"),
      ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = "Add class or subject")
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
          .widthIn(max = 600.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Text(
              text = "Academics",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${appState.profile.branch} · Sem ${appState.profile.semester}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        item {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AcademicsSubTab.entries.forEachIndexed { idx, tab ->
              SegmentedButton(
                selected = activeSubTab == tab,
                onClick = { activeSubTab = tab },
                shape = SegmentedButtonDefaults.itemShape(
                  index = idx,
                  count = AcademicsSubTab.entries.size,
                ),
                modifier = Modifier.testTag("academics_tab_${tab.name.lowercase()}"),
              ) {
                Text(tab.label)
              }
            }
          }
        }

        if (activeSubTab == AcademicsSubTab.TIMETABLE) {
          // Reminder status + Permission prompt bar
          item {
            val canExact = NotificationHelper.canScheduleExactAlarms(context)
            val needsAction = !hasNotifPerm || !canExact
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(0.75.dp, extended.cardBorder),
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  when {
                    !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                      notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    !canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                      runCatching {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                      }
                    }
                    else -> onOpenBatteryHelp()
                  }
                },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsActive,
                  contentDescription = "Reminder status",
                  tint = if (needsAction) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  val title = when {
                    !appState.profile.classRemindersEnabled -> "Class alerts band hain"
                    else -> "Alert: ${appState.profile.classReminderMinutesBefore} min pehle"
                  }
                  val sub = when {
                    !hasNotifPerm -> "Notification permission allow karo (tap here)"
                    !canExact -> "Exact alarm permission enable karo (tap here)"
                    else -> "Battery optimization & reliability tips dekho"
                  }
                  Text(title, style = MaterialTheme.typography.titleSmall)
                  Text(
                    sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (needsAction) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          // Day of week selector Mon..Sun
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items((1..7).toList()) { dayNum ->
                val selected = selectedDayOfWeek == dayNum
                val countForDay = appState.allTimetableClasses.count { it.dayOfWeek == dayNum }
                val label = RepeatDaysMask.DAY_SHORT_NAMES[dayNum - 1]
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                  border = if (selected) null else BorderStroke(0.75.dp, extended.cardBorder),
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { selectedDayOfWeek = dayNum }
                    .testTag("timetable_day_$dayNum"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                    if (countForDay > 0) {
                      Text(
                        text = "$countForDay",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (selected) {
                          MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                      )
                    }
                  }
                }
              }
            }
          }

          val classesForDay = appState.allTimetableClasses
            .filter { it.dayOfWeek == selectedDayOfWeek }
            .sortedBy { it.startMinuteOfDay }

          if (classesForDay.isEmpty()) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth().testTag("timetable_empty_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, extended.cardBorder),
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "${RepeatDaysMask.DAY_SHORT_NAMES[selectedDayOfWeek - 1]} ko koi class nahi",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "Apna BEU weekly timetable add karo — class se pehle alert aur Today countdown automatic chalega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  OutlinedButton(
                    onClick = { classSheetTarget = ClassSheetTarget.NewClass(selectedDayOfWeek) },
                  ) {
                    Text("+ Class Add Karo")
                  }
                }
              }
            }
          } else {
            item {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extended.cardBorder),
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  classesForDay.forEachIndexed { idx, slot ->
                    TimetableSlotRow(
                      slot = slot,
                      onEdit = { classSheetTarget = ClassSheetTarget.EditClass(slot) },
                      onDelete = { pendingDelete = AcademicDeleteTarget.ClassSlot(slot) },
                    )
                    if (idx < classesForDay.lastIndex) {
                      HorizontalDivider(
                        thickness = 0.5.dp,
                        color = extended.cardBorder,
                      )
                    }
                  }
                }
              }
            }
          }
        } else {
          // ATTENDANCE TAB
          item {
            val totalPresent = appState.attendanceSummaries.sumOf { it.presentCount }
            val totalConducted = appState.attendanceSummaries.sumOf { it.totalConducted }
            val overallPct = if (totalConducted == 0) 100f else (totalPresent * 100f) / totalConducted
            Card(
              modifier = Modifier.fillMaxWidth().testTag("attendance_overview_card"),
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(0.75.dp, extended.cardBorder),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Overall Attendance", style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = if (totalConducted == 0) {
                      "Abhi tak koi class mark nahi"
                    } else {
                      "$totalPresent / $totalConducted classes attended"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = if (totalConducted == 0) "—" else String.format(Locale.US, "%.1f%%", overallPct),
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = when {
                    totalConducted == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                    overallPct >= 75f -> extended.success
                    else -> MaterialTheme.colorScheme.error
                  },
                )
              }
            }
          }

          if (appState.attendanceSummaries.isEmpty()) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth().testTag("attendance_empty_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, extended.cardBorder),
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Koi subject add nahi hai",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "Subjects add karo aur 75% target ke saath bunk/attend calculation dekho.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedButton(
                    onClick = { attendanceSheetTarget = AttendanceSheetTarget.NewSubject },
                  ) {
                    Text("+ Subject Add Karo")
                  }
                }
              }
            }
          } else {
            items(appState.attendanceSummaries, key = { it.subject.id }) { summary ->
              AttendanceSubjectCard(
                summary = summary,
                onMark = { status -> onLogAttendance(summary.subject.id, status) },
                onUndo = { onUndoAttendance(summary.subject.id) },
                onEdit = { attendanceSheetTarget = AttendanceSheetTarget.EditSubject(summary.subject) },
                onDelete = { pendingDelete = AcademicDeleteTarget.Subject(summary.subject) },
              )
            }
          }
        }

        item {
          Text(
            text = "Syllabus, PYQ PDFs, SGPA/CGPA, GATE aur BEU Links Phase 5 mein unlock honge.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
          )
        }
      }
    }
  }

  classSheetTarget?.let { target ->
    AddEditClassSheet(
      target = target,
      onDismiss = { classSheetTarget = null },
      onSave = { id, subject, teacher, room, day, start, end, alsoAdd ->
        onSaveClassSlot(id, subject, teacher, room, day, start, end, alsoAdd)
        classSheetTarget = null
      },
    )
  }

  attendanceSheetTarget?.let { target ->
    AddEditAttendanceSubjectSheet(
      target = target,
      onDismiss = { attendanceSheetTarget = null },
      onSave = { id, name, targetPct, p, a, c ->
        onSaveAttendanceSubject(id, name, targetPct, p, a, c)
        attendanceSheetTarget = null
      },
    )
  }

  pendingDelete?.let { target ->
    val title = when (target) {
      is AcademicDeleteTarget.ClassSlot -> target.slot.subject
      is AcademicDeleteTarget.Subject -> target.subject.subjectName
    }
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("Delete Karna Hai?") },
      text = { Text("\"$title\" delete ho jayega.") },
      confirmButton = {
        Button(
          onClick = {
            when (target) {
              is AcademicDeleteTarget.ClassSlot -> onDeleteClassSlot(target.slot.id)
              is AcademicDeleteTarget.Subject -> onDeleteAttendanceSubject(target.subject.id)
            }
            pendingDelete = null
          },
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
private fun TimetableSlotRow(
  slot: TodayClassEntity,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val startStr = formatTime12Hr(slot.startMinuteOfDay / 60, slot.startMinuteOfDay % 60)
  val endStr = formatTime12Hr(slot.endMinuteOfDay / 60, slot.endMinuteOfDay % 60)
  val meta = listOfNotNull(
    slot.room.takeIf { it.isNotBlank() }?.let { "Room $it" },
    slot.teacher.takeIf { it.isNotBlank() },
  ).joinToString(" · ")

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
      .testTag("timetable_slot_${slot.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.width(74.dp)) {
      Text(
        text = startStr,
        style = MaterialTheme.typography.labelMedium.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = endStr,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = slot.subject,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (meta.isNotBlank()) {
        Text(
          text = meta,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_class_${slot.id}")) {
      Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit class", modifier = Modifier.size(18.dp))
    }
    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_class_${slot.id}")) {
      Icon(
        imageVector = Icons.Filled.DeleteOutline,
        contentDescription = "Delete class",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun AttendanceSubjectCard(
  summary: AttendanceSummary,
  onMark: (AttendanceStatus) -> Unit,
  onUndo: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  val pctColor = when {
    summary.totalConducted == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
    summary.isSafe -> extended.success
    else -> MaterialTheme.colorScheme.error
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("attendance_card_${summary.subject.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = summary.subject.subjectName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${summary.presentCount}P · ${summary.absentCount}A · ${summary.cancelledCount}C  (Target ${summary.subject.targetPercent}%)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = if (summary.totalConducted == 0) "—" else String.format(Locale.US, "%.1f%%", summary.percentage),
          style = MaterialTheme.typography.titleLarge.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = pctColor,
        )
      }

      LinearProgressIndicator(
        progress = {
          if (summary.totalConducted == 0) 0f else (summary.percentage / 100f).coerceIn(0f, 1f)
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(4.dp)
          .clip(RoundedCornerShape(2.dp)),
        color = pctColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )

      Text(
        text = summary.adviceText,
        style = MaterialTheme.typography.labelLarge,
        color = pctColor,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { onMark(AttendanceStatus.PRESENT) },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
          modifier = Modifier.height(40.dp).testTag("mark_present_${summary.subject.id}"),
        ) {
          Text("+ Present")
        }
        OutlinedButton(
          onClick = { onMark(AttendanceStatus.ABSENT) },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
          modifier = Modifier.height(40.dp).testTag("mark_absent_${summary.subject.id}"),
        ) {
          Text("+ Absent")
        }
        OutlinedButton(
          onClick = { onMark(AttendanceStatus.CANCELLED) },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          modifier = Modifier.height(40.dp).testTag("mark_cancelled_${summary.subject.id}"),
        ) {
          Text("Cancel")
        }
        Spacer(modifier = Modifier.weight(1f))
        if (summary.recentLogs.isNotEmpty()) {
          TextButton(onClick = onUndo) {
            Text("Undo")
          }
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
          Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit subject", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete subject",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
