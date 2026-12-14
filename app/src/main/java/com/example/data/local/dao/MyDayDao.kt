package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AttendanceLogEntity
import com.example.data.local.entity.AttendanceSubjectEntity
import com.example.data.local.entity.DailyStreakRecordEntity
import com.example.data.local.entity.HabitCompletionEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.InboxItemEntity
import com.example.data.local.entity.InboxStatus
import com.example.data.local.entity.StreakMetaEntity
import com.example.data.local.entity.TodayClassEntity
import com.example.data.local.entity.TodoTaskEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WatchedGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MyDayDao {

  // --- Habits ---
  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY id DESC")
  fun observeActiveHabits(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits WHERE isArchived = 0")
  suspend fun getActiveHabitsOnce(): List<HabitEntity>

  @Query("SELECT * FROM habits WHERE id = :id")
  suspend fun getHabitById(id: Long): HabitEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHabit(habit: HabitEntity): Long

  @Update
  suspend fun updateHabit(habit: HabitEntity)

  @Query("DELETE FROM habits WHERE id = :id")
  suspend fun deleteHabitById(id: Long)

  // --- Habit Completions ---
  @Query("SELECT * FROM habit_completions")
  fun observeAllHabitCompletions(): Flow<List<HabitCompletionEntity>>

  @Query("SELECT * FROM habit_completions")
  suspend fun getAllCompletionsOnce(): List<HabitCompletionEntity>

  @Query("SELECT * FROM habit_completions WHERE date = :date")
  suspend fun getCompletionsForDate(date: String): List<HabitCompletionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHabitCompletion(completion: HabitCompletionEntity)

  @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND date = :date")
  suspend fun deleteHabitCompletion(habitId: Long, date: String)

  @Query("DELETE FROM habit_completions WHERE habitId = :habitId")
  suspend fun deleteCompletionsForHabit(habitId: Long)

  // --- To-Do Tasks ---
  @Query("SELECT * FROM todo_tasks ORDER BY isCompleted ASC, dueDate ASC, id DESC")
  fun observeAllTodos(): Flow<List<TodoTaskEntity>>

  @Query("SELECT * FROM todo_tasks")
  suspend fun getAllTodosOnce(): List<TodoTaskEntity>

  @Query("SELECT * FROM todo_tasks WHERE dueDate = :date")
  suspend fun getTodosForDate(date: String): List<TodoTaskEntity>

  @Query("SELECT * FROM todo_tasks WHERE id = :id")
  suspend fun getTodoById(id: Long): TodoTaskEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTodo(todo: TodoTaskEntity): Long

  @Update
  suspend fun updateTodo(todo: TodoTaskEntity)

  @Query("DELETE FROM todo_tasks WHERE id = :id")
  suspend fun deleteTodoById(id: Long)

  // --- Timetable Classes ---
  @Query("SELECT * FROM today_classes ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
  fun observeAllClasses(): Flow<List<TodayClassEntity>>

  @Query("SELECT * FROM today_classes ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
  suspend fun getAllClassesOnce(): List<TodayClassEntity>

  @Query("SELECT * FROM today_classes WHERE dayOfWeek = :dayOfWeek ORDER BY startMinuteOfDay ASC")
  suspend fun getClassesForDayOnce(dayOfWeek: Int): List<TodayClassEntity>

  @Query("SELECT * FROM today_classes WHERE id = :id")
  suspend fun getClassById(id: Long): TodayClassEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertClass(slot: TodayClassEntity): Long

  @Update
  suspend fun updateClass(slot: TodayClassEntity)

  @Query("DELETE FROM today_classes WHERE id = :id")
  suspend fun deleteClassById(id: Long)

  @Query("UPDATE today_classes SET completedDate = :completedDate WHERE id = :id")
  suspend fun setClassCompletedDate(id: Long, completedDate: String?)

  // --- Attendance ---
  @Query("SELECT * FROM attendance_subjects ORDER BY subjectName ASC")
  fun observeAttendanceSubjects(): Flow<List<AttendanceSubjectEntity>>

  @Query("SELECT * FROM attendance_subjects WHERE LOWER(TRIM(subjectName)) = LOWER(TRIM(:name)) LIMIT 1")
  suspend fun findAttendanceSubjectByName(name: String): AttendanceSubjectEntity?

  @Query("SELECT * FROM attendance_subjects WHERE id = :id")
  suspend fun getAttendanceSubjectById(id: Long): AttendanceSubjectEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAttendanceSubject(subject: AttendanceSubjectEntity): Long

  @Update
  suspend fun updateAttendanceSubject(subject: AttendanceSubjectEntity)

  @Query("DELETE FROM attendance_subjects WHERE id = :id")
  suspend fun deleteAttendanceSubjectById(id: Long)

  @Query("SELECT * FROM attendance_logs ORDER BY loggedAtMillis DESC")
  fun observeAttendanceLogs(): Flow<List<AttendanceLogEntity>>

  @Query("SELECT * FROM attendance_logs WHERE subjectId = :subjectId ORDER BY loggedAtMillis DESC LIMIT 1")
  suspend fun getLatestAttendanceLogForSubject(subjectId: Long): AttendanceLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAttendanceLog(log: AttendanceLogEntity): Long

  @Query("DELETE FROM attendance_logs WHERE id = :id")
  suspend fun deleteAttendanceLogById(id: Long)

  @Query("DELETE FROM attendance_logs WHERE subjectId = :subjectId")
  suspend fun deleteAttendanceLogsForSubject(subjectId: Long)

  // --- WhatsApp Watched Groups & Inbox ---
  @Query("SELECT * FROM watched_groups ORDER BY createdAtMillis DESC")
  fun observeWatchedGroups(): Flow<List<WatchedGroupEntity>>

  @Query("SELECT * FROM watched_groups")
  suspend fun getWatchedGroupsOnce(): List<WatchedGroupEntity>

  @Query("SELECT * FROM watched_groups WHERE LOWER(TRIM(groupName)) = LOWER(TRIM(:name)) LIMIT 1")
  suspend fun findWatchedGroupByName(name: String): WatchedGroupEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWatchedGroup(group: WatchedGroupEntity): Long

  @Query("DELETE FROM watched_groups WHERE id = :id")
  suspend fun deleteWatchedGroupById(id: Long)

  @Query("SELECT * FROM inbox_items ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, createdAtMillis DESC")
  fun observeInboxItems(): Flow<List<InboxItemEntity>>

  @Query("SELECT * FROM inbox_items WHERE id = :id")
  suspend fun getInboxItemById(id: Long): InboxItemEntity?

  @Query("SELECT EXISTS(SELECT 1 FROM inbox_items WHERE messageHash = :messageHash)")
  suspend fun existsInboxMessageHash(messageHash: String): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertInboxItem(item: InboxItemEntity): Long

  @Update
  suspend fun updateInboxItem(item: InboxItemEntity)

  @Query("UPDATE inbox_items SET status = :status WHERE id = :id")
  suspend fun updateInboxItemStatus(id: Long, status: InboxStatus)

  @Query("DELETE FROM inbox_items WHERE id = :id")
  suspend fun deleteInboxItemById(id: Long)

  // --- Streak Records & Meta ---
  @Query("SELECT * FROM daily_streak_records ORDER BY date ASC")
  fun observeDailyStreakRecords(): Flow<List<DailyStreakRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDailyStreakRecords(records: List<DailyStreakRecordEntity>)

  @Query("SELECT * FROM streak_meta WHERE id = 1")
  fun observeStreakMeta(): Flow<StreakMetaEntity?>

  @Query("SELECT * FROM streak_meta WHERE id = 1")
  suspend fun getStreakMetaOnce(): StreakMetaEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStreakMeta(meta: StreakMetaEntity)

  // --- User Profile ---
  @Query("SELECT * FROM user_profile WHERE id = 1")
  fun observeUserProfile(): Flow<UserProfileEntity?>

  @Query("SELECT * FROM user_profile WHERE id = 1")
  suspend fun getUserProfileOnce(): UserProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUserProfile(profile: UserProfileEntity)
}
