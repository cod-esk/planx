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
import androidx.glance.layout.Box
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
import com.example.core.time.formatCountdownMinutes
import com.example.core.time.formatTime12Hr

class ScheduleWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val snapshot = WidgetDataProvider.loadSnapshot(context)
    provideContent {
      ScheduleWidgetContent(snapshot)
    }
  }

  @Composable
  private fun ScheduleWidgetContent(snapshot: WidgetSnapshot) {
    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(R.dimen.widget_corner_radius)
        .background(WidgetColors.surface)
        .clickable(actionStartActivity<MainActivity>())
        .padding(14.dp),
    ) {
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_school),
          contentDescription = "Classes",
          colorFilter = ColorFilter.tint(WidgetColors.onSurface),
          modifier = GlanceModifier.size(16.dp),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
          text = "Agli Classes",
          style = TextStyle(
            color = WidgetColors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
          text = snapshot.today.formatWithWeekday(),
          style = TextStyle(
            color = WidgetColors.onSurfaceMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
          ),
        )
      }

      Spacer(modifier = GlanceModifier.height(8.dp))
      Box(
        modifier = GlanceModifier
          .fillMaxWidth()
          .height(1.dp)
          .background(WidgetColors.divider),
      ) {}
      Spacer(modifier = GlanceModifier.height(6.dp))

      if (snapshot.nextClasses.isEmpty()) {
        Column(
          modifier = GlanceModifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalAlignment = Alignment.Start,
        ) {
          Text(
            text = "Aaj koi upcoming class nahi",
            style = TextStyle(
              color = WidgetColors.onSurface,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            ),
          )
          Spacer(modifier = GlanceModifier.height(2.dp))
          Text(
            text = "BEU Timetable Phase 3 mein add hoga",
            style = TextStyle(
              color = WidgetColors.onSurfaceMuted,
              fontSize = 11.sp,
            ),
          )
        }
      } else {
        Column(modifier = GlanceModifier.fillMaxSize()) {
          snapshot.nextClasses.forEach { slot ->
            val startHour = slot.startMinuteOfDay / 60
            val startMin = slot.startMinuteOfDay % 60
            val isOngoing = snapshot.currentMinuteOfDay in slot.startMinuteOfDay until slot.endMinuteOfDay
            val minsLeft = slot.startMinuteOfDay - snapshot.currentMinuteOfDay
            val rightMeta = listOfNotNull(
              slot.room.takeIf { it.isNotBlank() }?.let { "Rm $it" },
              if (isOngoing) "LIVE" else formatCountdownMinutes(minsLeft),
            ).joinToString(" · ")

            Row(
              modifier = GlanceModifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = formatTime12Hr(startHour, startMin),
                style = TextStyle(
                  color = WidgetColors.onSurfaceMuted,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
              )
              Spacer(modifier = GlanceModifier.width(8.dp))
              Text(
                text = slot.subject,
                style = TextStyle(
                  color = WidgetColors.onSurface,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
              )
              Spacer(modifier = GlanceModifier.width(6.dp))
              Text(
                text = rightMeta,
                style = TextStyle(
                  color = if (isOngoing) WidgetColors.success else WidgetColors.onSurfaceMuted,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    MidnightWidgetScheduler.scheduleAll(context)
  }
}
