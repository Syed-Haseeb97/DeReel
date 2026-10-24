package com.haseeb.unplug.feed

class FirestoreLikeRepository : LikeRepository {
    override suspend fun setLiked(postId: String, liked: Boolean): Result<Unit> {
        return Result.failure(NotImplementedError("FirestoreLikeRepository.setLiked not implemented yet"))
    }

    override suspend fun likeCount(postId: String): Result<Long> {
        return Result.failure(NotImplementedError("FirestoreLikeRepository.likeCount not implemented yet"))
    }
}
