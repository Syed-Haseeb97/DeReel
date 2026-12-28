package com.example.dmsonly.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UserProfile(
    val name: String,
    val age: Int,
)

data class TodayStats(
    val deReelMinutes: Int,
    val shieldSaves: Int,
    val estimatedSavedMinutes: Int,
    val ageBenchmarkMinutes: Int,
    val ageBracketLabel: String,
    val focusGrade: String,
)

data class WeeklyReceipt(
    val weekDeReelMinutes: Int,
    val weekSavedMinutes: Int,
    val weekShieldSaves: Int,
    val avgDailyMinutes: Int,
    val ageBracketLabel: String,
    val ageBenchmarkMinutes: Int,
    val focusGrade: String,
)

object DeReelMetrics {
    fun ageBracketLabel(age: Int): String = when {
        age <= 17 -> "13–17"
        age <= 24 -> "18–24"
        age <= 34 -> "25–34"
        else -> "35+"
    }

    /**
     * Conservative daily social-video benchmark in minutes by age bracket,
     * informed by Gallup / Pew / DataReportal averages. Used locally to
     * estimate time reclaimed vs. typical unbounded scrolling.
     */
    fun dailyBenchmarkMinutes(age: Int): Int = when {
        age <= 17 -> 210 // ~3.5 hrs (conservative vs. 4.8h total social media)
        age <= 24 -> 180 // ~3.0 hrs
        age <= 34 -> 135 // ~2.25 hrs
        else -> 105      // ~1.75 hrs
    }

    fun focusGrade(deReelMinutesToday: Int): String = when {
        deReelMinutesToday <= 10 -> "A+"
        deReelMinutesToday <= 20 -> "A"
        deReelMinutesToday <= 35 -> "B"
        deReelMinutesToday <= 55 -> "C"
        else -> "D"
    }

    fun estimatedSavedMinutes(deReelMinutes: Int, benchmarkMinutes: Int): Int =
        (benchmarkMinutes - deReelMinutes).coerceAtLeast(0)

    fun formatDuration(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> "${mins}m"
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }
}

/**
 * Local-only SharedPreferences store for profile, active DeReel screen time,
 * and real blocked Reel/feed saves. Nothing ever leaves the device.
 */
class DeReelStatsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var lastShieldSaveAtMs = 0L

    fun getUserProfile(): UserProfile? {
        val name = prefs.getString(KEY_NAME, null)?.trim().orEmpty()
        val age = prefs.getInt(KEY_AGE, -1)
        return if (name.isNotBlank() && age in 13..99) UserProfile(name, age) else null
    }

    fun saveUserProfile(name: String, age: Int) {
        prefs.edit()
            .putString(KEY_NAME, name.trim().take(32))
            .putInt(KEY_AGE, age.coerceIn(13, 99))
            .apply()
    }

    fun addForegroundMillis(deltaMs: Long, now: Date = Date()) {
        if (deltaMs <= 0L) return
        val dayKey = dayKeyFor(now)
        val key = "$KEY_TIME_PREFIX$dayKey"
        val current = prefs.getLong(key, 0L)
        prefs.edit().putLong(key, current + deltaMs).apply()
    }

    fun recordShieldSave(nowMs: Long = System.currentTimeMillis(), now: Date = Date()): Boolean {
        // Coalesce duplicate WebView callbacks from a single blocked redirect/swipe.
        if (nowMs - lastShieldSaveAtMs < 850L) return false
        lastShieldSaveAtMs = nowMs
        val dayKey = dayKeyFor(now)
        val key = "$KEY_SAVES_PREFIX$dayKey"
        val next = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, next).apply()
        return true
    }

    fun todayStats(age: Int, now: Date = Date()): TodayStats {
        val dayKey = dayKeyFor(now)
        val deReelMinutes = (prefs.getLong("$KEY_TIME_PREFIX$dayKey", 0L) / 60_000L).toInt()
        val shieldSaves = prefs.getInt("$KEY_SAVES_PREFIX$dayKey", 0)
        val benchmark = DeReelMetrics.dailyBenchmarkMinutes(age)
        return TodayStats(
            deReelMinutes = deReelMinutes,
            shieldSaves = shieldSaves,
            estimatedSavedMinutes = DeReelMetrics.estimatedSavedMinutes(deReelMinutes, benchmark),
            ageBenchmarkMinutes = benchmark,
            ageBracketLabel = DeReelMetrics.ageBracketLabel(age),
            focusGrade = DeReelMetrics.focusGrade(deReelMinutes),
        )
    }

    fun weeklyReceipt(age: Int, now: Date = Date()): WeeklyReceipt {
        val cal = Calendar.getInstance().apply { time = now }
        var totalMs = 0L
        var totalSaves = 0
        var activeDays = 0
        val benchmark = DeReelMetrics.dailyBenchmarkMinutes(age)
        var savedMinutes = 0

        for (i in 0 until 7) {
            val date = cal.time
            val dayKey = dayKeyFor(date)
            val ms = prefs.getLong("$KEY_TIME_PREFIX$dayKey", 0L)
            val saves = prefs.getInt("$KEY_SAVES_PREFIX$dayKey", 0)
            if (ms > 0L || saves > 0) {
                activeDays++
                val dayMins = (ms / 60_000L).toInt()
                totalMs += ms
                totalSaves += saves
                savedMinutes += DeReelMetrics.estimatedSavedMinutes(dayMins, benchmark)
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val daysCount = activeDays.coerceAtLeast(1)
        val totalMinutes = (totalMs / 60_000L).toInt()
        val avgDaily = totalMinutes / daysCount
        return WeeklyReceipt(
            weekDeReelMinutes = totalMinutes,
            weekSavedMinutes = savedMinutes,
            weekShieldSaves = totalSaves,
            avgDailyMinutes = avgDaily,
            ageBracketLabel = DeReelMetrics.ageBracketLabel(age),
            ageBenchmarkMinutes = benchmark,
            focusGrade = DeReelMetrics.focusGrade(avgDaily),
        )
    }

    private fun dayKeyFor(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    companion object {
        private const val PREFS_NAME = "dereel_stats"
        private const val KEY_NAME = "user_name"
        private const val KEY_AGE = "user_age"
        private const val KEY_TIME_PREFIX = "time_ms_"
        private const val KEY_SAVES_PREFIX = "saves_"
    }
}
