package com.example.dmsonly.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyContentTest {

    @Test
    fun greetingsCoverAllSevenBucketsAndSubstituteName() {
        val buckets = mapOf(
            5 to setOf(
                "Up early, Haseeb. Nice.",
                "Good morning, Haseeb. The day's still quiet.",
                "Morning, Haseeb. Stretch first, scroll later.",
            ),
            8 to setOf(
                "Good morning, Haseeb. What's the one thing today?",
                "Morning, Haseeb. Classes first, reels never.",
                "Fresh day, clear head, Haseeb.",
            ),
            12 to setOf(
                "Good afternoon, Haseeb. Had lunch?",
                "Quick reply, then back to it, Haseeb.",
                "Halfway through, Haseeb. You're doing fine.",
            ),
            16 to setOf(
                "Good evening, Haseeb. How did today go?",
                "Evening, Haseeb. Maybe step outside for a bit?",
                "Done for the day, Haseeb? Call someone.",
            ),
            20 to setOf(
                "Good evening, Haseeb. Time to slow down.",
                "Say your goodnights, Haseeb.",
                "One last reply, then rest, Haseeb.",
            ),
            1 to setOf(
                "Still up, Haseeb? Sleep will help more than your phone.",
                "It's late, Haseeb. This can wait till morning.",
                "Reply and sleep, Haseeb?",
            ),
        )
        val anyTime = setOf(
            "Hey Haseeb, good to see you.",
            "In and out, Haseeb. That's the idea.",
            "Your friends are here, Haseeb. The feed isn't.",
        )

        buckets.forEach { (hour, expectedPool) ->
            val seen = (0 until 6).map { seed -> TimeGreeting.forHour(hour, "Haseeb", seed) }.toSet()
            assertEquals(expectedPool + anyTime, seen)
            assertTrue(seen.none { it.contains("{name}") })
        }
    }

    @Test
    fun greetingFallsBackToFriendWhenNameIsBlank() {
        val line = TimeGreeting.forHour(1, "   ", 0)
        assertTrue(line.contains("friend"))
        assertFalse(line.contains("{name}"))
    }

    @Test
    fun daytimeAndBucketLabelsMatchSchedule() {
        assertTrue(TimeGreeting.isDaytime(5))
        assertTrue(TimeGreeting.isDaytime(12))
        assertTrue(TimeGreeting.isDaytime(17))
        assertFalse(TimeGreeting.isDaytime(18))
        assertFalse(TimeGreeting.isDaytime(23))
        assertFalse(TimeGreeting.isDaytime(2))

        assertEquals("EARLY MORNING", TimeGreeting.bucketLabel(6))
        assertEquals("MORNING", TimeGreeting.bucketLabel(9))
        assertEquals("AFTERNOON", TimeGreeting.bucketLabel(14))
        assertEquals("EVENING", TimeGreeting.bucketLabel(18))
        assertEquals("NIGHT", TimeGreeting.bucketLabel(21))
        assertEquals("LATE NIGHT", TimeGreeting.bucketLabel(1))
    }

    @Test
    fun metricsComputeAgeBracketsBenchmarksGradesAndFormatting() {
        assertEquals("13–17", DeReelMetrics.ageBracketLabel(15))
        assertEquals("18–24", DeReelMetrics.ageBracketLabel(21))
        assertEquals("25–34", DeReelMetrics.ageBracketLabel(30))
        assertEquals("35+", DeReelMetrics.ageBracketLabel(42))

        assertEquals(210, DeReelMetrics.dailyBenchmarkMinutes(16))
        assertEquals(180, DeReelMetrics.dailyBenchmarkMinutes(20))
        assertEquals(135, DeReelMetrics.dailyBenchmarkMinutes(28))
        assertEquals(105, DeReelMetrics.dailyBenchmarkMinutes(40))

        assertEquals("A+", DeReelMetrics.focusGrade(0))
        assertEquals("A+", DeReelMetrics.focusGrade(10))
        assertEquals("A", DeReelMetrics.focusGrade(20))
        assertEquals("B", DeReelMetrics.focusGrade(35))
        assertEquals("C", DeReelMetrics.focusGrade(55))
        assertEquals("D", DeReelMetrics.focusGrade(90))

        assertEquals(160, DeReelMetrics.estimatedSavedMinutes(20, 180))
        assertEquals(0, DeReelMetrics.estimatedSavedMinutes(200, 180))

        assertEquals("0m", DeReelMetrics.formatDuration(0))
        assertEquals("14m", DeReelMetrics.formatDuration(14))
        assertEquals("2h", DeReelMetrics.formatDuration(120))
        assertEquals("2h 45m", DeReelMetrics.formatDuration(165))
    }

    @Test
    fun parseFactsJsonHandlesValidAndMalformedInput() {
        assertTrue(DailyFactsProvider.parseFactsJson(null).isEmpty())
        assertTrue(DailyFactsProvider.parseFactsJson("not-json").isEmpty())
        assertTrue(DailyFactsProvider.parseFactsJson("""[{"id":"missing-body","stat":"1h"}]""").isEmpty())

        val parsed = DailyFactsProvider.parseFactsJson(
            """
            [
              {
                "id": "r-1",
                "stat": "3.5+ hrs saved",
                "body": "Remote fact body.",
                "source": "Study",
                "ageGroups": ["13-17"]
              },
              {
                "id": "r-2",
                "stat": "100% present",
                "body": "No age groups defaults to all.",
                "source": "Research"
              }
            ]
            """.trimIndent()
        )
        assertEquals(2, parsed.size)
        assertEquals(setOf("13-17"), parsed[0].ageGroups)
        assertEquals(setOf("all"), parsed[1].ageGroups)
    }

    @Test
    fun factForDateMatchesAsciiAndEnDashAgeBracketsAndRotatesDaily() {
        val remote = listOf(
            DailyFact(
                id = "r-teen-only",
                stat = "Teen stat",
                body = "For teens using en-dash.",
                source = "Test",
                ageGroups = setOf("13–17"),
            )
        )
        val teenFacts = (0 until 40).map { day ->
            DailyFactsProvider.factForDate(day, age = 16, remoteFacts = remote).id
        }.toSet()
        assertTrue("r-teen-only" in teenFacts)
        assertTrue("f-teens-gallup" in teenFacts)
        assertFalse("f-25-34-hours" in teenFacts)

        val adultFacts = (0 until 40).map { day ->
            DailyFactsProvider.factForDate(day, age = 40, remoteFacts = remote).id
        }.toSet()
        assertFalse("r-teen-only" in adultFacts)
        assertFalse("f-teens-gallup" in adultFacts)
        assertTrue("f-25-34-hours" in adultFacts)
    }
}
