package com.haseeb.unplug.focus

import android.content.Context
import com.haseeb.unplug.AppTimeTracker
import com.haseeb.unplug.WellbeingSettings

class LocalFocusRepository(
    private val appTimeTracker: AppTimeTracker,
    private val context: Context? = null,
    private val wellbeingSettingsProvider: () -> WellbeingSettings = {
        context?.let { WellbeingSettings.load(it) } ?: WellbeingSettings()
    },
    private val wellbeingSettingsSaver: (WellbeingSettings) -> Unit = { settings ->
        context?.let { WellbeingSettings.save(it, settings) }
    }
) : FocusRepository {

    override suspend fun getUsage(): Result<FocusUsage> = runCatching {
        val snapshot = appTimeTracker.snapshot()
        FocusUsage(
            todaySeconds = snapshot.todaySeconds,
            yesterdaySeconds = snapshot.yesterdaySeconds,
            last7DaysSeconds = snapshot.last7DaysSeconds
        )
    }

    override suspend fun getLimits(): Result<FocusLimits> = runCatching {
        val settings = wellbeingSettingsProvider()
        FocusLimits(
            quietHoursEnabled = settings.quietHoursEnabled,
            quietHoursStart = settings.quietHoursStart,
            quietHoursEnd = settings.quietHoursEnd
        )
    }

    override suspend fun setLimits(limits: FocusLimits): Result<Unit> = runCatching {
        val updated = WellbeingSettings(
            quietHoursEnabled = limits.quietHoursEnabled,
            quietHoursStart = limits.quietHoursStart,
            quietHoursEnd = limits.quietHoursEnd
        )
        wellbeingSettingsSaver(updated)
    }

    override fun recordAppStart() {
        appTimeTracker.start()
    }

    override fun recordAppStop() {
        appTimeTracker.stop()
    }

    override fun isQuietHoursActive(): Boolean {
        return wellbeingSettingsProvider().isQuietHoursActive()
    }
}
