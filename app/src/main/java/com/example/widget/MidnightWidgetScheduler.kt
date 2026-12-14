package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.time.IstClock
import com.example.core.time.SystemIstClock
import com.example.data.local.MyDayDatabase
import com.example.domain.MyDayRepository
import java.util.concurrent.TimeUnit

class MidnightWidgetUpdateWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val dao = MyDayDatabase.getInstance(applicationContext).myDayDao()
    val repository = MyDayRepository(dao = dao)
    repository.syncWithCurrentDate()
    WidgetUpdater.updateAllWidgets(applicationContext)
    MidnightWidgetScheduler.scheduleMidnightAlarm(applicationContext)
    return Result.success()
  }
}

class MidnightWidgetAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val appContext = context.applicationContext
    val workRequest = OneTimeWorkRequestBuilder<MidnightWidgetUpdateWorker>().build()
    WorkManager.getInstance(appContext).enqueueUniqueWork(
      "myday_midnight_widget_sync",
      ExistingWorkPolicy.REPLACE,
      workRequest,
    )
    MidnightWidgetScheduler.scheduleMidnightAlarm(appContext)
  }
}

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED
    ) {
      val appContext = context.applicationContext
      MidnightWidgetScheduler.scheduleAll(appContext)
      val workRequest = OneTimeWorkRequestBuilder<MidnightWidgetUpdateWorker>().build()
      WorkManager.getInstance(appContext).enqueueUniqueWork(
        "myday_boot_widget_sync",
        ExistingWorkPolicy.REPLACE,
        workRequest,
      )
      com.example.notifications.ClassReminderScheduler.enqueueReschedule(appContext)
    }
  }
}

object MidnightWidgetScheduler {
  private const val MIDNIGHT_REQUEST_CODE = 2001
  private const val PERIODIC_WORK_NAME = "myday_periodic_widget_sync"

  fun scheduleAll(context: Context) {
    val appContext = context.applicationContext
    scheduleMidnightAlarm(appContext)
    schedulePeriodicFallback(appContext)
  }

  fun scheduleMidnightAlarm(
    context: Context,
    clock: IstClock = SystemIstClock,
  ) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(appContext, MidnightWidgetAlarmReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      appContext,
      MIDNIGHT_REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val triggerAtMillis = clock.nowMillis() + clock.millisUntilNextMidnightIst()
    val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }

    if (canExact) {
      alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    } else {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }
  }

  private fun schedulePeriodicFallback(context: Context) {
    val periodicRequest = PeriodicWorkRequestBuilder<MidnightWidgetUpdateWorker>(
      6,
      TimeUnit.HOURS,
    ).build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
      PERIODIC_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      periodicRequest,
    )
  }
}
