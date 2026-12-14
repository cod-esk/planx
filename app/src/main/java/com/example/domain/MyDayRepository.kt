package com.example.domain

import com.example.core.time.IstClock
import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.core.time.SystemIstClock
import com.example.data.local.dao.MyDayDao
import com.example.data.local.entity.AttendanceLogEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.AttendanceSubjectEntity
import com.example.data.local.entity.DailyStreakRecordEntity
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
import com.example.inbox.ParsedWhatsAppEvent
import com.example.inbox.WhatsAppMessageParser
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class HabitWithStats(
  val habit: HabitEntity,
  val streakInfo: StreakEngine.HabitStreakInfo,
)

sealed interface TodayChecklistItem {
  val itemKey: String
  val title: String
  val subtitle: String
  val isCompleted: Boolean
  val reminderHour: Int?
  val reminderMinute: Int?

  data class HabitItem(
    val habit: HabitEntity,
    val streakInfo: StreakEngine.HabitStreakInfo,
  ) : TodayChecklistItem {
    override val itemKey: String = "habit_${habit.id}"
    override val title: String = habit.title
    override val subtitle: String = habit.note
    override val isCompleted: Boolean = streakInfo.isCompletedToday
    override val reminderHour: Int? = habit.reminderHour
    override val reminderMinute: Int? = habit.reminderMinute
  }

  data class TodoItem(
    val todo: TodoTaskEntity,
  ) : TodayChecklistItem {
    override val itemKey: String = "todo_${todo.id}"
    override val title: String = todo.title
    override val subtitle: String = todo.note
    override val isCompleted: Boolean = todo.isCompleted
    override val reminderHour: Int? = todo.reminderHour
    override val reminderMinute: Int? = todo.reminderMinute
  }

