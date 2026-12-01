package com.example.utils

import java.util.Calendar

object TimeUtils {

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun currentTime24String(): String {
        val cal = Calendar.getInstance()
        return String.format("%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun parseMinutesOfDay(time24: String): Int? {
        val parts = time24.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun calculateDurationMinutes(depTime: String, arrTime: String): Int {
        val dep = parseMinutesOfDay(depTime) ?: return 0
        var arr = parseMinutesOfDay(arrTime) ?: return 0
        if (arr < dep) arr += 24 * 60
        return arr - dep
    }

    fun formatTo12Hour(time24: String, isArabic: Boolean): String {
        val total = parseMinutesOfDay(time24) ?: return time24
        val h24 = total / 60
        val m = total % 60
        val amPm = if (isArabic) {
            if (h24 >= 12) "م" else "ص"
        } else {
            if (h24 >= 12) "PM" else "AM"
        }
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format("%d:%02d %s", h12, m, amPm)
    }

    fun formatDuration(minutes: Int, isArabic: Boolean): String {
        if (minutes <= 0) return if (isArabic) "أقل من دقيقة" else "< 1 min"
        if (!isArabic) {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h == 0 -> "$m min"
                m == 0 -> "${h}h"
                else -> "${h}h ${m}m"
            }
        }
        if (minutes < 60) return "$minutes دقيقة"
        val hours = minutes / 60
        val mins = minutes % 60
        val hText = when (hours) {
            1 -> "ساعة"
            2 -> "ساعتان"
            in 3..10 -> "$hours ساعات"
            else -> "$hours ساعة"
        }
        return if (mins > 0) "$hText و$mins دقيقة" else hText
    }

    fun formatCountdown(
        minutesUntilDeparture: Int,
        isLiveNow: Boolean,
        isPastToday: Boolean,
        isArabic: Boolean
    ): String {
        if (isLiveNow) return if (isArabic) "يتحرك الآن على الخط" else "Running now"
        if (isPastToday) return if (isArabic) "انطلق اليوم" else "Departed"

        if (!isArabic) {
            return when {
                minutesUntilDeparture <= 1 -> "Departing now"
                minutesUntilDeparture < 60 -> "In $minutesUntilDeparture min"
                else -> {
                    val h = minutesUntilDeparture / 60
                    val m = minutesUntilDeparture % 60
                    if (m > 0) "In ${h}h ${m}m" else "In ${h}h"
                }
            }
        }
        return when {
            minutesUntilDeparture <= 0 -> "يتحرك الآن"
            minutesUntilDeparture <= 5 -> "بعد $minutesUntilDeparture دقائق (وشيك!)"
            minutesUntilDeparture < 60 -> "بعد $minutesUntilDeparture دقيقة"
            else -> {
                val h = minutesUntilDeparture / 60
                val m = minutesUntilDeparture % 60
                val hLabel = when (h) {
                    1 -> "ساعة"
                    2 -> "ساعتين"
                    in 3..10 -> "$h ساعات"
                    else -> "$h ساعة"
                }
                if (m > 0) "بعد $hLabel و$m دقيقة" else "بعد $hLabel"
            }
        }
    }

    /**
     * Computes trigger epoch millis for today (or tomorrow if the time minus lead already passed).
     */
    fun computeNextTriggerEpochMillis(departureTime24: String, leadMinutes: Int): Long {
        val depMin = parseMinutesOfDay(departureTime24) ?: return System.currentTimeMillis() + 60_000L
        val targetMin = depMin - leadMinutes
        val cal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (targetMin >= 0) {
                set(Calendar.HOUR_OF_DAY, targetMin / 60)
                set(Calendar.MINUTE, targetMin % 60)
            } else {
                add(Calendar.DAY_OF_YEAR, -1)
                val wrapped = 24 * 60 + targetMin
                set(Calendar.HOUR_OF_DAY, wrapped / 60)
                set(Calendar.MINUTE, wrapped % 60)
            }
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
