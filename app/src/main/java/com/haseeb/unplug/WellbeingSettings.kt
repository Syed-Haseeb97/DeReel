package com.haseeb.unplug

import android.content.Context
import java.util.Calendar
import java.util.Locale

data class WellbeingSettings(
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "23:00",
    val quietHoursEnd: String = "07:00"
) {
    fun isQuietHoursActive(now: String = currentTime()): Boolean {
        if (!quietHoursEnabled) return false
        val start = parseTime(quietHoursStart) ?: return false
        val end = parseTime(quietHoursEnd) ?: return false
        if (start == end) return true
        val current = parseTime(now) ?: return false
        return if (start < end) current >= start && current < end else current >= start || current < end
    }

    companion object {
        private const val PREFS = "wellbeing_preferences"
        private const val QUIET_ENABLED = "quiet_hours_enabled"
        private const val QUIET_START = "quiet_hours_start"
        private const val QUIET_END = "quiet_hours_end"

        fun load(context: Context): WellbeingSettings {
            val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return WellbeingSettings(
                quietHoursEnabled = preferences.getBoolean(QUIET_ENABLED, false),
                quietHoursStart = preferences.getString(QUIET_START, "23:00") ?: "23:00",
                quietHoursEnd = preferences.getString(QUIET_END, "07:00") ?: "07:00"
            )
        }

        fun save(context: Context, settings: WellbeingSettings) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(QUIET_ENABLED, settings.quietHoursEnabled)
                .putString(QUIET_START, settings.quietHoursStart)
                .putString(QUIET_END, settings.quietHoursEnd)
                .apply()
        }

        fun currentTime(): String {
            val calendar = Calendar.getInstance()
            return String.format(
                Locale.ROOT,
                "%02d:%02d",
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE)
            )
        }

        fun parseTime(value: String): Int? {
            val match = Regex("^(\\d{2}):(\\d{2})$").matchEntire(value.trim()) ?: return null
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: return null
            if (hour !in 0..23 || minute !in 0..59) return null
            return hour * 60 + minute
        }

        fun normalizeTime(value: String): String? =
            parseTime(value.trim())?.let { minutes ->
                String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)
            }
    }
}
