package com.example.widget

import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.unit.ColorProvider
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceVariant
import com.example.ui.theme.DarkOutlineVariant
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.FlameDark
import com.example.ui.theme.FlameLight
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightOnSurface
import com.example.ui.theme.LightOnSurfaceVariant
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceVariant
import com.example.ui.theme.ShieldDark
import com.example.ui.theme.ShieldLight
import com.example.ui.theme.SuccessDark
import com.example.ui.theme.SuccessLight

object WidgetColors {
  val surface: ColorProvider = DayNightColorProvider(day = LightSurface, night = DarkSurface)
  val surfaceSubtle: ColorProvider = DayNightColorProvider(day = LightSurfaceVariant, night = DarkSurfaceVariant)
  val background: ColorProvider = DayNightColorProvider(day = LightBackground, night = DarkBackground)
  val onSurface: ColorProvider = DayNightColorProvider(day = LightOnSurface, night = DarkOnSurface)
  val onSurfaceMuted: ColorProvider = DayNightColorProvider(day = LightOnSurfaceVariant, night = DarkOnSurfaceVariant)
  val divider: ColorProvider = DayNightColorProvider(day = LightOutlineVariant, night = DarkOutlineVariant)
  val flame: ColorProvider = DayNightColorProvider(day = FlameLight, night = FlameDark)
  val shield: ColorProvider = DayNightColorProvider(day = ShieldLight, night = ShieldDark)
  val success: ColorProvider = DayNightColorProvider(day = SuccessLight, night = SuccessDark)
}
