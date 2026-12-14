package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.time.IstClock
import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.core.time.SystemIstClock
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.HabitCategory
import com.example.data.local.entity.InboxEventType
import com.example.domain.MyDayAppState
import com.example.domain.MyDayRepository
import com.example.domain.TodayChecklistItem
import com.example.inbox.GeminiMessageParser
import com.example.inbox.GeminiParseResult
import com.example.inbox.ParsedWhatsAppEvent
import com.example.inbox.WhatsAppMessageParser
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface MyDayUiState {
  data object Loading : MyDayUiState
  data class Ready(
    val appState: MyDayAppState,
    val currentMinuteOfDayIst: Int,
  ) : MyDayUiState
}

sealed interface TestParserUiState {
  data object Idle : TestParserUiState
  data object Loading : TestParserUiState
  data class Parsed(
    val originalMessage: String,
    val event: ParsedWhatsAppEvent,
    val parsedByGemini: Boolean,
  ) : TestParserUiState
  data class NoDetection(val message: String) : TestParserUiState
  data class Error(val message: String) : TestParserUiState
}

class MyDayViewModel(
  private val repository: MyDayRepository,
  private val clock: IstClock = SystemIstClock,
) : ViewModel() {

  private val currentMinuteFlow = MutableStateFlow(clock.currentMinuteOfDay())

  private val _testParserState = MutableStateFlow<TestParserUiState>(TestParserUiState.Idle)
  val testParserState: StateFlow<TestParserUiState> = _testParserState.asStateFlow()

  private val _pendingOpenTab = MutableStateFlow<String?>(null)
  val pendingOpenTab: StateFlow<String?> = _pendingOpenTab.asStateFlow()

  private val _shareFeedback = MutableStateFlow<String?>(null)
  val shareFeedback: StateFlow<String?> = _shareFeedback.asStateFlow()

  val uiState: StateFlow<MyDayUiState> = combine(
    repository.observeAppState(),
    currentMinuteFlow,
  ) { appState, minuteOfDay ->
    MyDayUiState.Ready(
      appState = appState,
      currentMinuteOfDayIst = minuteOfDay,
    ) as MyDayUiState
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = MyDayUiState.Loading,
  )

  init {
    viewModelScope.launch {
      repository.syncWithCurrentDate()
    }
    startMidnightRolloverWatcher()
    startClockTicker()
  }

  private fun startMidnightRolloverWatcher() {
    viewModelScope.launch {
      while (isActive) {
        val waitMillis = clock.millisUntilNextMidnightIst()
        delay(waitMillis)
        repository.syncWithCurrentDate()
        currentMinuteFlow.value = clock.currentMinuteOfDay()
      }
    }
  }

  private fun startClockTicker() {
    viewModelScope.launch {
      while (isActive) {
        delay(30_000L)
        currentMinuteFlow.value = clock.currentMinuteOfDay()
      }
    }
  }

  fun onAppResumed() {
    viewModelScope.launch {
      repository.syncWithCurrentDate()
      currentMinuteFlow.value = clock.currentMinuteOfDay()
    }
  }

  fun requestOpenTab(route: String) {
    val allowedRoutes = setOf("today", "habits", "academics", "inbox", "profile")
    if (route in allowedRoutes) {
      _pendingOpenTab.value = route
    }
  }

  fun consumePendingOpenTab() {
    _pendingOpenTab.value = null
  }

  fun clearShareFeedback() {
    _shareFeedback.value = null
  }

  fun toggleTodayItem(item: TodayChecklistItem) {
    viewModelScope.launch {
      when (item) {
        is TodayChecklistItem.HabitItem -> repository.toggleHabitForToday(item.habit.id)
        is TodayChecklistItem.TodoItem -> repository.toggleTodo(item.todo.id)
        is TodayChecklistItem.ClassItem -> repository.toggleClassForToday(item.classSlot.id)
      }
    }
  }

  fun saveHabit(
    id: Long?,
    title: String,
    note: String,
    category: HabitCategory,
    repeatDaysMask: Int,
    reminderHour: Int?,
    reminderMinute: Int?,
  ) {
    viewModelScope.launch {
      repository.saveHabit(
        id = id,
        title = title,
        note = note,
        category = category,
        repeatDaysMask = repeatDaysMask,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
      )
    }
  }

  fun deleteHabit(habitId: Long) {
    viewModelScope.launch {
      repository.deleteHabit(habitId)
    }
  }

  fun saveTodo(
    id: Long?,
    title: String,
    note: String,
    dueDate: IstDate,
    reminderHour: Int?,
    reminderMinute: Int?,
  ) {
    viewModelScope.launch {
      repository.saveTodo(
        id = id,
        title = title,
        note = note,
        dueDate = dueDate,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
      )
    }
  }

  fun deleteTodo(todoId: Long) {
    viewModelScope.launch {
      repository.deleteTodo(todoId)
    }
  }

  fun quickAddHabit(title: String, category: HabitCategory) {
    viewModelScope.launch {
      repository.saveHabit(
        id = null,
        title = title,
        note = "",
        category = category,
        repeatDaysMask = RepeatDaysMask.ALL_DAYS,
        reminderHour = null,
        reminderMinute = null,
      )
    }
  }

  // --- Timetable & Attendance ---
  fun saveClassSlot(
    id: Long?,
    subject: String,
    teacher: String,
    room: String,
    dayOfWeek: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    alsoAddToAttendance: Boolean,
  ) {
    viewModelScope.launch {
      repository.saveClassSlot(
        id = id,
        subject = subject,
        teacher = teacher,
        room = room,
        dayOfWeek = dayOfWeek,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        alsoAddToAttendance = alsoAddToAttendance,
      )
    }
  }

  fun deleteClassSlot(classId: Long) {
    viewModelScope.launch {
      repository.deleteClassSlot(classId)
    }
  }

  fun saveAttendanceSubject(
    id: Long?,
    subjectName: String,
    targetPercent: Int,
    initialPresent: Int,
    initialAbsent: Int,
    initialCancelled: Int,
  ) {
    viewModelScope.launch {
      repository.saveAttendanceSubject(
        id = id,
        subjectName = subjectName,
        targetPercent = targetPercent,
        initialPresent = initialPresent,
        initialAbsent = initialAbsent,
        initialCancelled = initialCancelled,
      )
    }
  }

  fun deleteAttendanceSubject(subjectId: Long) {
    viewModelScope.launch {
      repository.deleteAttendanceSubject(subjectId)
    }
  }

  fun logAttendance(subjectId: Long, status: AttendanceStatus) {
    viewModelScope.launch {
      repository.logAttendance(subjectId, status)
    }
  }

  fun undoLatestAttendanceLog(subjectId: Long) {
    viewModelScope.launch {
      repository.undoLatestAttendanceLog(subjectId)
    }
  }

  // --- WhatsApp Inbox ---
  fun addWatchedGroup(groupName: String) {
    viewModelScope.launch {
      repository.addWatchedGroup(groupName)
    }
  }

  fun removeWatchedGroup(groupId: Long) {
    viewModelScope.launch {
      repository.removeWatchedGroup(groupId)
    }
  }

  fun updateGeminiParsingEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updateGeminiParsingEnabled(enabled)
    }
  }

  fun confirmInboxItem(
    itemId: Long,
    editedType: InboxEventType,
    editedSubject: String,
    editedDateIso: String,
    editedStartMinute: Int,
    editedEndMinute: Int,
    editedVenue: String,
  ) {
    viewModelScope.launch {
      repository.confirmInboxItem(
        itemId = itemId,
        editedType = editedType,
        editedSubject = editedSubject,
        editedDateIso = editedDateIso,
        editedStartMinute = editedStartMinute,
        editedEndMinute = editedEndMinute,
        editedVenue = editedVenue,
      )
    }
  }

  fun ignoreInboxItem(itemId: Long) {
    viewModelScope.launch {
      repository.ignoreInboxItem(itemId)
    }
  }

  fun deleteInboxItem(itemId: Long) {
    viewModelScope.launch {
      repository.deleteInboxItem(itemId)
    }
  }

  fun handleSharedText(sharedText: String) {
    val clean = WhatsAppMessageParser.sanitizeInput(sharedText)
    if (clean.isEmpty()) return
    _pendingOpenTab.value = "inbox"

    viewModelScope.launch {
      val today = clock.today()
      val appState = repository.observeAppState().first()
      var parsed = WhatsAppMessageParser.parse(clean, today)
      var usedGemini = false

      if (parsed == null && appState.profile.geminiParsingEnabled) {
        when (val gemini = GeminiMessageParser.parse(clean, today)) {
          is GeminiParseResult.Detected -> {
            parsed = gemini.event
            usedGemini = true
          }
          is GeminiParseResult.NotAcademic,
          is GeminiParseResult.Error, -> Unit
        }
      }

      val finalParsed = parsed ?: ParsedWhatsAppEvent(
        detectedType = InboxEventType.EVENT,
        subject = clean.lineSequence().firstOrNull()?.take(42)?.trim().orEmpty().ifEmpty { "Shared Notice" },
        dateIso = today.toIsoString(),
        startMinuteOfDay = 10 * 60,
        endMinuteOfDay = 10 * 60 + 55,
        venue = "",
        hasExplicitTime = false,
        confidenceLabel = "Manual Share",
      )

      repository.addParsedMessageToInbox(
        sourceGroup = "Shared from WhatsApp",
        senderName = "",
        originalMessage = clean,
        parsed = finalParsed,
        parsedByGemini = usedGemini,
      )
      _shareFeedback.value = "Shared message Inbox mein add ho gaya"
    }
  }

  fun runTestMessageParser(message: String, forceGemini: Boolean) {
    val clean = message.trim()
    if (clean.isEmpty()) {
      _testParserState.value = TestParserUiState.Error("Pehle koi message paste ya type karo.")
      return
    }

    viewModelScope.launch {
      val today = clock.today()
      if (!forceGemini) {
        val ruleResult = WhatsAppMessageParser.parse(clean, today)
        if (ruleResult != null) {
          _testParserState.value = TestParserUiState.Parsed(
            originalMessage = clean,
            event = ruleResult,
            parsedByGemini = false,
          )
          return@launch
        }

        val currentState = uiState.value as? MyDayUiState.Ready
        val geminiAllowed = currentState?.appState?.profile?.geminiParsingEnabled == true
        if (!geminiAllowed) {
          _testParserState.value = TestParserUiState.NoDetection(
            "On-device rules ko is message mein class/event info nahi mili. Agar complicated Hinglish message hai toh optional Gemini parsing ON karke try kar sakte ho.",
          )
          return@launch
        }
      }

      _testParserState.value = TestParserUiState.Loading
      try {
        when (val result = GeminiMessageParser.parse(clean, today)) {
          is GeminiParseResult.Detected -> {
            _testParserState.value = TestParserUiState.Parsed(
              originalMessage = clean,
              event = result.event,
              parsedByGemini = true,
            )
          }

          is GeminiParseResult.NotAcademic -> {
            _testParserState.value = TestParserUiState.NoDetection(
              "Gemini AI ne bhi is message ko casual chat maana (koi class/event detect nahi hua).",
            )
          }

          is GeminiParseResult.Error -> {
            _testParserState.value = TestParserUiState.Error(result.message)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _testParserState.value = TestParserUiState.Error(e.localizedMessage ?: "Parsing fail hui.")
      }
    }
  }

  fun addTestResultToInbox(sourceGroup: String) {
    val state = _testParserState.value as? TestParserUiState.Parsed ?: return
    viewModelScope.launch {
      repository.addParsedMessageToInbox(
        sourceGroup = sourceGroup.ifBlank { "Test Message" },
        senderName = "Test",
        originalMessage = state.originalMessage,
        parsed = state.event,
        parsedByGemini = state.parsedByGemini,
      )
      _shareFeedback.value = "Test detection Inbox mein add ho gaya"
    }
  }

  fun resetTestParserState() {
    _testParserState.value = TestParserUiState.Idle
  }

  fun dismissMilestoneCelebration(milestone: Int) {
    viewModelScope.launch {
      repository.markMilestoneCelebrated(milestone)
    }
  }

  fun updateProfile(name: String, branch: String, semester: Int, themeMode: ThemeMode) {
    viewModelScope.launch {
      repository.updateProfile(name, branch, semester, themeMode)
    }
  }

  fun updateThemeMode(themeMode: ThemeMode) {
    viewModelScope.launch {
      repository.updateThemeMode(themeMode)
    }
  }

  fun updateClassReminderSettings(enabled: Boolean, minutesBefore: Int) {
    viewModelScope.launch {
      repository.updateClassReminderSettings(enabled, minutesBefore)
    }
  }

  class Factory(
    private val repository: MyDayRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MyDayViewModel(repository) as T
    }
  }
}
