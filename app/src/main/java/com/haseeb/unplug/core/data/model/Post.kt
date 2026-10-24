package com.haseeb.unplug.core.data.model

data class Post(
    val id: String,
    val authorId: String,
    val authorUsername: String,
    val authorPhotoUrl: String? = null,
    val text: String,
    val imageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val likeCount: Long = 0L,
    val likedByMe: Boolean = false
)
