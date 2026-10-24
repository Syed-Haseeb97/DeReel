package com.haseeb.unplug.feed

interface LikeRepository {
    suspend fun setLiked(postId: String, liked: Boolean): Result<Unit>
    suspend fun likeCount(postId: String): Result<Long>
}
