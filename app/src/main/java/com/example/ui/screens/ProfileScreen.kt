package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.MyDayAppState
import com.example.domain.StreakEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors
import com.example.ui.theme.ThemeMode

@Composable
fun ProfileScreen(
  appState: MyDayAppState,
  onUpdateProfile: (String, String, Int, ThemeMode) -> Unit,
  onUpdateThemeMode: (ThemeMode) -> Unit,
  onUpdateClassReminders: (Boolean, Int) -> Unit,
  onOpenBatteryHelp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  val profile = appState.profile
  var showEditDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "Profile",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      // Student Identity Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(0.75.dp, extended.cardBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.size(50.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Person,
                  contentDescription = "Student avatar",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = profile.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "B.Tech ${profile.branch} · Semester ${profile.semester} · BEU",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { showEditDialog = true },
              modifier = Modifier.testTag("edit_profile_button"),
            ) {
              Icon(imageVector = Icons.Filled.Edit, contentDescription = "Edit profile", modifier = Modifier.size(19.dp))
            }
          }
        }
      }

      // Notification & Reliability Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(0.75.dp, extended.cardBorder),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Class Reminders", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = if (profile.classRemindersEnabled) {
                    "Class se ${profile.classReminderMinutesBefore} min pehle alert"
                  } else {
                    "Alerts band hain"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = profile.classRemindersEnabled,
                onCheckedChange = { enabled ->
                  onUpdateClassReminders(enabled, profile.classReminderMinutesBefore)
                },
                modifier = Modifier.testTag("class_reminders_switch"),
              )
            }

            if (profile.classRemindersEnabled) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { mins ->
                  FilterChip(
                    selected = profile.classReminderMinutesBefore == mins,
                    onClick = { onUpdateClassReminders(true, mins) },
                    label = { Text("${mins}m") },
                    modifier = Modifier.testTag("reminder_lead_$mins"),
                  )
                }
              }
            }

            HorizontalDivider(thickness = 0.5.dp, color = extended.cardBorder)

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenBatteryHelp)
                .padding(vertical = 4.dp)
                .testTag("open_battery_help_row"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Battery & Alarm Reliability", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Notifications, exact alarms aur battery settings",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open battery help",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Theme Switcher Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(0.75.dp, extended.cardBorder),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "App Theme",
              style = MaterialTheme.typography.titleMedium,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              ThemeMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                  selected = profile.themeMode == mode,
                  onClick = { onUpdateThemeMode(mode) },
                  shape = SegmentedButtonDefaults.itemShape(
                    index = idx,
                    count = ThemeMode.entries.size,
                  ),
                  modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                ) {
                  Text(mode.label)
                }
              }
            }
          }
        }
      }

      // Streak Summary Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(0.75.dp, extended.cardBorder),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = extended.flame,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Streak Stats",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            ProfileStatRow("Current Streak", "${appState.streakSummary.currentStreak} din")
            ProfileStatRow("Best Streak", "${appState.streakSummary.bestStreak} din")
            ProfileStatRow(
              "Active Shields",
              "${appState.streakSummary.shieldsAvailable} / ${StreakEngine.MAX_SHIELDS}",
            )
            ProfileStatRow("Total Habits", "${appState.allHabits.size}")
            ProfileStatRow(
              "Badges Unlocked",
              "${appState.streakSummary.unlockedMilestones.size} / ${StreakEngine.MILESTONES.size}",
            )
          }
        }
      }

      // Upcoming Phase 5 Note
      item {
        Text(
          text = "Offline-first Room storage. File Backup & Restore Phase 5 mein add hoga.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
    }
  }

  if (showEditDialog) {
    EditProfileDialog(
      initialName = profile.name,
      initialBranch = profile.branch,
      initialSemester = profile.semester,
      onDismiss = { showEditDialog = false },
      onSave = { name, branch, sem ->
        onUpdateProfile(name, branch, sem, profile.themeMode)
        showEditDialog = false
      },
    )
  }
}

@Composable
private fun ProfileStatRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
      ),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
  initialName: String,
  initialBranch: String,
  initialSemester: Int,
  onDismiss: () -> Unit,
  onSave: (String, String, Int) -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  var branch by remember { mutableStateOf(initialBranch) }
  var semester by remember { mutableIntStateOf(initialSemester) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Profile Edit Karo") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Tumhara Naam") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
        )
        OutlinedTextField(
          value = branch,
          onValueChange = { branch = it },
          label = { Text("Branch (CSE, ECE, ME, CE, EE...)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_branch_input"),
        )
        Text(
          text = "Semester",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          (1..8).forEach { sem ->
            FilterChip(
              selected = semester == sem,
              onClick = { semester = sem },
              label = { Text("Sem $sem") },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, branch, semester) },
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
