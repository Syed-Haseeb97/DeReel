package com.haseeb.unplug.focus

import android.content.SharedPreferences
import com.haseeb.unplug.AppTimeTracker
import com.haseeb.unplug.WellbeingSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalFocusRepositoryTest {

    private class FakeSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data
        override fun getString(key: String?, defValue: String?): String? = (data[key] as? String) ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        inner class Editor : SharedPreferences.Editor {
            private val temp = mutableMapOf<String, Any?>()
            private var clear = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply { key?.let { temp[it] = value } }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply { key?.let { temp[it] = value } }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply { key?.let { temp[it] = value } }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply { key?.let { temp[it] = value } }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply { key?.let { temp[it] = value } }
            override fun remove(key: String?): SharedPreferences.Editor = apply { key?.let { temp.remove(it) } }
            override fun clear(): SharedPreferences.Editor = apply { clear = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clear) data.clear()
                data.putAll(temp)
            }
        }
    }

    private lateinit var preferences: FakeSharedPreferences
    private lateinit var tracker: AppTimeTracker
    private var simulatedElapsed = 0L
    private var simulatedNow = 1_700_000_000_000L

    @Before
    fun setUp() {
        preferences = FakeSharedPreferences()
        simulatedElapsed = 0L
        simulatedNow = 1_700_000_000_000L
        tracker = AppTimeTracker(
            preferences = preferences,
            elapsedRealtime = { simulatedElapsed },
            nowMillis = { simulatedNow }
        )
    }

    @Test
    fun testUsageReflectsAppTimeTracker() = runBlocking {
        var currentSettings = WellbeingSettings(quietHoursEnabled = true, quietHoursStart = "22:00", quietHoursEnd = "06:00")
        val repo = LocalFocusRepository(
            appTimeTracker = tracker,
            wellbeingSettingsProvider = { currentSettings },
            wellbeingSettingsSaver = { currentSettings = it }
        )

        repo.recordAppStart()
        simulatedElapsed += 120_000L // 2 minutes
        repo.recordAppStop()

        val usage = repo.getUsage().getOrThrow()
        assertEquals(120L, usage.todaySeconds)

        val limits = repo.getLimits().getOrThrow()
        assertTrue(limits.quietHoursEnabled)
        assertEquals("22:00", limits.quietHoursStart)
        assertEquals("06:00", limits.quietHoursEnd)

        repo.setLimits(FocusLimits(quietHoursEnabled = false, quietHoursStart = "23:00", quietHoursEnd = "07:00"))
        val updatedLimits = repo.getLimits().getOrThrow()
        assertFalse(updatedLimits.quietHoursEnabled)
        assertEquals("23:00", updatedLimits.quietHoursStart)
    }
}
