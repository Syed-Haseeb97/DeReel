package com.haseeb.unplug.search

import com.haseeb.unplug.core.data.model.UserProfile

interface UserRepository {
    suspend fun search(query: String): Result<List<UserProfile>>
    suspend fun getUser(uid: String): Result<UserProfile?>
    suspend fun updateProfile(uid: String, displayName: String, bio: String, photoUrl: String? = null): Result<UserProfile>
}
