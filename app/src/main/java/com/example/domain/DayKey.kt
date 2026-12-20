package com.example.domain

import java.util.Calendar

/**
 * API 24-safe local calendar day utilities using integer epoch days
 * (days since 1970-01-01 in the local calendar date, DST-immune via Howard Hinnant's algorithm).
 */
object DayKey {

    data class DateParts(val year: Int, val month: Int, val day: Int) {
        val monthShort: String
            get() = MONTH_SHORT[(month - 1).coerceIn(0, 11)]

        val monthFull: String
            get() = MONTH_FULL[(month - 1).coerceIn(0, 11)]

        fun formatShort(): String = "$monthShort $day"

        fun formatLong(): String = "$monthFull $day, $year"

        fun formatIso(): String = "%04d-%02d-%02d".format(year, month, day)
    }

    private val MONTH_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val MONTH_FULL = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val WEEKDAY_SHORT = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val WEEKDAY_INITIAL = arrayOf("M", "T", "W", "T", "F", "S", "S")

    fun today(): Long {
        val cal = Calendar.getInstance()
        return toEpochDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toEpochDay(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1 else year
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val m = if (month > 2) month - 3 else month + 9
        val doy = (153 * m + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    fun toDateParts(epochDay: Long): DateParts {
        val z = epochDay + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        val year = y + (if (m <= 2) 1 else 0)
        return DateParts(year.toInt(), m.toInt(), d.toInt())
    }

    /** 0 = Monday, 6 = Sunday (1970-01-01 was Thursday = 3). */
    fun dayOfWeekIndex(epochDay: Long): Int {
        val mod = ((epochDay + 3) % 7 + 7) % 7
        return mod.toInt()
    }

    fun dayOfWeekShort(epochDay: Long): String = WEEKDAY_SHORT[dayOfWeekIndex(epochDay)]

    fun dayOfWeekInitial(epochDay: Long): String = WEEKDAY_INITIAL[dayOfWeekIndex(epochDay)]

    /** Returns the epochDay of the Monday starting the week containing [epochDay]. */
    fun startOfWeek(epochDay: Long): Long = epochDay - dayOfWeekIndex(epochDay)

    /** Formats epoch millis into local hh:mm a string. */
    fun formatTime(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val suffix = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "%d:%02d %s".format(hour12, minute, suffix)
    }

    fun formatHour(hour24: Int): String {
        val h = ((hour24 % 24) + 24) % 24
        val suffix = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$h12 $suffix"
    }

    fun formatGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 5 -> "Still awake"
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            hour < 21 -> "Good evening"
            else -> "Wind down"
        }
    }

    fun formatHeaderDate(epochDay: Long): String {
        val parts = toDateParts(epochDay)
        return "${dayOfWeekShort(epochDay)}, ${parts.monthShort} ${parts.day}"
    }
}
