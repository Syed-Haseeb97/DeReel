package com.haseeb.unplug

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WellbeingSettingsTest {
    @Test
    fun overnightQuietHoursSpansMidnight() {
        val settings = WellbeingSettings(true, "23:00", "07:00")
        assertTrue(settings.isQuietHoursActive("23:30"))
        assertTrue(settings.isQuietHoursActive("02:00"))
        assertFalse(settings.isQuietHoursActive("12:00"))
    }

    @Test
    fun daytimeQuietHoursWorks() {
        val settings = WellbeingSettings(true, "09:00", "17:00")
        assertTrue(settings.isQuietHoursActive("12:00"))
        assertFalse(settings.isQuietHoursActive("18:00"))
    }

    @Test
    fun scheduleUsesInclusiveStartAndExclusiveEnd() {
        val settings = WellbeingSettings(true, "09:00", "17:00")
        assertTrue(settings.isQuietHoursActive("09:00"))
        assertFalse(settings.isQuietHoursActive("17:00"))
    }

    @Test
    fun invalidTimesDoNotAccidentallyBlock() {
        val settings = WellbeingSettings(true, "not-a-time", "07:00")
        assertFalse(settings.isQuietHoursActive("12:00"))
    }

    @Test
    fun invalidClockTimesAreRejectedAndEqualBoundsMeanAllDay() {
        assertNull(WellbeingSettings.parseTime("24:00"))
        assertNull(WellbeingSettings.parseTime("12:60"))
        assertEquals("09:05", WellbeingSettings.normalizeTime("09:05"))
        assertNull(WellbeingSettings.normalizeTime("9:05"))
        assertTrue(WellbeingSettings(true, "08:30", "08:30").isQuietHoursActive("23:59"))
    }
}
