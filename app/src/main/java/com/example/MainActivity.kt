package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ai.configureAppCheck
import com.example.data.local.MyDayDatabase
import com.example.domain.MyDayRepository
import com.example.notifications.ClassReminderScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.navigation.MyDayApp
import com.example.ui.viewmodel.MyDayViewModel
import com.example.widget.MidnightWidgetScheduler
import com.example.widget.WidgetUpdater

class MainActivity : ComponentActivity() {

  private val viewModel: MyDayViewModel by viewModels {
    val appCtx = applicationContext
    val dao = MyDayDatabase.getInstance(appCtx).myDayDao()
    MyDayViewModel.Factory(
      MyDayRepository(
        dao = dao,
        onDataChanged = { WidgetUpdater.updateAllWidgets(appCtx) },
        onScheduleChanged = { ClassReminderScheduler.syncClassAlarms(appCtx) },
      ),
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
    configureAppCheck(this, intent)

    NotificationHelper.ensureChannels(applicationContext)
    MidnightWidgetScheduler.scheduleAll(applicationContext)
    ClassReminderScheduler.enqueueReschedule(applicationContext)
    handleIncomingIntent(intent)

    enableEdgeToEdge()
    setContent {
      MyDayApp(viewModel = viewModel)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    viewModel.onAppResumed()
  }

  private fun handleIncomingIntent(incoming: Intent?) {
    if (incoming == null) return
    if (incoming.action == Intent.ACTION_SEND && incoming.type?.startsWith("text/") == true) {
      val shared = incoming.getStringExtra(Intent.EXTRA_TEXT)
      if (!shared.isNullOrBlank()) {
        viewModel.handleSharedText(shared)
      }
      incoming.action = null
      return
    }
    val openTab = incoming.getStringExtra(EXTRA_OPEN_TAB)
    if (!openTab.isNullOrBlank()) {
      viewModel.requestOpenTab(openTab)
      incoming.removeExtra(EXTRA_OPEN_TAB)
    }
  }

  companion object {
    const val EXTRA_OPEN_TAB = "extra_open_tab"
  }
}
