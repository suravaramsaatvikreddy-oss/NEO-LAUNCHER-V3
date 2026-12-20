package com.neo.launcher.utils

import java.util.Calendar
import java.util.Locale

/** Focus mode: pauses chosen apps, either manually or on a weekly schedule. */
object Focus {
    val DAY_NAMES = arrayOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

    fun isActive(prefs: Prefs): Boolean = when (prefs.focusMode) {
        1 -> true
        2 -> inSchedule(prefs, Calendar.getInstance())
        else -> false
    }

    fun isBlocked(prefs: Prefs, packageName: String): Boolean =
        isActive(prefs) && prefs.focusApps.contains(packageName)

    private fun dayOn(mask: Int, index: Int): Boolean = ((mask shr index) and 1) == 1

    fun inSchedule(prefs: Prefs, now: Calendar): Boolean {
        val start = prefs.focusStartMin
        val end = prefs.focusEndMin
        if (start == end) return false
        val day = (now.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val days = prefs.focusDays
        return if (start < end) {
            dayOn(days, day) && minute >= start && minute < end
        } else {
            (minute >= start && dayOn(days, day)) || (minute < end && dayOn(days, (day + 6) % 7))
        }
    }

    fun formatMinutes(minutes: Int): String =
        String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)

    fun daysSummary(mask: Int): String = when (mask and 127) {
        127 -> "EVERY DAY"
        31 -> "MON-FRI"
        0 -> "NEVER"
        else -> DAY_NAMES.filterIndexed { i, _ -> dayOn(mask, i) }.joinToString(" ")
    }
}
