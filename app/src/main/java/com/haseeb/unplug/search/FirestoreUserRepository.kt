package com.haseeb.unplug.search

import com.haseeb.unplug.core.data.model.UserProfile

class FirestoreUserRepository : UserRepository {
    override suspend fun search(query: String): Result<List<UserProfile>> {
        return Result.failure(NotImplementedError("FirestoreUserRepository.search not implemented yet"))
    }

    override suspend fun getUser(uid: String): Result<UserProfile?> {
        return Result.failure(NotImplementedError("FirestoreUserRepository.getUser not implemented yet"))
    }

    override suspend fun updateProfile(
        uid: String,
        displayName: String,
        bio: String,
        photoUrl: String?
    ): Result<UserProfile> {
        return Result.failure(NotImplementedError("FirestoreUserRepository.updateProfile not implemented yet"))
    }
}
