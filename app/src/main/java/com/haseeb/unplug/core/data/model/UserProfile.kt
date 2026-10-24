package com.haseeb.unplug.core.data.model

data class UserProfile(
    val uid: String,
    val username: String,
    val displayName: String,
    val photoUrl: String? = null,
    val bio: String = ""
)
