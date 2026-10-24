package com.haseeb.unplug.profile

import com.haseeb.unplug.core.data.model.FollowCounts

interface FollowRepository {
    suspend fun follow(uid: String): Result<Unit>
    suspend fun unfollow(uid: String): Result<Unit>
    suspend fun isFollowing(uid: String): Result<Boolean>
    suspend fun counts(uid: String): Result<FollowCounts>
}
