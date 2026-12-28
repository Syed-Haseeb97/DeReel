package com.example.dmsonly.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

data class DailyFact(
    val id: String,
    val stat: String,
    val body: String,
    val source: String,
    val ageGroups: Set<String>,
)

object TimeGreeting {
    private val earlyMorning = listOf(
        "Up early, {name}. Nice.",
        "Good morning, {name}. The day's still quiet.",
        "Morning, {name}. Stretch first, scroll later.",
    )

    private val morning = listOf(
        "Good morning, {name}. What's the one thing today?",
        "Morning, {name}. Classes first, reels never.",
        "Fresh day, clear head, {name}.",
    )

    private val afternoon = listOf(
        "Good afternoon, {name}. Had lunch?",
        "Quick reply, then back to it, {name}.",
        "Halfway through, {name}. You're doing fine.",
    )

    private val evening = listOf(
        "Good evening, {name}. How did today go?",
        "Evening, {name}. Maybe step outside for a bit?",
        "Done for the day, {name}? Call someone.",
    )

    private val night = listOf(
        "Good evening, {name}. Time to slow down.",
        "Say your goodnights, {name}.",
        "One last reply, then rest, {name}.",
    )

    private val lateNight = listOf(
        "Still up, {name}? Sleep will help more than your phone.",
        "It's late, {name}. This can wait till morning.",
        "Reply and sleep, {name}?",
    )

    private val anyTime = listOf(
        "Hey {name}, good to see you.",
        "In and out, {name}. That's the idea.",
        "Your friends are here, {name}. The feed isn't.",
    )

    fun forHour(hourOfDay: Int, rawName: String, seed: Int = 0): String {
        val name = rawName.trim().ifBlank { "friend" }
        val pool = when (hourOfDay) {
            in 5..7 -> earlyMorning
            in 8..11 -> morning
            in 12..15 -> afternoon
            in 16..19 -> evening
            in 20..23 -> night
            else -> lateNight
        }
        // Occasionally blend in an "any time" line so greetings stay fresh.
        val combined = pool + anyTime
        val index = ((seed % combined.size) + combined.size) % combined.size
        return combined[index].replace("{name}", name)
    }

    fun isDaytime(hourOfDay: Int): Boolean = hourOfDay in 5..17

    fun bucketLabel(hourOfDay: Int): String = when (hourOfDay) {
        in 5..7 -> "EARLY MORNING"
        in 8..11 -> "MORNING"
        in 12..15 -> "AFTERNOON"
        in 16..19 -> "EVENING"
        in 20..23 -> "NIGHT"
        else -> "LATE NIGHT"
    }

    fun currentGreeting(name: String): String {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val daySeed = cal.get(Calendar.DAY_OF_YEAR) + (hour / 4)
        return forHour(hour, name, daySeed)
    }
}

object DailyFactsProvider {
    const val REMOTE_FACTS_URL = "https://dereel-4of.pages.dev/facts.json"
    private const val PREFS_NAME = "dereel_facts_cache"
    private const val KEY_JSON = "cached_facts_json"
    private const val KEY_FETCHED_AT = "fetched_at_ms"
    private const val REFRESH_INTERVAL_MS = 24L * 60L * 60L * 1000L

