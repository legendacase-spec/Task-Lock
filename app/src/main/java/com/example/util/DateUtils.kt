package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private const val DATE_PATTERN = "yyyy-MM-dd"
    private const val MONTH_PATTERN = "yyyy-MM"
    private const val DAY_LABEL_PATTERN = "EEE"
    private const val FULL_HEADER_PATTERN = "EEEE, MMM d"

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat(DATE_PATTERN, Locale.US).format(Date(nowMillis))

    fun yesterdayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return SimpleDateFormat(DATE_PATTERN, Locale.US).format(cal.time)
    }

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat(MONTH_PATTERN, Locale.US).format(Date(nowMillis))

    fun isWeekend(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        return day == Calendar.SATURDAY || day == Calendar.SUNDAY
    }

    fun headerDateLabel(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat(FULL_HEADER_PATTERN, Locale.getDefault()).format(Date(nowMillis))

    fun endOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun lastNDates(days: Int, nowMillis: Long = System.currentTimeMillis()): List<String> {
        val fmt = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        return List(days) {
            val key = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val date = SimpleDateFormat(DATE_PATTERN, Locale.US).parse(dateKey)
            if (date != null) {
                SimpleDateFormat(DAY_LABEL_PATTERN, Locale.getDefault()).format(date).take(3)
            } else {
                dateKey.takeLast(2)
            }
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun dayNumberLabel(dateKey: String): String = dateKey.takeLast(2).trimStart('0').ifEmpty { "0" }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatMinutesCompact(totalSeconds: Int): String {
        val minutes = (totalSeconds.coerceAtLeast(0) + 59) / 60
        return "${minutes}m"
    }

    fun formatRemainingHoursMinutes(expiresAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((expiresAtMillis - nowMillis).coerceAtLeast(0L) / 60_000L).toInt()
        val hours = diffMin / 60
        val minutes = diffMin % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m left"
            hours > 0 -> "${hours}h left"
            else -> "${minutes.coerceAtLeast(1)}m left"
        }
    }

    fun daySeed(dateKey: String): Long = dateKey.hashCode().toLong()
}
