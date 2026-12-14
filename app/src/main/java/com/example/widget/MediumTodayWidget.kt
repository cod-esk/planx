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
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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

private val KEY_ITEM_TYPE = ActionParameters.Key<String>("item_type")
private val KEY_ITEM_ID = ActionParameters.Key<Long>("item_id")

class ToggleWidgetItemAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val type = parameters[KEY_ITEM_TYPE] ?: return
    val id = parameters[KEY_ITEM_ID] ?: return
    WidgetDataProvider.toggleItemFromWidget(context, type, id)
  }
}

class MediumTodayWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val snapshot = WidgetDataProvider.loadSnapshot(context)
    provideContent {
      MediumTodayContent(snapshot)
    }
  }

  @Composable
  private fun MediumTodayContent(snapshot: WidgetSnapshot) {
    val summary = snapshot.streakSummary

    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(R.dimen.widget_corner_radius)
        .background(WidgetColors.surface)
        .padding(14.dp),
    ) {
      // Header bar: Streak + Today Progress
      Row(
        modifier = GlanceModifier
          .fillMaxWidth()
          .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(R.drawable.ic_widget_flame),
          contentDescription = "Streak",
          colorFilter = ColorFilter.tint(
            if (summary.currentStreak > 0 || summary.isTodayComplete) {
              WidgetColors.flame
            } else {
              WidgetColors.onSurfaceMuted
            },
          ),
          modifier = GlanceModifier.size(16.dp),
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(
          text = "${summary.currentStreak}d",
          style = TextStyle(
            color = WidgetColors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
          text = "·",
          style = TextStyle(color = WidgetColors.onSurfaceMuted, fontSize = 14.sp),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
          text = "Aaj",
          style = TextStyle(
            color = WidgetColors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
          ),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())

        val progressLabel = when {
          summary.isTodayRestDay -> "Rest day"
          else -> "${summary.todayCompletedCount}/${summary.todayScheduledCount} done"
        }
        Text(
          text = progressLabel,
          style = TextStyle(
            color = if (summary.isTodayComplete) WidgetColors.success else WidgetColors.onSurfaceMuted,
            fontSize = 12.sp,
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

      if (snapshot.pendingItems.isEmpty()) {
        Column(
          modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalAlignment = Alignment.Start,
        ) {
          val emptyTitle = when {
            summary.isTodayComplete -> "Sab complete! Aaj ki streak pakki."
            summary.isTodayRestDay -> "Aaj koi habit ya task scheduled nahi."
            else -> "Koi pending item nahi."
          }
          Text(
            text = emptyTitle,
            style = TextStyle(
              color = if (summary.isTodayComplete) WidgetColors.success else WidgetColors.onSurface,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            ),
            maxLines = 2,
          )
          Spacer(modifier = GlanceModifier.height(2.dp))
          Text(
            text = "MyDay kholne ke liye tap karo",
            style = TextStyle(
              color = WidgetColors.onSurfaceMuted,
              fontSize = 11.sp,
            ),
          )
        }
      } else {
        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
          items(
            items = snapshot.pendingItems,
            itemId = { item -> item.type.ordinal * 1_000_000L + item.id },
          ) { item ->
            Row(
              modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(
                  actionRunCallback<ToggleWidgetItemAction>(
                    actionParametersOf(
                      KEY_ITEM_TYPE to item.type.name,
                      KEY_ITEM_ID to item.id,
                    ),
                  ),
                )
                .padding(vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Image(
                provider = ImageProvider(R.drawable.ic_widget_checkbox_unchecked),
                contentDescription = "Mark ${item.title} complete",
                modifier = GlanceModifier.size(18.dp),
              )
              Spacer(modifier = GlanceModifier.width(8.dp))
              Text(
                text = item.title,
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
                text = item.meta,
                style = TextStyle(
                  color = WidgetColors.onSurfaceMuted,
                  fontSize = 11.sp,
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

class MediumTodayWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = MediumTodayWidget()

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    MidnightWidgetScheduler.scheduleAll(context)
  }
}
