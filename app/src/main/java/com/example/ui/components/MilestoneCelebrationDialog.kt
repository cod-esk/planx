package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMyDayColors

@Composable
fun MilestoneCelebrationDialog(
  milestoneDays: Int,
  onDismiss: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  val badgeScale = remember { Animatable(0.84f) }
  val badgeAlpha = remember { Animatable(0f) }
  val ringExpand = remember { Animatable(0f) }

  LaunchedEffect(milestoneDays) {
    badgeAlpha.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
  }
  LaunchedEffect(milestoneDays) {
    badgeScale.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
  }
  LaunchedEffect(milestoneDays) {
    ringExpand.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
  }

  val (title, subtitle) = when (milestoneDays) {
    7 -> "7 Din Streak" to "Ek hafta lagatar consistency. Aise hi lage raho."
    30 -> "30 Din Streak" to "Ek poora mahina complete. Ab yeh routine ban chuka hai."
    100 -> "100 Din Streak" to "Century poori hui. Top-tier discipline."
    200 -> "200 Din Streak" to "200 din bina ruke — solid focus."
    365 -> "365 Din Streak" to "Poore ek saal ki consistency."
    else -> "$milestoneDays Din Milestone" to "Kamaal ka dedication."
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(0.75.dp, extended.cardBorder),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("milestone_celebration_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier.size(124.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val t = ringExpand.value
            if (t < 1f) {
              val radius = (size.minDimension * 0.34f) + (size.minDimension * 0.14f * t)
              drawCircle(
                color = extended.gold.copy(alpha = (1f - t) * 0.45f),
                radius = radius,
                center = Offset(size.width / 2f, size.height / 2f),
                style = Stroke(width = 1.5.dp.toPx()),
              )
            }
          }

          Box(
            modifier = Modifier
              .size(84.dp)
              .scale(badgeScale.value)
              .alpha(badgeAlpha.value)
              .clip(CircleShape)
              .background(extended.goldContainer),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Outlined.EmojiEvents,
                contentDescription = "$milestoneDays days milestone",
                tint = extended.gold,
                modifier = Modifier.size(26.dp),
              )
              Text(
                text = "$milestoneDays",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = extended.gold,
              )
            }
          }
        }

        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("dismiss_celebration_button"),
        ) {
          Text("Continue")
        }
      }
    }
  }
}
