package com.infogiant.merihealth.data

import java.util.Calendar
import java.util.Locale

data class AdDate(val year: Int, val month: Int, val day: Int)

data class CalendarCell(
    val isoDate: String,
    val displayDay: Int,
    val isToday: Boolean
)

data class MonthGrid(
    val leadingEmpty: Int,
    val cells: List<CalendarCell>,
    val title: String
)

object AdCalendar {
    val monthsEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val weekdaysEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun civilFromDays(zInput: Long): AdDate {
        val z = zInput + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val m = (mp + (if (mp < 10) 3 else -9)).toInt()
        val finalY = (y + (if (m <= 2) 1 else 0)).toInt()
        return AdDate(finalY, m, d)
    }

    fun parseIso(iso: String): AdDate {
        val parts = iso.split("-")
        return AdDate(
            parts.getOrNull(0)?.toIntOrNull() ?: 2026,
            parts.getOrNull(1)?.toIntOrNull() ?: 1,
            parts.getOrNull(2)?.toIntOrNull() ?: 1
        )
    }

    fun toIso(ad: AdDate): String =
        String.format(Locale.US, "%04d-%02d-%02d", ad.year, ad.month, ad.day)

    fun getTodayIso(): String {
        val cal = Calendar.getInstance()
        return toIso(
            AdDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        )
    }

    fun getCurrentTimeHhMm(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun diffDaysIso(fromIso: String, toIso: String): Int {
        val a = parseIso(fromIso)
        val b = parseIso(toIso)
        return (daysFromCivil(b.year, b.month, b.day) - daysFromCivil(a.year, a.month, a.day)).toInt()
    }

    fun addDaysIso(iso: String, days: Int): String {
        val a = parseIso(iso)
        val next = civilFromDays(daysFromCivil(a.year, a.month, a.day) + days)
        return toIso(next)
    }

    fun getDaysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
            else -> 30
        }
    }

    fun getWeekdayFromIso(iso: String): Int {
        val a = parseIso(iso)
        val z = daysFromCivil(a.year, a.month, a.day)
        return (((z + 4) % 7 + 7) % 7).toInt()
    }

    fun formatDate(iso: String): String {
        if (iso.isBlank()) return "—"
        val ad = parseIso(iso)
        val mName = monthsEn[(ad.month - 1).coerceIn(0, 11)]
        return "$mName ${ad.day}, ${ad.year}"
    }

    fun buildMonthGrid(year: Int, month: Int, todayIso: String): MonthGrid {
        val daysCount = getDaysInMonth(year, month)
        val firstIso = toIso(AdDate(year, month, 1))
        val leading = getWeekdayFromIso(firstIso)
        val cells = (1..daysCount).map { d ->
            val iso = toIso(AdDate(year, month, d))
            CalendarCell(isoDate = iso, displayDay = d, isToday = iso == todayIso)
        }
        return MonthGrid(
            leadingEmpty = leading,
            cells = cells,
            title = "${monthsEn[month - 1]} $year"
        )
    }
}
