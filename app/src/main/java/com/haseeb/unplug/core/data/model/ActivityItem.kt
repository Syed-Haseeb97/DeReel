package com.haseeb.unplug.core.data.model

data class ActivityItem(
    val id: String,
    val type: String,
    val actorId: String,
    val actorUsername: String,
    val actorPhotoUrl: String? = null,
    val targetPostId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
