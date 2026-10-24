package com.haseeb.unplug.profile

import com.haseeb.unplug.core.data.model.FollowCounts

class FirestoreFollowRepository : FollowRepository {
    override suspend fun follow(uid: String): Result<Unit> {
        return Result.failure(NotImplementedError("FirestoreFollowRepository.follow not implemented yet"))
    }

    override suspend fun unfollow(uid: String): Result<Unit> {
        return Result.failure(NotImplementedError("FirestoreFollowRepository.unfollow not implemented yet"))
    }

    override suspend fun isFollowing(uid: String): Result<Boolean> {
        return Result.failure(NotImplementedError("FirestoreFollowRepository.isFollowing not implemented yet"))
    }

    override suspend fun counts(uid: String): Result<FollowCounts> {
        return Result.failure(NotImplementedError("FirestoreFollowRepository.counts not implemented yet"))
    }
}
