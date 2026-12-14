package com.example.core.time

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * Timezone-locked date/time helper for Asia/Kolkata (IST, UTC+05:30).
 * Compatible with Android minSdk 24+ without requiring core library desugaring.
 */
object IstZone {
  val timeZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

  fun calendar(millis: Long = System.currentTimeMillis()): GregorianCalendar {
    return GregorianCalendar(timeZone, Locale.ENGLISH).apply {
      timeInMillis = millis
    }
  }
}

interface IstClock {
  fun nowMillis(): Long

  fun today(): IstDate = IstDate.fromMillis(nowMillis())

  fun currentMinuteOfDay(): Int {
    val cal = IstZone.calendar(nowMillis())
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
  }

  fun millisUntilNextMidnightIst(): Long {
    val now = nowMillis()
    val cal = IstZone.calendar(now).apply {
      add(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 50)
    }
    return (cal.timeInMillis - now).coerceAtLeast(1000L)
  }
}

object SystemIstClock : IstClock {
  override fun nowMillis(): Long = System.currentTimeMillis()
}

/**
 * Represents a calendar date in Asia/Kolkata (IST).
 * dayOfWeek uses ISO convention: 1 = Monday .. 7 = Sunday.
 */
data class IstDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
) : Comparable<IstDate> {

  fun toIsoString(): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

  fun toCalendar(): GregorianCalendar {
    return GregorianCalendar(IstZone.timeZone, Locale.ENGLISH).apply {
      clear()
      set(year, month - 1, day, 12, 0, 0)
    }
  }

  /**
   * 1 = Monday, 2 = Tuesday, ..., 7 = Sunday
   */
  val dayOfWeek: Int
    get() {
      return when (toCalendar().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
      }
    }

  fun plusDays(days: Int): IstDate {
    val cal = toCalendar().apply { add(Calendar.DAY_OF_MONTH, days) }
    return IstDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun minusDays(days: Int): IstDate = plusDays(-days)

  fun daysInMonth(): Int = toCalendar().getActualMaximum(Calendar.DAY_OF_MONTH)

  fun firstDayOfMonth(): IstDate = IstDate(year, month, 1)

  fun plusMonths(months: Int): IstDate {
    val cal = firstDayOfMonth().toCalendar().apply { add(Calendar.MONTH, months) }
    return IstDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = 1,
    )
  }

  fun monthShortName(): String = MONTH_SHORT[month - 1]

  fun monthFullName(): String = MONTH_FULL[month - 1]

  fun dayShortName(): String = DAY_SHORT[dayOfWeek - 1]

  fun dayFullName(): String = DAY_FULL[dayOfWeek - 1]

  fun formatReadable(): String = "$day ${monthShortName()} $year"

  fun formatWithWeekday(): String = "${dayFullName()}, $day ${monthShortName()}"

  override fun compareTo(other: IstDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  companion object {
    private val MONTH_SHORT = listOf(
      "Jan", "Feb", "Mar", "Apr", "May", "Jun",
      "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )
    private val MONTH_FULL = listOf(
      "January", "February", "March", "April", "May", "June",
      "July", "August", "September", "October", "November", "December",
    )
    private val DAY_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val DAY_FULL = listOf(
      "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday",
    )

    fun fromMillis(millis: Long): IstDate {
      val cal = IstZone.calendar(millis)
      return IstDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun fromIsoString(iso: String): IstDate {
      val parts = iso.split("-")
      require(parts.size == 3) { "Invalid ISO date: $iso" }
      return IstDate(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
    }
  }
}

object RepeatDaysMask {
  const val ALL_DAYS: Int = 0b1111111
  const val WEEKDAYS: Int = 0b0011111
  const val WEEKENDS: Int = 0b1100000

  val DAY_LABELS = listOf("M", "T", "W", "T", "F", "S", "S")
  val DAY_SHORT_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

  fun contains(mask: Int, dayOfWeek: Int): Boolean {
    val bit = 1 shl (dayOfWeek - 1)
    return (mask and bit) != 0
  }

  fun toggle(mask: Int, dayOfWeek: Int): Int {
    val bit = 1 shl (dayOfWeek - 1)
    return mask xor bit
  }

  fun formatSummary(mask: Int): String {
    if (mask == ALL_DAYS) return "Rozana"
    if (mask == WEEKDAYS) return "Mon–Fri"
    if (mask == WEEKENDS) return "Sat–Sun"
    if (mask == 0) return "Koi din nahi"
    return (1..7)
      .filter { contains(mask, it) }
      .joinToString(", ") { DAY_SHORT_NAMES[it - 1] }
  }
}

fun formatTime12Hr(hour: Int, minute: Int): String {
  val period = if (hour < 12) "AM" else "PM"
  val h12 = when {
    hour == 0 -> 12
    hour > 12 -> hour - 12
    else -> hour
  }
  return String.format(Locale.US, "%02d:%02d %s", h12, minute, period)
}

fun formatCountdownMinutes(minutesRemaining: Int): String {
  if (minutesRemaining <= 0) return "Abhi shuru!"
  val hrs = minutesRemaining / 60
  val mins = minutesRemaining % 60
  return when {
    hrs > 0 && mins > 0 -> "${hrs}h ${mins}m baaki"
    hrs > 0 -> "${hrs}h baaki"
    else -> "${mins}m baaki"
  }
}
