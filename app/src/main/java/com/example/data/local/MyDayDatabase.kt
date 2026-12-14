package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.MyDayDao
import com.example.data.local.entity.AttendanceLogEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.AttendanceSubjectEntity
import com.example.data.local.entity.DailyStreakRecordEntity
import com.example.data.local.entity.DayStatus
import com.example.data.local.entity.HabitCategory
import com.example.data.local.entity.HabitCompletionEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.InboxEventType
import com.example.data.local.entity.InboxItemEntity
import com.example.data.local.entity.InboxStatus
import com.example.data.local.entity.StreakMetaEntity
import com.example.data.local.entity.TodayClassEntity
import com.example.data.local.entity.TodoTaskEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WatchedGroupEntity
import com.example.ui.theme.ThemeMode

class MyDayConverters {
  @TypeConverter
  fun fromHabitCategory(value: HabitCategory): String = value.name

  @TypeConverter
  fun toHabitCategory(value: String): HabitCategory =
    runCatching { HabitCategory.valueOf(value) }.getOrDefault(HabitCategory.STUDY)

  @TypeConverter
  fun fromDayStatus(value: DayStatus): String = value.name

  @TypeConverter
  fun toDayStatus(value: String): DayStatus =
    runCatching { DayStatus.valueOf(value) }.getOrDefault(DayStatus.REST)

  @TypeConverter
  fun fromThemeMode(value: ThemeMode): String = value.name

  @TypeConverter
  fun toThemeMode(value: String): ThemeMode =
    runCatching { ThemeMode.valueOf(value) }.getOrDefault(ThemeMode.SYSTEM)

  @TypeConverter
  fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

  @TypeConverter
  fun toAttendanceStatus(value: String): AttendanceStatus =
    runCatching { AttendanceStatus.valueOf(value) }.getOrDefault(AttendanceStatus.PRESENT)

  @TypeConverter
  fun fromInboxEventType(value: InboxEventType): String = value.name

  @TypeConverter
  fun toInboxEventType(value: String): InboxEventType =
    runCatching { InboxEventType.valueOf(value) }.getOrDefault(InboxEventType.CLASS)

  @TypeConverter
  fun fromInboxStatus(value: InboxStatus): String = value.name

  @TypeConverter
  fun toInboxStatus(value: String): InboxStatus =
    runCatching { InboxStatus.valueOf(value) }.getOrDefault(InboxStatus.PENDING)
}

@Database(
  entities = [
    HabitEntity::class,
    HabitCompletionEntity::class,
    TodoTaskEntity::class,
    TodayClassEntity::class,
    AttendanceSubjectEntity::class,
    AttendanceLogEntity::class,
    WatchedGroupEntity::class,
    InboxItemEntity::class,
    DailyStreakRecordEntity::class,
    StreakMetaEntity::class,
    UserProfileEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
@TypeConverters(MyDayConverters::class)
abstract class MyDayDatabase : RoomDatabase() {
  abstract fun myDayDao(): MyDayDao

  companion object {
    @Volatile
    private var INSTANCE: MyDayDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `attendance_subjects` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `subjectName` TEXT NOT NULL,
            `targetPercent` INTEGER NOT NULL,
            `initialPresent` INTEGER NOT NULL,
            `initialAbsent` INTEGER NOT NULL,
            `initialCancelled` INTEGER NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `attendance_logs` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `subjectId` INTEGER NOT NULL,
            `date` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `loggedAtMillis` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          "ALTER TABLE `user_profile` ADD COLUMN `classReminderMinutesBefore` INTEGER NOT NULL DEFAULT 15",
        )
        db.execSQL(
          "ALTER TABLE `user_profile` ADD COLUMN `classRemindersEnabled` INTEGER NOT NULL DEFAULT 1",
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `watched_groups` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `groupName` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `inbox_items` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `sourceGroup` TEXT NOT NULL,
            `senderName` TEXT NOT NULL,
            `originalMessage` TEXT NOT NULL,
            `messageHash` TEXT NOT NULL,
            `detectedType` TEXT NOT NULL,
            `subject` TEXT NOT NULL,
            `dateIso` TEXT NOT NULL,
            `startMinuteOfDay` INTEGER NOT NULL,
            `endMinuteOfDay` INTEGER NOT NULL,
            `venue` TEXT NOT NULL,
            `parsedByGemini` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          "ALTER TABLE `user_profile` ADD COLUMN `geminiParsingEnabled` INTEGER NOT NULL DEFAULT 0",
        )
      }
    }

    fun getInstance(context: Context): MyDayDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MyDayDatabase::class.java,
          "myday_database.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
