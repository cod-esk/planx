package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import android.content.ComponentName
import android.provider.Settings
import com.example.core.time.IstDate
import com.example.core.time.IstZone
import com.example.core.time.formatTime12Hr
import com.example.data.local.MyDayDatabase
import com.example.data.local.entity.InboxEventType
import com.example.data.local.entity.InboxItemEntity
import com.example.data.local.entity.TodayClassEntity
import com.example.data.local.entity.UserProfileEntity
import java.util.Calendar

object NotificationHelper {
  const val CHANNEL_CLASS_REMINDERS = "myday_class_reminders"
  const val CHANNEL_INBOX_DETECTIONS = "myday_inbox_detections"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val classChannel = NotificationChannel(
        CHANNEL_CLASS_REMINDERS,
        "Class Reminders",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "BEU timetable class shuru hone se pehle alert"
      }
      val inboxChannel = NotificationChannel(
        CHANNEL_INBOX_DETECTIONS,
        "WhatsApp Inbox Alerts",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Watched WhatsApp groups se detect hui nayi class aur notice alerts"
      }
      manager.createNotificationChannels(listOf(classChannel, inboxChannel))
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun isNotificationListenerEnabled(context: Context): Boolean {
    val enabled = Settings.Secure.getString(
      context.contentResolver,
      "enabled_notification_listeners",
    ).orEmpty()
    val flatName = ComponentName(
      context.packageName,
      "com.example.inbox.WhatsAppNotificationListenerService",
    ).flattenToString()
    return enabled.split(":").any {
      it.equals(flatName, ignoreCase = true) ||
        it.contains("WhatsAppNotificationListenerService", ignoreCase = true)
    }
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return pm.isIgnoringBatteryOptimizations(context.packageName)
  }

  fun showClassReminder(
    context: Context,
    classId: Long,
    subject: String,
    teacher: String,
    room: String,
    startMinuteOfDay: Int,
    minutesBefore: Int,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      classId.toInt(),
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val startTime = formatTime12Hr(startMinuteOfDay / 60, startMinuteOfDay % 60)
    val detailText = listOfNotNull(
      startTime,
      room.takeIf { it.isNotBlank() }?.let { "Room $it" },
      teacher.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    val title = if (minutesBefore <= 1) {
      "Class shuru hone wali hai: $subject"
    } else {
      "Agli class: $subject ($minutesBefore min mein)"
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_CLASS_REMINDERS)
      .setSmallIcon(R.drawable.ic_widget_school)
      .setContentTitle(title)
      .setContentText(detailText)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(
      30_000 + (classId.toInt() and 0x7FFF),
      notification,
    )
  }

  fun showInboxDetectionNotification(
    context: Context,
    item: InboxItemEntity,
    today: IstDate,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(MainActivity.EXTRA_OPEN_TAB, "inbox")
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      40_000 + (item.id.toInt() and 0x7FFF),
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val dateLabel = when (item.dateIso) {
      today.toIsoString() -> "aaj"
      today.plusDays(1).toIsoString() -> "kal"
      else -> runCatching { IstDate.fromIsoString(item.dateIso).formatReadable() }.getOrDefault(item.dateIso)
    }
    val timeLabel = formatTime12Hr(item.startMinuteOfDay / 60, item.startMinuteOfDay % 60)
    val prefix = when (item.detectedType) {
      InboxEventType.CLASS -> "Naya class"
      InboxEventType.CANCEL -> "Class cancel"
      InboxEventType.RESCHEDULE -> "Class shifted"
      InboxEventType.EVENT -> "Naya event"
    }
    val headline = listOfNotNull(
      "$prefix: ${item.subject}",
      "$dateLabel $timeLabel",
      item.venue.takeIf { it.isNotBlank() },
    ).joinToString(", ")

    val notification = NotificationCompat.Builder(context, CHANNEL_INBOX_DETECTIONS)
      .setSmallIcon(R.drawable.ic_widget_school)
      .setContentTitle(headline)
      .setContentText("${item.sourceGroup}: ${item.originalMessage}")
      .setStyle(NotificationCompat.BigTextStyle().bigText("${item.sourceGroup}: ${item.originalMessage}"))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(
      40_000 + (item.id.toInt() and 0x7FFF),
      notification,
    )
  }
}

class ClassReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent == null) return
    val classId = intent.getLongExtra(EXTRA_CLASS_ID, -1L)
    val subject = intent.getStringExtra(EXTRA_SUBJECT) ?: return
    val teacher = intent.getStringExtra(EXTRA_TEACHER).orEmpty()
    val room = intent.getStringExtra(EXTRA_ROOM).orEmpty()
    val startMin = intent.getIntExtra(EXTRA_START_MIN, 0)
    val minsBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 15)

    NotificationHelper.showClassReminder(
      context = context.applicationContext,
      classId = classId,
      subject = subject,
      teacher = teacher,
      room = room,
      startMinuteOfDay = startMin,
      minutesBefore = minsBefore,
    )

    // Schedule next week's occurrence
    ClassReminderScheduler.enqueueReschedule(context.applicationContext)
  }

  companion object {
    const val EXTRA_CLASS_ID = "extra_class_id"
    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_TEACHER = "extra_teacher"
    const val EXTRA_ROOM = "extra_room"
    const val EXTRA_START_MIN = "extra_start_min"
    const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
  }
}

class RescheduleClassAlarmsWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    ClassReminderScheduler.syncClassAlarms(applicationContext)
    return Result.success()
  }
}

object ClassReminderScheduler {
  private const val PREFS_NAME = "myday_class_alarms"
  private const val KEY_ACTIVE_IDS = "active_alarm_ids"
  private const val BASE_REQUEST_CODE = 50_000

  fun enqueueReschedule(context: Context) {
    val req = OneTimeWorkRequestBuilder<RescheduleClassAlarmsWorker>().build()
    WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
      "myday_reschedule_class_alarms",
      ExistingWorkPolicy.REPLACE,
      req,
    )
  }

  suspend fun syncClassAlarms(context: Context, nowMillis: Long = System.currentTimeMillis()) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val dao = MyDayDatabase.getInstance(appContext).myDayDao()
    val profile = dao.getUserProfileOnce() ?: UserProfileEntity()
    val slots = dao.getAllClassesOnce()

    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val oldIds = prefs.getStringSet(KEY_ACTIVE_IDS, emptySet()).orEmpty()
      .mapNotNull { it.toLongOrNull() }

    // Cancel all previously registered alarms first
    oldIds.forEach { oldId ->
      val pi = buildPendingIntent(appContext, oldId, null, 15, PendingIntent.FLAG_NO_CREATE)
      if (pi != null) {
        alarmManager.cancel(pi)
        pi.cancel()
      }
    }

    if (!profile.classRemindersEnabled || slots.isEmpty()) {
      prefs.edit().putStringSet(KEY_ACTIVE_IDS, emptySet()).apply()
      return
    }

    val minsBefore = profile.classReminderMinutesBefore.coerceIn(5, 60)
    val canExact = NotificationHelper.canScheduleExactAlarms(appContext)
    val scheduledIds = mutableSetOf<String>()

    slots.forEach { slot ->
      val triggerAt = computeNextTriggerMillis(slot, minsBefore, nowMillis)
      val pi = buildPendingIntent(
        context = appContext,
        classId = slot.id,
        slot = slot,
        minutesBefore = minsBefore,
        extraFlags = PendingIntent.FLAG_UPDATE_CURRENT,
      ) ?: return@forEach

      if (canExact) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
      } else {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
      }
      scheduledIds.add(slot.id.toString())
    }

    prefs.edit().putStringSet(KEY_ACTIVE_IDS, scheduledIds).apply()
  }

  fun computeNextTriggerMillis(
    slot: TodayClassEntity,
    minutesBefore: Int,
    nowMillis: Long,
  ): Long {
    val cal = IstZone.calendar(nowMillis)
    val targetCalendarDay = when (slot.dayOfWeek) {
      1 -> Calendar.MONDAY
      2 -> Calendar.TUESDAY
      3 -> Calendar.WEDNESDAY
      4 -> Calendar.THURSDAY
      5 -> Calendar.FRIDAY
      6 -> Calendar.SATURDAY
      7 -> Calendar.SUNDAY
      else -> Calendar.MONDAY
    }

    val currentCalDay = cal.get(Calendar.DAY_OF_WEEK)
    val daysDiff = (targetCalendarDay - currentCalDay + 7) % 7
    cal.add(Calendar.DAY_OF_MONTH, daysDiff)
    cal.set(Calendar.HOUR_OF_DAY, slot.startMinuteOfDay / 60)
    cal.set(Calendar.MINUTE, slot.startMinuteOfDay % 60)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.MINUTE, -minutesBefore)

    if (cal.timeInMillis <= nowMillis + 5_000L) {
      cal.add(Calendar.DAY_OF_MONTH, 7)
    }
    return cal.timeInMillis
  }

  private fun buildPendingIntent(
    context: Context,
    classId: Long,
    slot: TodayClassEntity?,
    minutesBefore: Int,
    extraFlags: Int,
  ): PendingIntent? {
    val intent = Intent(context, ClassReminderReceiver::class.java).apply {
      if (slot != null) {
        putExtra(ClassReminderReceiver.EXTRA_CLASS_ID, slot.id)
        putExtra(ClassReminderReceiver.EXTRA_SUBJECT, slot.subject)
        putExtra(ClassReminderReceiver.EXTRA_TEACHER, slot.teacher)
        putExtra(ClassReminderReceiver.EXTRA_ROOM, slot.room)
        putExtra(ClassReminderReceiver.EXTRA_START_MIN, slot.startMinuteOfDay)
        putExtra(ClassReminderReceiver.EXTRA_MINUTES_BEFORE, minutesBefore)
      }
    }
    return PendingIntent.getBroadcast(
      context,
      BASE_REQUEST_CODE + (classId.toInt() and 0x7FFF),
      intent,
      extraFlags or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