    val bundledFacts: List<DailyFact> = listOf(
        DailyFact(
            id = "f-teens-gallup",
            stat = "4.8 hrs/day",
            body = "The average 13–17 year old spends nearly 5 hours a day on social apps — over a third of waking life.",
            source = "Gallup",
            ageGroups = setOf("13-17"),
        ),
        DailyFact(
            id = "f-teens-pew",
            stat = "Almost constantly",
            body = "Over 1 in 3 teens say they're on at least one social platform almost constantly. Checking DMs on purpose breaks that loop.",
            source = "Pew Research",
            ageGroups = setOf("13-17"),
        ),
        DailyFact(
            id = "f-young-reels",
            stat = "50% of Instagram",
            body = "Half of all time spent inside Instagram goes to Reels — not friends' messages or updates.",
            source = "Meta Q1 2024",
            ageGroups = setOf("13-17", "18-24", "25-34", "all"),
        ),
        DailyFact(
            id = "f-18-24-year",
            stat = "≈ 45 days/year",
            body = "Scrolling 3 hours a day adds up to 45 full 24-hour days every year. That's a whole summer vacation gone.",
            source = "Simple math",
            ageGroups = setOf("18-24"),
        ),
        DailyFact(
            id = "f-all-global",
            stat = "18h 36m/week",
            body = "People worldwide average over 18 hours a week on social and video apps — roughly 6+ full years across adulthood.",
            source = "DataReportal",
            ageGroups = setOf("all"),
        ),
        DailyFact(
            id = "f-25-34-focus",
            stat = "23 minutes",
            body = "After a quick feed detour during work, it can take around 23 minutes for your brain to settle back into deep focus.",
            source = "UC Irvine research",
            ageGroups = setOf("18-24", "25-34", "35+"),
        ),
        DailyFact(
            id = "f-all-meta-review",
            stat = "98,299 people",
            body = "A 2025 review of 71 studies linked heavier short-video use to lower attention span, poorer self-control, and higher stress.",
            source = "Psychological Bulletin",
            ageGroups = setOf("all"),
        ),
        DailyFact(
            id = "f-all-10min",
            stat = "10 min/day",
            body = "Students who capped social apps at 10 minutes per platform for 3 weeks reported noticeably lower loneliness and stress.",
            source = "UPenn study",
            ageGroups = setOf("13-17", "18-24"),
        ),
        DailyFact(
            id = "f-35-sleep",
            stat = "Before midnight",
            body = "Even 20 minutes of short-form video before bed keeps alertness elevated long after you lock your screen.",
            source = "Sleep research",
            ageGroups = setOf("25-34", "35+", "all"),
        ),
        DailyFact(
            id = "f-all-57",
            stat = "57% fewer opens",
            body = "A tiny moment of friction before opening an addictive app cuts mindless opens by more than half over six weeks.",
            source = "one sec / Max Planck",
            ageGroups = setOf("all"),
        ),
        DailyFact(
            id = "f-18-24-books",
            stat = "≈ 30 books/year",
            body = "Turning just 45 minutes of daily Reels back into reading adds up to roughly 25–30 finished books every year.",
            source = "Reading estimate",
            ageGroups = setOf("18-24", "25-34", "35+"),
        ),
        DailyFact(
            id = "f-all-conversation",
            stat = "Talk > scroll",
            body = "One real DM exchange with a friend beats 200 passive likes for feeling connected afterward.",
            source = "Digital Minimalism",
            ageGroups = setOf("all"),
        ),
        DailyFact(
            id = "f-all-muscle",
            stat = "20 seconds",
            body = "People open social apps from pure thumb muscle memory — most times without remembering why they unlocked the phone.",
            source = "Habit research",
            ageGroups = setOf("all"),
        ),
        DailyFact(
            id = "f-25-34-hours",
            stat = "13+ full days",
            body = "Cutting 45 minutes of daily scrolling frees up over 11 full waking days a year for gym, rest, or side projects.",
            source = "Simple math",
            ageGroups = setOf("25-34", "35+"),
        ),
    )

    fun parseFactsJson(rawJson: String?): List<DailyFact> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<DailyFact>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val stat = obj.optString("stat").trim()
            val body = obj.optString("body").trim()
            val source = obj.optString("source").trim()
            if (id.isBlank() || stat.isBlank() || body.isBlank()) continue
            val ageArr = obj.optJSONArray("ageGroups")
            val groups = mutableSetOf<String>()
            if (ageArr != null) {
                for (j in 0 until ageArr.length()) {
                    val g = ageArr.optString(j).trim()
                    if (g.isNotBlank()) groups.add(g)
                }
            }
            if (groups.isEmpty()) groups.add("all")
            out.add(DailyFact(id, stat, body, source, groups))
        }
        return out
    }

    fun factForDate(
        dayOfYear: Int,
        age: Int,
        remoteFacts: List<DailyFact> = emptyList(),
    ): DailyFact {
        val bracket = DeReelMetrics.ageBracketLabel(age).replace('–', '-')
        val merged = (remoteFacts + bundledFacts).distinctBy { it.id }
        val tailored = merged.filter { fact ->
            fact.ageGroups.any { group ->
                val normalized = group.replace('–', '-')
                normalized == bracket || normalized == "all"
            }
        }
        val pool = tailored.ifEmpty { merged }
        val index = ((dayOfYear % pool.size) + pool.size) % pool.size
        return pool[index]
    }

    fun loadCachedRemoteFacts(context: Context): List<DailyFact> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return parseFactsJson(prefs.getString(KEY_JSON, null))
    }

    suspend fun syncRemoteFactsIfStale(context: Context, force: Boolean = false): List<DailyFact> =
        withContext(Dispatchers.IO) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val last = prefs.getLong(KEY_FETCHED_AT, 0L)
            val cached = parseFactsJson(prefs.getString(KEY_JSON, null))
            if (!force && cached.isNotEmpty() && now - last < REFRESH_INTERVAL_MS) {
                return@withContext cached
            }
            val fetchedJson = runCatching {
                val conn = (URL(REMOTE_FACTS_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                conn.inputStream.bufferedReader().use { it.readText() }
            }.getOrNull() ?: return@withContext cached

            val parsed = parseFactsJson(fetchedJson)
            if (parsed.isNotEmpty()) {
                prefs.edit()
                    .putString(KEY_JSON, fetchedJson)
                    .putLong(KEY_FETCHED_AT, now)
                    .apply()
                parsed
            } else {
                cached
            }
        }
}
