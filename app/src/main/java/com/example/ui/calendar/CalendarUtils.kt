package com.example.ui.calendar

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import com.example.data.model.HangoutEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class DayKey(
    val year: Int,
    val monthZeroBased: Int,
    val dayOfMonth: Int,
) : Comparable<DayKey> {
    override fun compareTo(other: DayKey): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (monthZeroBased != other.monthZeroBased) return monthZeroBased.compareTo(other.monthZeroBased)
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    fun storageKey(): String = "$year-${monthZeroBased + 1}-$dayOfMonth"
}

fun todayDayKey(): DayKey = dayKeyFromMillis(System.currentTimeMillis())

fun dayKeyFromMillis(millis: Long): DayKey {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return DayKey(
        year = cal.get(Calendar.YEAR),
        monthZeroBased = cal.get(Calendar.MONTH),
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
    )
}

fun utcPickerMillisToDayKey(utcMillis: Long): DayKey {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return DayKey(
        year = cal.get(Calendar.YEAR),
        monthZeroBased = cal.get(Calendar.MONTH),
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
    )
}

fun dayKeyToUtcPickerMillis(day: DayKey): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(day.year, day.monthZeroBased, day.dayOfMonth, 0, 0, 0)
    }
    return cal.timeInMillis
}

fun millisFromDayAndTime(day: DayKey, hour24: Int, minute: Int): Long {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, day.year)
        set(Calendar.MONTH, day.monthZeroBased)
        set(Calendar.DAY_OF_MONTH, day.dayOfMonth)
        set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun addDays(day: DayKey, days: Int): DayKey {
    val cal = Calendar.getInstance().apply {
        set(day.year, day.monthZeroBased, day.dayOfMonth, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, days)
    }
    return DayKey(
        year = cal.get(Calendar.YEAR),
        monthZeroBased = cal.get(Calendar.MONTH),
        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
    )
}

fun resolveEventScheduledMillis(event: HangoutEvent): Long {
    val explicit = event.scheduledAtMillis
    if (explicit != null && explicit > 0L) return explicit

    val today = todayDayKey()
    return when (event.timeBucket) {
        "today" -> millisFromDayAndTime(today, 11, 30)
        "tomorrow" -> millisFromDayAndTime(addDays(today, 1), 10, 30)
        "weekend" -> {
            val cal = Calendar.getInstance()
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val daysUntilSat = when (dow) {
                Calendar.SATURDAY -> 0
                Calendar.SUNDAY -> 6
                else -> Calendar.SATURDAY - dow
            }
            millisFromDayAndTime(addDays(today, daysUntilSat), 16, 30)
        }
        else -> millisFromDayAndTime(addDays(today, 4), 14, 0)
    }
}

fun resolveEventDayKey(event: HangoutEvent): DayKey =
    dayKeyFromMillis(resolveEventScheduledMillis(event))

fun inferTimeBucket(day: DayKey): String {
    val today = todayDayKey()
    if (day == today) return "today"
    if (day == addDays(today, 1)) return "tomorrow"
    val cal = Calendar.getInstance().apply {
        set(day.year, day.monthZeroBased, day.dayOfMonth, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val diffDays = ((cal.timeInMillis - millisFromDayAndTime(today, 12, 0)) / 86_400_000L).toInt()
    if (diffDays in 0..7 && (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)) {
        return "weekend"
    }
    return "upcoming"
}

fun formatScheduleLabel(millis: Long): String {
    val fmt = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
    return fmt.format(millis)
}

fun formatDateButtonLabel(day: DayKey): String {
    val fmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
    return fmt.format(millisFromDayAndTime(day, 12, 0))
}

fun formatShortDayHeader(day: DayKey): String {
    val today = todayDayKey()
    return when (day) {
        today -> "Today • ${SimpleDateFormat("MMM d", Locale.getDefault()).format(millisFromDayAndTime(day, 12, 0))}"
        addDays(today, 1) -> "Tomorrow • ${SimpleDateFormat("MMM d", Locale.getDefault()).format(millisFromDayAndTime(day, 12, 0))}"
        else -> SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(millisFromDayAndTime(day, 12, 0))
    }
}

fun formatTimeButtonLabel(hour24: Int, minute: Int): String {
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(millisFromDayAndTime(todayDayKey(), hour24, minute))
}

fun formatMonthYear(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        set(year, monthZeroBased, 1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.timeInMillis)
}

fun shiftMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(year, monthZeroBased, 1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.MONTH, deltaMonths)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

fun buildMonthGridDays(year: Int, monthZeroBased: Int): List<DayKey?> {
    val cal = Calendar.getInstance().apply {
        set(year, monthZeroBased, 1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sunday = 1 .. Saturday = 7
    val leadingBlanks = (firstDayOfWeek - Calendar.SUNDAY).coerceAtLeast(0)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val cells = ArrayList<DayKey?>(42)
    repeat(leadingBlanks) { cells.add(null) }
    for (d in 1..daysInMonth) {
        cells.add(DayKey(year, monthZeroBased, d))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}

fun launchAddToDeviceCalendar(context: Context, event: HangoutEvent) {
    val startMillis = resolveEventScheduledMillis(event)
    val endMillis = startMillis + 2L * 60L * 60L * 1000L
    val descriptionText = buildString {
        if (event.description.isNotBlank()) {
            append(event.description.trim())
            append("\n\n")
        }
        append("Hosted by ${event.groupName} (${event.hostName}) on Hangout")
    }
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, event.title)
        putExtra(CalendarContract.Events.EVENT_LOCATION, event.venueName)
        putExtra(CalendarContract.Events.DESCRIPTION, descriptionText)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "No calendar app found on this device.",
            Toast.LENGTH_SHORT,
        ).show()
    }
}
