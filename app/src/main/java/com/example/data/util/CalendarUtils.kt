package com.example.data.util

import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

object CalendarUtils {
    val NAMA_BULAN = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    val NAMA_HARI_SINGKAT = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

    val TAHUN_OPTIONS = listOf(2026, 2027, 2028, 2029, 2030, 2031)
    val TAHUN_AJARAN_OPTIONS = listOf(
        "2026/2027", "2027/2028", "2028/2029", "2029/2030", "2030/2031"
    )

    val STATUS_CYCLE = listOf("", "H", "S", "I", "A")

    fun nextStatus(current: String): String {
        val idx = STATUS_CYCLE.indexOf(current)
        val nextIdx = (idx + 1) % STATUS_CYCLE.size
        return STATUS_CYCLE[nextIdx]
    }

    fun getDaysInMonth(year: Int, monthIndex: Int): Int {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthIndex)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 = Sunday .. 6 = Saturday */
    fun getFirstDayOfWeekZeroBased(year: Int, monthIndex: Int): Int {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthIndex)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun getDayOfWeekZeroBased(year: Int, monthIndex: Int, day: Int): Int {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthIndex)
        cal.set(Calendar.DAY_OF_MONTH, day)
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun parseHolidayDaysMap(daysJson: String): Map<Int, Boolean> {
        if (daysJson.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(daysJson)
            val result = mutableMapOf<Int, Boolean>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val dayInt = key.toIntOrNull()
                if (dayInt != null) {
                    result[dayInt] = obj.optBoolean(key, false)
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeHolidayDaysMap(map: Map<Int, Boolean>): String {
        val obj = JSONObject()
        map.forEach { (day, isHoliday) ->
            obj.put(day.toString(), isHoliday)
        }
        return obj.toString()
    }

    fun isDayHoliday(
        year: Int,
        monthIndex: Int,
        day: Int,
        customDays: Map<Int, Boolean>
    ): Boolean {
        customDays[day]?.let { return it }
        val dow = getDayOfWeekZeroBased(year, monthIndex, day)
        return dow == 0 || dow == 6 // Sunday or Saturday
    }

    fun getEffectiveDaysCount(
        year: Int,
        monthIndex: Int,
        customDays: Map<Int, Boolean>
    ): Int {
        val daysCount = getDaysInMonth(year, monthIndex)
        var effective = 0
        for (d in 1..daysCount) {
            if (!isDayHoliday(year, monthIndex, d, customDays)) {
                effective++
            }
        }
        return effective
    }

    fun formatPercent(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
    }

    fun formatPercentOneDecimal(value: Double): String {
        return String.format(Locale.US, "%.1f", value)
    }
}
