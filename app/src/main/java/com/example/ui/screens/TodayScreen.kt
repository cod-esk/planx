package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.HabitCategory
import com.example.domain.MyDayAppState
import com.example.domain.TodayChecklistItem
import com.example.ui.components.NextClassCard
import com.example.ui.components.StreakHeroCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
  appState: MyDayAppState,
  currentMinuteOfDay: Int,
  onToggleItem: (TodayChecklistItem) -> Unit,
  onAddNewClick: () -> Unit,
  onQuickAddHabit: (String, HabitCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  val greeting = when {
    currentMinuteOfDay < 12 * 60 -> "Subah Bakhair"
    currentMinuteOfDay < 17 * 60 -> "Namaste"
    else -> "Shubh Sandhya"
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddNewClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(
          defaultElevation = 2.dp,
          pressedElevation = 4.dp,
        ),
        modifier = Modifier.testTag("today_add_fab"),
      ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = "Add habit or task")
      }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Minimal Editorial Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = appState.today.formatWithWeekday().uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "$greeting, ${appState.profile.name}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${appState.profile.branch} · Sem ${appState.profile.semester}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Streak + Progress Ring Card
        item {
          StreakHeroCard(streakSummary = appState.streakSummary)
        }

        // Next Class Card
        item {
          NextClassCard(
            todayClasses = appState.todayClasses,
            currentMinuteOfDay = currentMinuteOfDay,
          )
        }

        // Section Header
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Aaj ka Plan",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            val total = appState.todayItems.size
            val done = appState.todayItems.count { it.isCompleted }
            if (total > 0) {
              Text(
                text = "$done/$total",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (appState.todayItems.isEmpty()) {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("today_empty_card"),
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(0.75.dp, extended.cardBorder),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_today_empty_1797232010448),
                  contentDescription = "Morning study desk illustration",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp)),
                )
                Text(
                  text = "Aaj ke liye kuch scheduled nahi hai",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Naya kaam add karo ya quick-start se shuru karo:",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf(
                    "DSA 1 Problem" to HabitCategory.CODING,
                    "Notes Revise 30m" to HabitCategory.STUDY,
                    "3L Paani" to HabitCategory.HEALTH,
                    "GATE PYQ" to HabitCategory.STUDY,
                  ).forEach { (preset, cat) ->
                    AssistChip(
                      onClick = { onQuickAddHabit(preset, cat) },
                      label = { Text("+ $preset") },
                    )
                  }
                }
              }
            }
          }
        } else {
          // Single unified checklist container with hairline dividers
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(0.75.dp, extended.cardBorder),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                appState.todayItems.forEachIndexed { index, item ->
                  TodayChecklistRow(
                    item = item,
                    onToggle = { onToggleItem(item) },
                  )
                  if (index < appState.todayItems.lastIndex) {
                    HorizontalDivider(
                      thickness = 0.5.dp,
                      color = extended.cardBorder,
                      modifier = Modifier.padding(start = 52.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TodayChecklistRow(
  item: TodayChecklistItem,
  onToggle: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  val checkBg by animateColorAsState(
    targetValue = if (item.isCompleted) extended.success else Color.Transparent,
    animationSpec = tween(180),
    label = "check_bg",
  )
  val checkScale by animateFloatAsState(
    targetValue = if (item.isCompleted) 1f else 0.92f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
    label = "check_scale",
  )
  val contentAlpha by animateFloatAsState(
    targetValue = if (item.isCompleted) 0.52f else 1f,
    animationSpec = tween(180),
    label = "content_alpha",
  )

  val typeLabel = when (item) {
    is TodayChecklistItem.HabitItem -> item.habit.category.displayLabel
    is TodayChecklistItem.TodoItem -> "To-Do"
    is TodayChecklistItem.ClassItem -> "Class"
  }
  val timeStr = if (item.reminderHour != null && item.reminderMinute != null) {
    formatTime12Hr(item.reminderHour!!, item.reminderMinute!!)
  } else {
    null
  }
  val metaLine = listOfNotNull(
    typeLabel,
    timeStr,
    item.subtitle.takeIf { it.isNotBlank() },
  ).joinToString(" · ")

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onToggle)
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("today_item_${item.itemKey}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .scale(checkScale)
        .clip(RoundedCornerShape(7.dp))
        .background(checkBg)
        .then(
          if (!item.isCompleted) {
            Modifier.border(
              width = 1.5.dp,
              color = MaterialTheme.colorScheme.outline,
              shape = RoundedCornerShape(7.dp),
            )
          } else {
            Modifier
          },
        )
        .testTag("today_check_${item.itemKey}"),
      contentAlignment = Alignment.Center,
    ) {
      if (item.isCompleted) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = "Completed",
          tint = Color.White,
          modifier = Modifier.size(14.dp),
        )
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .alpha(contentAlpha),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = item.title,
        style = MaterialTheme.typography.bodyLarge.copy(
          fontWeight = FontWeight.Medium,
          textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = metaLine,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (item is TodayChecklistItem.HabitItem && item.streakInfo.currentStreak > 0) {
      Text(
        text = "${item.streakInfo.currentStreak}d",
        style = MaterialTheme.typography.labelMedium.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
        ),
        color = extended.flame,
      )
    }
  }
}
