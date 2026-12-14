package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.time.IstDate
import com.example.core.time.RepeatDaysMask
import com.example.data.local.entity.DailyStreakRecordEntity
import com.example.data.local.entity.DayStatus
import com.example.domain.StreakEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors

@Composable
fun CalendarHeatmapCard(
  today: IstDate,
  streakRecords: Map<String, DailyStreakRecordEntity>,
  todaySummary: StreakEngine.LiveStreakSummary,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  var displayedMonth by remember(today.year, today.month) {
    mutableStateOf(today.firstDayOfMonth())
  }
  var selectedDate by remember(today) { mutableStateOf(today) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("calendar_heatmap_card"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, extended.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Streak Calendar",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${displayedMonth.monthFullName()} ${displayedMonth.year}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { displayedMonth = displayedMonth.plusMonths(-1) },
            modifier = Modifier.testTag("heatmap_prev_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = "Previous month",
            )
          }
          IconButton(
            onClick = { displayedMonth = displayedMonth.plusMonths(1) },
            modifier = Modifier.testTag("heatmap_next_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Next month",
            )
          }
        }
      }

      // Weekday header Mon..Sun
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        RepeatDaysMask.DAY_LABELS.forEach { label ->
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      val daysInMonth = displayedMonth.daysInMonth()
      val leadingEmpty = displayedMonth.dayOfWeek - 1 // Mon=1 -> 0 empty
      val totalCells = leadingEmpty + daysInMonth
      val rowCount = (totalCells + 6) / 7

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (rowIndex in 0 until rowCount) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            for (colIndex in 0 until 7) {
              val cellIndex = rowIndex * 7 + colIndex
              val dayNum = cellIndex - leadingEmpty + 1
              if (dayNum < 1 || dayNum > daysInMonth) {
                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
              } else {
                val cellDate = IstDate(displayedMonth.year, displayedMonth.month, dayNum)
                val cellIso = cellDate.toIsoString()
                val record = streakRecords[cellIso]
                val isToday = cellDate == today
                val isFuture = cellDate > today
                val isSelected = cellDate == selectedDate

                val (bgColor, textColor, isShielded) = when {
                  isFuture -> Triple(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    false,
                  )
                  isToday -> when {
                    todaySummary.isTodayComplete -> Triple(extended.flame, Color.White, false)
                    todaySummary.todayCompletedCount > 0 -> Triple(
                      extended.flameContainer,
                      extended.flame,
                      false,
                    )
                    else -> Triple(
                      MaterialTheme.colorScheme.surfaceVariant,
                      MaterialTheme.colorScheme.onSurface,
                      false,
                    )
                  }
                  record?.status == DayStatus.COMPLETED -> Triple(extended.flame, Color.White, false)
                  record?.status == DayStatus.SHIELDED -> Triple(extended.shield, Color.White, true)
                  record?.status == DayStatus.MISSED -> Triple(
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    MaterialTheme.colorScheme.onErrorContainer,
                    false,
                  )
                  else -> Triple(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    false,
                  )
                }

                Box(
                  modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .then(
                      if (isSelected) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                      } else if (isToday) {
                        Modifier.border(1.5.dp, extended.flame, RoundedCornerShape(10.dp))
                      } else {
                        Modifier
                      },
                    )
                    .clickable(enabled = !isFuture) { selectedDate = cellDate },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "$dayNum",
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = textColor,
                  )
                  if (isShielded) {
                    Icon(
                      imageVector = Icons.Filled.Shield,
                      contentDescription = "Shield used",
                      tint = Color.White.copy(alpha = 0.85f),
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(10.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Legend Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LegendDot(color = extended.flame, label = "Done")
        LegendDot(color = extended.shield, label = "Shield")
        LegendDot(color = MaterialTheme.colorScheme.errorContainer, label = "Missed")
        LegendDot(color = MaterialTheme.colorScheme.surfaceVariant, label = "Rest")
      }

      // Selected day summary bar
      val selIso = selectedDate.toIsoString()
      val selRecord = streakRecords[selIso]
      val detailMessage = when {
        selectedDate == today -> {
          if (todaySummary.isTodayRestDay) {
            "Aaj (${selectedDate.formatReadable()}): Rest day — koi kaam scheduled nahi."
          } else {
            "Aaj (${selectedDate.formatReadable()}): ${todaySummary.todayCompletedCount}/${todaySummary.todayScheduledCount} done • Streak ${todaySummary.currentStreak} din"
          }
        }
        selRecord == null -> "${selectedDate.formatReadable()}: Koi record nahi (install se pehle ya rest day)."
        selRecord.status == DayStatus.COMPLETED ->
          "${selectedDate.formatReadable()}: ${selRecord.completedCount}/${selRecord.scheduledCount} done • Streak ${selRecord.streakAfterDay} din"
        selRecord.status == DayStatus.SHIELDED ->
          "${selectedDate.formatReadable()}: ${selRecord.completedCount}/${selRecord.scheduledCount} • Shield ne streak bachayi (${selRecord.streakAfterDay} din)"
        selRecord.status == DayStatus.MISSED ->
          "${selectedDate.formatReadable()}: ${selRecord.completedCount}/${selRecord.scheduledCount} • Missed (Streak reset)"
        else ->
          "${selectedDate.formatReadable()}: Rest day — Streak safe (${selRecord.streakAfterDay} din)"
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = detailMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
