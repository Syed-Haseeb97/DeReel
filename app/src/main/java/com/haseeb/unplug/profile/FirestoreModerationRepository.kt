package com.haseeb.unplug.profile

class FirestoreModerationRepository : ModerationRepository {
    override suspend fun block(uid: String): Result<Unit> {
        return Result.failure(NotImplementedError("FirestoreModerationRepository.block not implemented yet"))
    }

    override suspend fun report(targetType: String, targetId: String, reason: String): Result<Unit> {
        return Result.failure(NotImplementedError("FirestoreModerationRepository.report not implemented yet"))
    }

    override suspend fun blockedIds(): Result<List<String>> {
        return Result.failure(NotImplementedError("FirestoreModerationRepository.blockedIds not implemented yet"))
    }
}
