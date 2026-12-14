package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.ThemeMode

enum class HabitCategory(val displayLabel: String) {
  STUDY("Padhai"),
  CODING("Coding"),
  HEALTH("Health"),
  PERSONAL("Personal"),
}

enum class DayStatus {
  COMPLETED,
  SHIELDED,
  MISSED,
  REST,
}

enum class AttendanceStatus(val shortLabel: String) {
  PRESENT("P"),
  ABSENT("A"),
  CANCELLED("C"),
}

enum class InboxEventType(val label: String) {
  CLASS("Class"),
  CANCEL("Cancel"),
  RESCHEDULE("Reschedule"),
  EVENT("Event / Notice"),
}

enum class InboxStatus {
  PENDING,
  CONFIRMED,
  IGNORED,
}

@Entity(tableName = "habits")
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val note: String = "",
  val category: HabitCategory = HabitCategory.STUDY,
  val repeatDaysMask: Int = 0b1111111, // Mon(bit0)..Sun(bit6)
  val reminderHour: Int? = null,
  val reminderMinute: Int? = null,
  val createdDate: String, // IST ISO YYYY-MM-DD
  val isArchived: Boolean = false,
)

@Entity(
  tableName = "habit_completions",
  primaryKeys = ["habitId", "date"],
)
data class HabitCompletionEntity(
  val habitId: Long,
  val date: String, // IST ISO YYYY-MM-DD
  val completedAtMillis: Long,
)

@Entity(tableName = "todo_tasks")
data class TodoTaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val note: String = "",
  val dueDate: String, // IST ISO YYYY-MM-DD
  val reminderHour: Int? = null,
  val reminderMinute: Int? = null,
  val isCompleted: Boolean = false,
  val completedAtMillis: Long? = null,
  val createdAtMillis: Long,
)

@Entity(tableName = "today_classes")
data class TodayClassEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subject: String,
  val teacher: String = "",
  val room: String = "",
  val dayOfWeek: Int, // 1=Mon..7=Sun
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val completedDate: String? = null,
)

@Entity(tableName = "attendance_subjects")
data class AttendanceSubjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectName: String,
  val targetPercent: Int = 75,
  val initialPresent: Int = 0,
  val initialAbsent: Int = 0,
  val initialCancelled: Int = 0,
  val createdAtMillis: Long,
)

@Entity(tableName = "attendance_logs")
data class AttendanceLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val date: String, // IST ISO YYYY-MM-DD
  val status: AttendanceStatus,
  val note: String = "",
  val loggedAtMillis: Long,
)

@Entity(tableName = "watched_groups")
data class WatchedGroupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val groupName: String,
  val createdAtMillis: Long,
)

@Entity(tableName = "inbox_items")
data class InboxItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sourceGroup: String,
  val senderName: String = "",
  val originalMessage: String,
  val messageHash: String,
  val detectedType: InboxEventType = InboxEventType.CLASS,
  val subject: String,
  val dateIso: String, // IST ISO YYYY-MM-DD
  val startMinuteOfDay: Int = 10 * 60,
  val endMinuteOfDay: Int = 10 * 60 + 55,
  val venue: String = "",
  val parsedByGemini: Boolean = false,
  val status: InboxStatus = InboxStatus.PENDING,
  val createdAtMillis: Long,
)

@Entity(tableName = "daily_streak_records")
data class DailyStreakRecordEntity(
  @PrimaryKey val date: String, // IST ISO YYYY-MM-DD
  val scheduledCount: Int,
  val completedCount: Int,
  val status: DayStatus,
  val streakAfterDay: Int,
)

@Entity(tableName = "streak_meta")
data class StreakMetaEntity(
  @PrimaryKey val id: Int = 1,
  val lastSettledDate: String? = null,
  val settledStreak: Int = 0,
  val bestStreak: Int = 0,
  val settledShields: Int = 0,
  val lastCelebratedMilestone: Int = 0,
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
  @PrimaryKey val id: Int = 1,
  val name: String = "BEU Student",
  val branch: String = "CSE",
  val semester: Int = 5,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val classReminderMinutesBefore: Int = 15,
  val classRemindersEnabled: Boolean = true,
  val geminiParsingEnabled: Boolean = false,
)
