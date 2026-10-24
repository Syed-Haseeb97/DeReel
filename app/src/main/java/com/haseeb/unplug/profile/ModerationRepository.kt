package com.haseeb.unplug.profile

interface ModerationRepository {
    suspend fun block(uid: String): Result<Unit>
    suspend fun report(targetType: String, targetId: String, reason: String): Result<Unit>
    suspend fun blockedIds(): Result<List<String>>
}
