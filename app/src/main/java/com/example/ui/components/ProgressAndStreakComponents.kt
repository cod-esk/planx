package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.time.formatCountdownMinutes
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.TodayClassEntity
import com.example.domain.StreakEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors

@Composable
fun AnimatedProgressRing(
  completed: Int,
  total: Int,
  isRestDay: Boolean,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  val targetProgress = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = targetProgress,
    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
    label = "progress_ring",
  )

  val isComplete = total > 0 && completed >= total
  val trackColor = MaterialTheme.colorScheme.outlineVariant
  val arcColor by animateColorAsState(
    targetValue = if (isComplete) extended.success else extended.flame,
    animationSpec = tween(durationMillis = 280),
    label = "arc_color",
  )

  Box(
    modifier = modifier
      .size(88.dp)
      .testTag("today_progress_ring"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(82.dp)) {
      val strokeWidth = 6.dp.toPx()
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
      if (animatedProgress > 0f) {
        drawArc(
          color = arcColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      if (isRestDay) {
        Text(
          text = "REST",
          style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        AnimatedContent(
          targetState = "$completed/$total",
          transitionSpec = {
            (slideInVertically { it / 3 } + fadeIn(tween(180)))
              .togetherWith(slideOutVertically { -it / 3 } + fadeOut(tween(140)))
          },
          label = "progress_fraction",
        ) { fraction ->
          Text(
            text = fraction,
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = if (isComplete) extended.success else MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = "done",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun StreakHeroCard(
  streakSummary: StreakEngine.LiveStreakSummary,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  val borderColor by animateColorAsState(
    targetValue = if (streakSummary.isTodayComplete) {
      extended.flame.copy(alpha = 0.5f)
    } else {
      extended.cardBorder
    },
    animationSpec = tween(300),
    label = "streak_border",
  )

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("streak_hero_card"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, borderColor),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      AnimatedProgressRing(
        completed = streakSummary.todayCompletedCount,
        total = streakSummary.todayScheduledCount,
        isRestDay = streakSummary.isTodayRestDay,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = "Streak flame",
            tint = if (streakSummary.currentStreak > 0 || streakSummary.isTodayComplete) {
              extended.flame
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            },
            modifier = Modifier.size(20.dp),
          )

          AnimatedContent(
            targetState = streakSummary.currentStreak,
            transitionSpec = {
              (slideInVertically { it / 2 } + fadeIn(tween(200)))
                .togetherWith(slideOutVertically { -it / 2 } + fadeOut(tween(150)))
            },
            label = "streak_number",
          ) { streak ->
            Text(
              text = "$streak din streak",
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
              ),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Best ${streakSummary.bestStreak}d",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "·",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            repeat(StreakEngine.MAX_SHIELDS) { index ->
              val active = index < streakSummary.shieldsAvailable
              Icon(
                imageVector = if (active) Icons.Filled.Shield else Icons.Outlined.Shield,
                contentDescription = if (active) "Active streak shield" else "Empty shield slot",
                tint = if (active) extended.shield else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(13.dp),
              )
            }
            Text(
              text = "${streakSummary.shieldsAvailable}/${StreakEngine.MAX_SHIELDS}",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              color = if (streakSummary.shieldsAvailable > 0) extended.shield else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        val statusText = when {
          streakSummary.isTodayRestDay -> "Rest day — streak safe rahegi"
          streakSummary.isTodayComplete -> "Aaj ka target poora hua"
          else -> {
            val remaining = streakSummary.todayScheduledCount - streakSummary.todayCompletedCount
            "$remaining baaki · 12 AM IST se pehle"
          }
        }
        Text(
          text = statusText,
          style = MaterialTheme.typography.bodySmall,
          color = if (streakSummary.isTodayComplete) extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun NextClassCard(
  todayClasses: List<TodayClassEntity>,
  currentMinuteOfDay: Int,
  modifier: Modifier = Modifier,
) {
  val extended = LocalMyDayColors.current
  val ongoingClass = todayClasses.firstOrNull {
    currentMinuteOfDay in it.startMinuteOfDay until it.endMinuteOfDay
  }
  val upcomingClass = todayClasses.firstOrNull { it.startMinuteOfDay >= currentMinuteOfDay }
  val targetClass = ongoingClass ?: upcomingClass

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("next_class_card"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.School,
        contentDescription = "Next class",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )

      if (targetClass != null) {
        val startHour = targetClass.startMinuteOfDay / 60
        val startMin = targetClass.startMinuteOfDay % 60
        val minsLeft = targetClass.startMinuteOfDay - currentMinuteOfDay

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = targetClass.subject,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val details = listOfNotNull(
            formatTime12Hr(startHour, startMin),
            targetClass.room.takeIf { it.isNotBlank() }?.let { "Room $it" },
            targetClass.teacher.takeIf { it.isNotBlank() },
          ).joinToString(" · ")
          Text(
            text = details,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (ongoingClass != null) extended.successContainer else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (ongoingClass != null) "LIVE" else formatCountdownMinutes(minsLeft),
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
            ),
            color = if (ongoingClass != null) extended.success else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
          )
        }
      } else {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (todayClasses.isEmpty()) "Koi upcoming class nahi" else "Aaj ki classes khatam",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (todayClasses.isEmpty()) {
              "Timetable Phase 3 mein aayega"
            } else {
              "Self-study aur habits pe focus karo"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
