package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.notifications.NotificationHelper
import com.example.ui.theme.LocalMyDayColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryHelpScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val extended = LocalMyDayColors.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasNotif by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
  var canExact by remember { mutableStateOf(NotificationHelper.canScheduleExactAlarms(context)) }
  var ignoringBattery by remember { mutableStateOf(NotificationHelper.isIgnoringBatteryOptimizations(context)) }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotif = NotificationHelper.hasNotificationPermission(context)
        canExact = NotificationHelper.canScheduleExactAlarms(context)
        ignoringBattery = NotificationHelper.isIgnoringBatteryOptimizations(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notifLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotif = granted
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = { Text("Reliability & Battery Help") },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("battery_help_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Text(
            text = "Time pe class alerts aur midnight widget updates ke liye yeh 3 checks ready rakho:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        item {
          ReliabilityCheckCard(
            title = "Notifications Permission",
            statusText = if (hasNotif) "Allowed" else "Permission chahiye",
            isOk = hasNotif,
            actionLabel = "Allow Karo",
            onAction = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
          )
        }

        item {
          ReliabilityCheckCard(
            title = "Exact Alarms",
            statusText = if (canExact) "Enabled — exact time pe alert" else "Settings se allow karo",
            isOk = canExact,
            actionLabel = "Alarm Settings",
            onAction = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                  context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                }
              }
            },
          )
        }

        item {
          ReliabilityCheckCard(
            title = "Battery Optimization",
            statusText = if (ignoringBattery) {
              "Unrestricted — background mein band nahi hoga"
            } else {
              "Optimized — phone alarms delay kar sakta hai"
            },
            isOk = ignoringBattery,
            actionLabel = "Battery Settings",
            onAction = {
              runCatching {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
              }
            },
          )
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(0.75.dp, extended.cardBorder),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text("Phone-Specific Tips (India OEMs)", style = MaterialTheme.typography.titleMedium)
              OemTipRow(
                brand = "Xiaomi / Redmi / Poco",
                tip = "App Info -> Battery Saver -> 'No restrictions' chuno aur Autostart ON karo.",
              )
              OemTipRow(
                brand = "Realme / Oppo / OnePlus",
                tip = "App Info -> Battery Usage -> 'Allow background activity' aur 'Allow auto launch' ON karo.",
              )
              OemTipRow(
                brand = "Samsung",
                tip = "App Info -> Battery -> 'Unrestricted' select karo (Sleeping apps mein mat rakho).",
              )
              OemTipRow(
                brand = "Vivo / iQOO",
                tip = "App Info -> Battery -> 'High background power consumption' allow karo.",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReliabilityCheckCard(
  title: String,
  statusText: String,
  isOk: Boolean,
  actionLabel: String,
  onAction: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = statusText,
          style = MaterialTheme.typography.bodySmall,
          color = if (isOk) extended.success else MaterialTheme.colorScheme.primary,
        )
      }
      if (!isOk) {
        OutlinedButton(onClick = onAction) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
private fun OemTipRow(brand: String, tip: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(brand, style = MaterialTheme.typography.labelLarge)
    Text(
      tip,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
