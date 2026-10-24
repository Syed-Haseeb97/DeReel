package com.haseeb.unplug.focus

data class FocusUsage(
    val todaySeconds: Long = 0L,
    val yesterdaySeconds: Long = 0L,
    val last7DaysSeconds: Long = 0L
)

data class FocusLimits(
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "23:00",
    val quietHoursEnd: String = "07:00",
    val dailyLimitSeconds: Long = 0L
)

interface FocusRepository {
    suspend fun getUsage(): Result<FocusUsage>
    suspend fun getLimits(): Result<FocusLimits>
    suspend fun setLimits(limits: FocusLimits): Result<Unit>
    fun recordAppStart()
    fun recordAppStop()
    fun isQuietHoursActive(): Boolean
}