  data class ClassItem(
    val classSlot: TodayClassEntity,
    val todayIso: String,
  ) : TodayChecklistItem {
    override val itemKey: String = "class_${classSlot.id}"
    override val title: String = classSlot.subject
    override val subtitle: String = listOfNotNull(
      classSlot.room.takeIf { it.isNotBlank() }?.let { "Room $it" },
      classSlot.teacher.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    override val isCompleted: Boolean = classSlot.completedDate == todayIso
    override val reminderHour: Int? = classSlot.startMinuteOfDay / 60
    override val reminderMinute: Int? = classSlot.startMinuteOfDay % 60
  }
}

data class MyDayAppState(
  val today: IstDate,
  val profile: UserProfileEntity,
  val streakSummary: StreakEngine.LiveStreakSummary,
  val todayItems: List<TodayChecklistItem>,
  val todayClasses: List<TodayClassEntity>,
  val allTimetableClasses: List<TodayClassEntity>,
  val attendanceSummaries: List<AttendanceSummary>,
  val watchedGroups: List<WatchedGroupEntity>,
  val inboxItems: List<InboxItemEntity>,
  val allHabits: List<HabitWithStats>,
  val allTodos: List<TodoTaskEntity>,
  val streakRecords: Map<String, DailyStreakRecordEntity>,
)

class MyDayRepository(
  private val dao: MyDayDao,
  private val clock: IstClock = SystemIstClock,
  private val onDataChanged: suspend () -> Unit = {},
  private val onScheduleChanged: suspend () -> Unit = {},
) {
  private val syncMutex = Mutex()
  private val currentDateFlow = MutableStateFlow(clock.today())

  fun observeAppState(): Flow<MyDayAppState> {
    val baseFlow = combine(
      currentDateFlow,
      dao.observeUserProfile(),
      dao.observeStreakMeta(),
      dao.observeActiveHabits(),
      dao.observeAllHabitCompletions(),
    ) { today, profile, meta, habits, completions ->
      FiveTuple(today, profile, meta, habits, completions)
    }

    val academicsFlow = combine(
      dao.observeAllClasses(),
      dao.observeAttendanceSubjects(),
      dao.observeAttendanceLogs(),
    ) { classes, subjects, logs ->
      Triple(classes, subjects, logs)
    }

    val inboxFlow = combine(
      dao.observeWatchedGroups(),
      dao.observeInboxItems(),
    ) { groups, items ->
      groups to items
    }

    val secondaryFlow = combine(
      dao.observeAllTodos(),
      dao.observeDailyStreakRecords(),
      academicsFlow,
      inboxFlow,
    ) { todos, records, academics, inbox ->
      FourTuple(todos, records, academics, inbox)
    }

    return combine(
      baseFlow,
      secondaryFlow,
    ) { five, secondary ->
      val (today, profileRaw, metaRaw, habits, completions) = five
      val (todos, records, academics, inbox) = secondary
      val (allClasses, subjects, logs) = academics
      val (watchedGroups, inboxItems) = inbox
      val todayIso = today.toIsoString()
      val profile = profileRaw ?: UserProfileEntity()
      val meta = metaRaw ?: StreakMetaEntity()

      val completionsByHabit = completions.groupBy { it.habitId }
        .mapValues { (_, list) -> list.map { it.date }.toSet() }
      val todayCompletedHabits = completions
        .filter { it.date == todayIso }
        .map { it.habitId }
        .toSet()

      val todayTodos = todos.filter { it.dueDate == todayIso }
      val todayClasses = allClasses.filter { it.dayOfWeek == today.dayOfWeek }

      val streakSummary = StreakEngine.computeLiveSummary(
        meta = meta,
        today = today,
        habits = habits,
        todayCompletedHabitIds = todayCompletedHabits,
        todayTodos = todayTodos,
      )

      val habitsWithStats = habits.map { habit ->
        HabitWithStats(
          habit = habit,
          streakInfo = StreakEngine.computeHabitStreak(
            habit = habit,
            completedDates = completionsByHabit[habit.id].orEmpty(),
            today = today,
          ),
        )
      }

      val todayHabitItems = habitsWithStats
        .filter { it.streakInfo.isScheduledToday }
        .map { TodayChecklistItem.HabitItem(it.habit, it.streakInfo) }

      val todayTodoItems = todayTodos.map { TodayChecklistItem.TodoItem(it) }
      val todayClassItems = todayClasses.map { TodayChecklistItem.ClassItem(it, todayIso) }

      val combinedItems = (todayHabitItems + todayTodoItems + todayClassItems)
        .sortedWith(
          compareBy<TodayChecklistItem> { it.isCompleted }
            .thenBy { it.reminderHour ?: 99 }
            .thenBy { it.reminderMinute ?: 99 },
        )

      val logsBySubject = logs.groupBy { it.subjectId }
      val attendanceSummaries = subjects.map { subject ->
        AttendanceCalculator.computeSubjectSummary(
          subject = subject,
          logs = logsBySubject[subject.id].orEmpty(),
        )
      }

      MyDayAppState(
        today = today,
        profile = profile,
        streakSummary = streakSummary,
        todayItems = combinedItems,
        todayClasses = todayClasses,
        allTimetableClasses = allClasses,
        attendanceSummaries = attendanceSummaries,
        watchedGroups = watchedGroups,
        inboxItems = inboxItems,
        allHabits = habitsWithStats,
        allTodos = todos,
        streakRecords = records.associateBy { it.date },
      )
    }
  }

  suspend fun syncWithCurrentDate() {
    syncMutex.withLock {
      val today = clock.today()
      currentDateFlow.value = today

      if (dao.getUserProfileOnce() == null) {
        dao.upsertUserProfile(UserProfileEntity())
      }

      val currentMeta = dao.getStreakMetaOnce() ?: StreakMetaEntity()
      val habits = dao.getActiveHabitsOnce()
      val allTodos = dao.getAllTodosOnce()
      val completions = dao.getAllCompletionsOnce()

      val settlement = StreakEngine.settlePastDays(
        meta = currentMeta,
        today = today,
        habits = habits,
        allCompletions = completions,
        allTodos = allTodos,
      )

      if (settlement.newDailyRecords.isNotEmpty()) {
        dao.insertDailyStreakRecords(settlement.newDailyRecords)
      }
      if (settlement.updatedMeta != currentMeta) {
        dao.upsertStreakMeta(settlement.updatedMeta)
      }
      if (settlement.newDailyRecords.isNotEmpty() || settlement.updatedMeta != currentMeta) {
        onDataChanged()
      }
    }
  }

  suspend fun toggleClassForToday(classId: Long) {
    val todayIso = clock.today().toIsoString()
    val slot = dao.getClassById(classId) ?: return
    val nextDate = if (slot.completedDate == todayIso) null else todayIso
    dao.setClassCompletedDate(classId, nextDate)
    onDataChanged()
  }

  suspend fun toggleHabitForToday(habitId: Long) {
    val todayIso = clock.today().toIsoString()
    val existing = dao.getCompletionsForDate(todayIso).any { it.habitId == habitId }
    if (existing) {
      dao.deleteHabitCompletion(habitId, todayIso)
    } else {
      dao.insertHabitCompletion(
        HabitCompletionEntity(
          habitId = habitId,
          date = todayIso,
          completedAtMillis = clock.nowMillis(),
        ),
      )
    }
    onDataChanged()
  }

  suspend fun toggleTodo(todoId: Long) {
    val todo = dao.getTodoById(todoId) ?: return
    val nextCompleted = !todo.isCompleted
    dao.updateTodo(
      todo.copy(
        isCompleted = nextCompleted,
        completedAtMillis = if (nextCompleted) clock.nowMillis() else null,
      ),
    )
    onDataChanged()
  }

  suspend fun saveHabit(
    id: Long?,
    title: String,
    note: String,
    category: HabitCategory,
    repeatDaysMask: Int,
    reminderHour: Int?,
    reminderMinute: Int?,
  ) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return
    val safeMask = if (repeatDaysMask == 0) RepeatDaysMask.ALL_DAYS else repeatDaysMask
    val todayIso = clock.today().toIsoString()

    if (id == null || id == 0L) {
      dao.insertHabit(
        HabitEntity(
          title = cleanTitle,
          note = note.trim(),
          category = category,
          repeatDaysMask = safeMask,
          reminderHour = reminderHour,
          reminderMinute = reminderMinute,
          createdDate = todayIso,
        ),
      )
    } else {
      val existing = dao.getHabitById(id) ?: return
      dao.updateHabit(
        existing.copy(
          title = cleanTitle,
          note = note.trim(),
          category = category,
          repeatDaysMask = safeMask,
          reminderHour = reminderHour,
          reminderMinute = reminderMinute,
        ),
      )
    }
    onDataChanged()
  }

