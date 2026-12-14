package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.R

class SmallStreakWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val snapshot = WidgetDataProvider.loadSnapshot(context)
    provideContent {
      SmallStreakContent(snapshot)
    }
  }

  @Composable
  private fun SmallStreakContent(snapshot: WidgetSnapshot) {
    val summary = snapshot.streakSummary
    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(R.dimen.widget_corner_radius)
        .background(WidgetColors.surface)
        .clickable(actionStartActivity<MainActivity>())
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalAlignment = Alignment.Start,
    ) {
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_flame),
          contentDescription = "Streak flame",
          colorFilter = ColorFilter.tint(
            if (summary.currentStreak > 0 || summary.isTodayComplete) {
              WidgetColors.flame
            } else {
              WidgetColors.onSurfaceMuted
            },
          ),
          modifier = GlanceModifier.size(20.dp),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        if (summary.shieldsAvailable > 0) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              provider = ImageProvider(R.drawable.ic_widget_shield),
              contentDescription = "Shields",
              colorFilter = ColorFilter.tint(WidgetColors.shield),
              modifier = GlanceModifier.size(13.dp),
            )
            Spacer(modifier = GlanceModifier.width(2.dp))
            Text(
              text = "${summary.shieldsAvailable}",
              style = TextStyle(
                color = WidgetColors.shield,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
        }
      }

      Spacer(modifier = GlanceModifier.defaultWeight())

      Text(
        text = "${summary.currentStreak}",
        style = TextStyle(
          color = WidgetColors.onSurface,
          fontSize = 32.sp,
          fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
      )
      Text(
        text = "din streak",
        style = TextStyle(
          color = WidgetColors.onSurfaceMuted,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        ),
        maxLines = 1,
      )

      Spacer(modifier = GlanceModifier.height(6.dp))

      val footerText = when {
        summary.isTodayRestDay -> "Rest day"
        summary.isTodayComplete -> "Aaj done"
        else -> "${summary.todayCompletedCount}/${summary.todayScheduledCount} done"
      }
      Text(
        text = footerText,
        style = TextStyle(
          color = if (summary.isTodayComplete) WidgetColors.success else WidgetColors.onSurfaceMuted,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
        ),
        maxLines = 1,
      )
    }
  }
}

class SmallStreakWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = SmallStreakWidget()

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    MidnightWidgetScheduler.scheduleAll(context)
  }
}
