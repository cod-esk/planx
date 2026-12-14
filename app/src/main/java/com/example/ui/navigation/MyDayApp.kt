package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AddEditHabitTaskSheet
import com.example.ui.components.AddEditSheetTarget
import com.example.ui.components.MilestoneCelebrationDialog
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.BatteryHelpScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TestWhatsAppMessageScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.MyDayTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.MyDayUiState
import com.example.ui.viewmodel.MyDayViewModel

private const val ROUTE_BATTERY_HELP = "battery_help"
private const val ROUTE_TEST_WHATSAPP = "test_whatsapp"

enum class MyDayTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  TODAY("today", "Today", Icons.Filled.Today, Icons.Outlined.Today),
  HABITS("habits", "Habits", Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
  ACADEMICS("academics", "Academics", Icons.Filled.School, Icons.Outlined.School),
  INBOX("inbox", "Inbox", Icons.Filled.Inbox, Icons.Outlined.Inbox),
  PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
fun MyDayApp(viewModel: MyDayViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  val themeMode = when (val state = uiState) {
    is MyDayUiState.Ready -> state.appState.profile.themeMode
    is MyDayUiState.Loading -> ThemeMode.SYSTEM
  }

  MyDayTheme(themeMode = themeMode) {
    when (val state = uiState) {
      is MyDayUiState.Loading -> {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }

      is MyDayUiState.Ready -> {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val showBottomNav = currentDestination?.route !in setOf(ROUTE_BATTERY_HELP, ROUTE_TEST_WHATSAPP)
        var sheetTarget by remember { mutableStateOf<AddEditSheetTarget?>(null) }

        val testParserState by viewModel.testParserState.collectAsStateWithLifecycle()
        val pendingOpenTab by viewModel.pendingOpenTab.collectAsStateWithLifecycle()
        val shareFeedback by viewModel.shareFeedback.collectAsStateWithLifecycle()

        val pendingInboxCount = remember(state.appState.inboxItems) {
          state.appState.inboxItems.count { it.status == com.example.data.local.entity.InboxStatus.PENDING }
        }

        val navigateToTab: (MyDayTab) -> Unit = { tab ->
          navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
              saveState = true
            }
            launchSingleTop = true
            restoreState = true
          }
        }

        LaunchedEffect(pendingOpenTab) {
          val route = pendingOpenTab ?: return@LaunchedEffect
          MyDayTab.entries.firstOrNull { it.route == route }?.let { tab ->
            navigateToTab(tab)
          }
          viewModel.consumePendingOpenTab()
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val useNavRail = maxWidth >= 700.dp

          Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
              if (!useNavRail && showBottomNav) {
                Column {
                  HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                  )
                  NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                  ) {
                    MyDayTab.entries.forEach { tab ->
                      val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                      NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(tab) },
                        icon = {
                          if (tab == MyDayTab.INBOX && pendingInboxCount > 0) {
                            BadgedBox(badge = { Badge { Text(pendingInboxCount.toString()) } }) {
                              Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                              )
                            }
                          } else {
                            Icon(
                              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                              contentDescription = tab.label,
                            )
                          }
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier.testTag("nav_tab_${tab.route}"),
                      )
                    }
                  }
                }
              }
            },
          ) { innerPadding ->
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            ) {
              if (useNavRail && showBottomNav) {
                NavigationRail {
                  MyDayTab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationRailItem(
                      selected = selected,
                      onClick = { navigateToTab(tab) },
                      icon = {
                        if (tab == MyDayTab.INBOX && pendingInboxCount > 0) {
                          BadgedBox(badge = { Badge { Text(pendingInboxCount.toString()) } }) {
                            Icon(
                              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                              contentDescription = tab.label,
                            )
                          }
                        } else {
                          Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                          )
                        }
                      },
                      label = { Text(tab.label) },
                      modifier = Modifier.testTag("nav_tab_${tab.route}"),
                    )
                  }
                }
              }

              NavHost(
                navController = navController,
                startDestination = MyDayTab.TODAY.route,
                modifier = Modifier.weight(1f),
              ) {
                composable(MyDayTab.TODAY.route) {
                  TodayScreen(
                    appState = state.appState,
                    currentMinuteOfDay = state.currentMinuteOfDayIst,
                    onToggleItem = viewModel::toggleTodayItem,
                    onAddNewClick = { sheetTarget = AddEditSheetTarget.NewItem(initialIsHabit = true) },
                    onQuickAddHabit = viewModel::quickAddHabit,
                  )
                }
                composable(MyDayTab.HABITS.route) {
                  HabitsScreen(
                    appState = state.appState,
                    onAddNewClick = { sheetTarget = AddEditSheetTarget.NewItem(initialIsHabit = true) },
                    onEditHabit = { habit -> sheetTarget = AddEditSheetTarget.EditHabit(habit) },
                    onDeleteHabit = viewModel::deleteHabit,
                    onEditTodo = { todo -> sheetTarget = AddEditSheetTarget.EditTodo(todo) },
                    onDeleteTodo = viewModel::deleteTodo,
                  )
                }
                composable(MyDayTab.ACADEMICS.route) {
                  AcademicsScreen(
                    appState = state.appState,
                    onSaveClassSlot = viewModel::saveClassSlot,
                    onDeleteClassSlot = viewModel::deleteClassSlot,
                    onSaveAttendanceSubject = viewModel::saveAttendanceSubject,
                    onDeleteAttendanceSubject = viewModel::deleteAttendanceSubject,
                    onLogAttendance = viewModel::logAttendance,
                    onUndoAttendance = viewModel::undoLatestAttendanceLog,
                    onOpenBatteryHelp = { navController.navigate(ROUTE_BATTERY_HELP) },
                  )
                }
                composable(MyDayTab.INBOX.route) {
                  InboxScreen(
                    appState = state.appState,
                    shareFeedback = shareFeedback,
                    onDismissShareFeedback = viewModel::clearShareFeedback,
                    onAddWatchedGroup = viewModel::addWatchedGroup,
                    onRemoveWatchedGroup = viewModel::removeWatchedGroup,
                    onToggleGeminiParsing = viewModel::updateGeminiParsingEnabled,
                    onConfirmInboxItem = viewModel::confirmInboxItem,
                    onIgnoreInboxItem = viewModel::ignoreInboxItem,
                    onDeleteInboxItem = viewModel::deleteInboxItem,
                    onOpenTestMessageScreen = {
                      viewModel.resetTestParserState()
                      navController.navigate(ROUTE_TEST_WHATSAPP)
                    },
                  )
                }
                composable(MyDayTab.PROFILE.route) {
                  ProfileScreen(
                    appState = state.appState,
                    onUpdateProfile = viewModel::updateProfile,
                    onUpdateThemeMode = viewModel::updateThemeMode,
                    onUpdateClassReminders = viewModel::updateClassReminderSettings,
                    onOpenBatteryHelp = { navController.navigate(ROUTE_BATTERY_HELP) },
                  )
                }
                composable(ROUTE_BATTERY_HELP) {
                  BatteryHelpScreen(
                    onBack = { navController.popBackStack() },
                  )
                }
                composable(ROUTE_TEST_WHATSAPP) {
                  TestWhatsAppMessageScreen(
                    today = state.appState.today,
                    geminiEnabled = state.appState.profile.geminiParsingEnabled,
                    testParserState = testParserState,
                    onEnableGemini = { viewModel.updateGeminiParsingEnabled(true) },
                    onRunParser = viewModel::runTestMessageParser,
                    onAddResultToInbox = viewModel::addTestResultToInbox,
                    onBack = { navController.popBackStack() },
                  )
                }
              }
            }
          }
        }

        // Add / Edit Habit or Task Bottom Sheet
        sheetTarget?.let { target ->
          AddEditHabitTaskSheet(
            target = target,
            today = state.appState.today,
            onDismiss = { sheetTarget = null },
            onSaveHabit = { id, title, note, category, repeatDaysMask, hour, minute ->
              viewModel.saveHabit(id, title, note, category, repeatDaysMask, hour, minute)
              sheetTarget = null
            },
            onSaveTodo = { id, title, note, dueDate, hour, minute ->
              viewModel.saveTodo(id, title, note, dueDate, hour, minute)
              sheetTarget = null
            },
          )
        }

        // Milestone Celebration Animation Dialog
        state.appState.streakSummary.pendingCelebrationMilestone?.let { milestone ->
          MilestoneCelebrationDialog(
            milestoneDays = milestone,
            onDismiss = { viewModel.dismissMilestoneCelebration(milestone) },
          )
        }
      }
    }
  }
}