  suspend fun deleteHabit(habitId: Long) {
    dao.deleteCompletionsForHabit(habitId)
    dao.deleteHabitById(habitId)
    onDataChanged()
  }

  suspend fun saveTodo(
    id: Long?,
    title: String,
    note: String,
    dueDate: IstDate,
    reminderHour: Int?,
    reminderMinute: Int?,
  ) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return

    if (id == null || id == 0L) {
      dao.insertTodo(
        TodoTaskEntity(
          title = cleanTitle,
          note = note.trim(),
          dueDate = dueDate.toIsoString(),
          reminderHour = reminderHour,
          reminderMinute = reminderMinute,
          createdAtMillis = clock.nowMillis(),
        ),
      )
    } else {
      val existing = dao.getTodoById(id) ?: return
      dao.updateTodo(
        existing.copy(
          title = cleanTitle,
          note = note.trim(),
          dueDate = dueDate.toIsoString(),
          reminderHour = reminderHour,
          reminderMinute = reminderMinute,
        ),
      )
    }
    onDataChanged()
  }

  suspend fun deleteTodo(todoId: Long) {
    dao.deleteTodoById(todoId)
    onDataChanged()
  }

  // --- Timetable CRUD ---
  suspend fun saveClassSlot(
    id: Long?,
    subject: String,
    teacher: String,
    room: String,
    dayOfWeek: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    alsoAddToAttendance: Boolean,
  ) {
    val cleanSubject = subject.trim()
    if (cleanSubject.isEmpty()) return
    val safeEnd = endMinuteOfDay.coerceAtLeast(startMinuteOfDay + 15)

    if (id == null || id == 0L) {
      dao.insertClass(
        TodayClassEntity(
          subject = cleanSubject,
          teacher = teacher.trim(),
          room = room.trim(),
          dayOfWeek = dayOfWeek.coerceIn(1, 7),
          startMinuteOfDay = startMinuteOfDay,
          endMinuteOfDay = safeEnd,
        ),
      )
    } else {
      val existing = dao.getClassById(id) ?: return
      dao.updateClass(
        existing.copy(
          subject = cleanSubject,
          teacher = teacher.trim(),
          room = room.trim(),
          dayOfWeek = dayOfWeek.coerceIn(1, 7),
          startMinuteOfDay = startMinuteOfDay,
          endMinuteOfDay = safeEnd,
        ),
      )
    }

    if (alsoAddToAttendance && dao.findAttendanceSubjectByName(cleanSubject) == null) {
      dao.insertAttendanceSubject(
        AttendanceSubjectEntity(
          subjectName = cleanSubject,
          targetPercent = 75,
          createdAtMillis = clock.nowMillis(),
        ),
      )
    }

    onDataChanged()
    onScheduleChanged()
  }

  suspend fun deleteClassSlot(classId: Long) {
    dao.deleteClassById(classId)
    onDataChanged()
    onScheduleChanged()
  }

  // --- Attendance CRUD ---
  suspend fun saveAttendanceSubject(
    id: Long?,
    subjectName: String,
    targetPercent: Int,
    initialPresent: Int,
    initialAbsent: Int,
    initialCancelled: Int,
  ) {
    val cleanName = subjectName.trim()
    if (cleanName.isEmpty()) return
    val safeTarget = targetPercent.coerceIn(50, 95)

    if (id == null || id == 0L) {
      dao.insertAttendanceSubject(
        AttendanceSubjectEntity(
          subjectName = cleanName,
          targetPercent = safeTarget,
          initialPresent = initialPresent.coerceAtLeast(0),
          initialAbsent = initialAbsent.coerceAtLeast(0),
          initialCancelled = initialCancelled.coerceAtLeast(0),
          createdAtMillis = clock.nowMillis(),
        ),
      )
    } else {
      val existing = dao.getAttendanceSubjectById(id) ?: return
      dao.updateAttendanceSubject(
        existing.copy(
          subjectName = cleanName,
          targetPercent = safeTarget,
          initialPresent = initialPresent.coerceAtLeast(0),
          initialAbsent = initialAbsent.coerceAtLeast(0),
          initialCancelled = initialCancelled.coerceAtLeast(0),
        ),
      )
    }
  }

  suspend fun deleteAttendanceSubject(subjectId: Long) {
    dao.deleteAttendanceLogsForSubject(subjectId)
    dao.deleteAttendanceSubjectById(subjectId)
  }

  suspend fun logAttendance(subjectId: Long, status: AttendanceStatus, note: String = "") {
    dao.insertAttendanceLog(
      AttendanceLogEntity(
        subjectId = subjectId,
        date = clock.today().toIsoString(),
        status = status,
        note = note.trim(),
        loggedAtMillis = clock.nowMillis(),
      ),
    )
  }

  suspend fun undoLatestAttendanceLog(subjectId: Long) {
    val latest = dao.getLatestAttendanceLogForSubject(subjectId) ?: return
    dao.deleteAttendanceLogById(latest.id)
  }

  suspend fun markMilestoneCelebrated(milestone: Int) {
    val meta = dao.getStreakMetaOnce() ?: StreakMetaEntity()
    if (milestone > meta.lastCelebratedMilestone) {
      dao.upsertStreakMeta(meta.copy(lastCelebratedMilestone = milestone))
    }
  }

  suspend fun updateProfile(name: String, branch: String, semester: Int, themeMode: ThemeMode) {
    val current = dao.getUserProfileOnce() ?: UserProfileEntity()
    dao.upsertUserProfile(
      current.copy(
        name = name.trim().ifEmpty { "BEU Student" },
        branch = branch.trim().ifEmpty { "CSE" },
        semester = semester.coerceIn(1, 8),
        themeMode = themeMode,
      ),
    )
  }

  suspend fun updateThemeMode(themeMode: ThemeMode) {
    val current = dao.getUserProfileOnce() ?: UserProfileEntity()
    dao.upsertUserProfile(current.copy(themeMode = themeMode))
  }

  suspend fun updateClassReminderSettings(enabled: Boolean, minutesBefore: Int) {
    val current = dao.getUserProfileOnce() ?: UserProfileEntity()
    dao.upsertUserProfile(
      current.copy(
        classRemindersEnabled = enabled,
        classReminderMinutesBefore = minutesBefore.coerceIn(5, 60),
      ),
    )
    onScheduleChanged()
  }

  suspend fun updateGeminiParsingEnabled(enabled: Boolean) {
    val current = dao.getUserProfileOnce() ?: UserProfileEntity()
    dao.upsertUserProfile(current.copy(geminiParsingEnabled = enabled))
  }

  // --- WhatsApp Watched Groups & Inbox ---
  suspend fun addWatchedGroup(groupName: String) {
    val trimmed = groupName.trim()
    if (trimmed.isEmpty()) return
    if (dao.findWatchedGroupByName(trimmed) != null) return
    dao.insertWatchedGroup(
      WatchedGroupEntity(
        groupName = trimmed,
        createdAtMillis = clock.nowMillis(),
      ),
    )
  }

  suspend fun removeWatchedGroup(groupId: Long) {
    dao.deleteWatchedGroupById(groupId)
  }

  suspend fun addParsedMessageToInbox(
    sourceGroup: String,
    senderName: String,
    originalMessage: String,
    parsed: ParsedWhatsAppEvent,
    parsedByGemini: Boolean,
  ): InboxItemEntity {
    val cleanGroup = sourceGroup.trim().ifEmpty { "Shared / Manual" }
    val hash = WhatsAppMessageParser.computeMessageHash(cleanGroup, senderName, originalMessage)
    val item = InboxItemEntity(
      sourceGroup = cleanGroup,
      senderName = senderName.trim(),
      originalMessage = originalMessage.trim(),
      messageHash = hash,
      detectedType = parsed.detectedType,
      subject = parsed.subject.trim().ifEmpty { "Class Update" },
      dateIso = parsed.dateIso,
      startMinuteOfDay = parsed.startMinuteOfDay,
      endMinuteOfDay = parsed.endMinuteOfDay,
      venue = parsed.venue.trim(),
      parsedByGemini = parsedByGemini,
      status = InboxStatus.PENDING,
      createdAtMillis = clock.nowMillis(),
    )
    val id = dao.insertInboxItem(item)
    return item.copy(id = id)
  }

  suspend fun confirmInboxItem(
    itemId: Long,
    editedType: InboxEventType,
    editedSubject: String,
    editedDateIso: String,
    editedStartMinute: Int,
    editedEndMinute: Int,
    editedVenue: String,
  ) {
    val existing = dao.getInboxItemById(itemId) ?: return
    val cleanSubject = editedSubject.trim().ifEmpty { existing.subject }
    val cleanVenue = editedVenue.trim()
    val safeEnd = editedEndMinute.coerceAtLeast(editedStartMinute + 15)
    val targetDate = runCatching { IstDate.fromIsoString(editedDateIso) }.getOrDefault(clock.today())

    when (editedType) {
      InboxEventType.CLASS -> {
        dao.insertClass(
          TodayClassEntity(
            subject = cleanSubject,
            room = cleanVenue,
            dayOfWeek = targetDate.dayOfWeek,
            startMinuteOfDay = editedStartMinute,
            endMinuteOfDay = safeEnd,
          ),
        )
      }

      InboxEventType.RESCHEDULE -> {
        val sameDaySlots = dao.getClassesForDayOnce(targetDate.dayOfWeek)
        val matchingSlot = sameDaySlots.firstOrNull {
          it.subject.equals(cleanSubject, ignoreCase = true)
        }
        if (matchingSlot != null) {
          dao.updateClass(
            matchingSlot.copy(
              startMinuteOfDay = editedStartMinute,
              endMinuteOfDay = safeEnd,
              room = cleanVenue.ifEmpty { matchingSlot.room },
            ),
          )
        } else {
          dao.insertClass(
            TodayClassEntity(
              subject = cleanSubject,
              room = cleanVenue,
              dayOfWeek = targetDate.dayOfWeek,
              startMinuteOfDay = editedStartMinute,
              endMinuteOfDay = safeEnd,
            ),
          )
        }
      }

      InboxEventType.CANCEL -> {
        val sameDaySlots = dao.getClassesForDayOnce(targetDate.dayOfWeek)
        val matchingSlot = sameDaySlots.firstOrNull {
          it.subject.equals(cleanSubject, ignoreCase = true)
        }
        if (matchingSlot != null) {
          dao.deleteClassById(matchingSlot.id)
        }
      }

      InboxEventType.EVENT -> {
        dao.insertTodo(
          TodoTaskEntity(
            title = cleanSubject,
            note = cleanVenue,
            dueDate = targetDate.toIsoString(),
            reminderHour = editedStartMinute / 60,
            reminderMinute = editedStartMinute % 60,
            createdAtMillis = clock.nowMillis(),
          ),
        )
      }
    }

    dao.updateInboxItem(
      existing.copy(
        detectedType = editedType,
        subject = cleanSubject,
        dateIso = targetDate.toIsoString(),
        startMinuteOfDay = editedStartMinute,
        endMinuteOfDay = safeEnd,
        venue = cleanVenue,
        status = InboxStatus.CONFIRMED,
      ),
    )

    onDataChanged()
    onScheduleChanged()
  }

  suspend fun ignoreInboxItem(itemId: Long) {
    dao.updateInboxItemStatus(itemId, InboxStatus.IGNORED)
  }

  suspend fun deleteInboxItem(itemId: Long) {
    dao.deleteInboxItemById(itemId)
  }
}

private data class FiveTuple<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)

private data class FourTuple<A, B, C, D>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
)
