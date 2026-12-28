package com.example.dmsonly.web

import org.json.JSONArray
import org.json.JSONObject

data class StoryTrayItem(
    val username: String,
    val fullName: String,
    val avatarUrl: String,
    val hasUnseen: Boolean,
    val isCloseFriends: Boolean,
) {
    val storyUrl: String
        get() = "https://www.instagram.com/stories/$username/"
}

/**
 * Parses and sanitizes the lightweight story tray payload sent from the
 * logged-in Instagram WebView session.
 */
object StoryTrayParser {
    private const val MAX_ITEMS = 25

    fun parse(rawJson: String?): List<StoryTrayItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val seenUsernames = HashSet<String>()
        val items = mutableListOf<StoryTrayItem>()

        for (index in 0 until array.length()) {
            if (items.size >= MAX_ITEMS) break
            val obj = array.optJSONObject(index) ?: continue
            val sanitizedProfile = InstagramRoutes.sanitizeProfileUrl(
                "https://www.instagram.com/${obj.optString("username").trim()}/"
            ) ?: continue
            val username = sanitizedProfile
                .removePrefix("https://www.instagram.com/")
                .trimEnd('/')
            val lower = username.lowercase()
            if (!seenUsernames.add(lower)) continue

            val rawAvatar = obj.optString("avatarUrl").trim()
            val avatarUrl = if (rawAvatar.startsWith("https://")) rawAvatar else ""
            val fullName = obj.optString("fullName").trim().take(40)
            val hasUnseen = obj.optBoolean("hasUnseen", false)
            val isCloseFriends = obj.optBoolean("isCloseFriends", false)

            items.add(
                StoryTrayItem(
                    username = username,
                    fullName = fullName.ifBlank { username },
                    avatarUrl = avatarUrl,
                    hasUnseen = hasUnseen,
                    isCloseFriends = isCloseFriends,
                )
            )
        }

        // Show unseen stories first while keeping relative order stable.
        return items.sortedWith(
            compareByDescending<StoryTrayItem> { it.hasUnseen }
                .thenByDescending { it.isCloseFriends && it.hasUnseen }
        )
    }

    fun buildJsSamplePayload(items: List<StoryTrayItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("username", item.username)
                    .put("fullName", item.fullName)
                    .put("avatarUrl", item.avatarUrl)
                    .put("hasUnseen", item.hasUnseen)
                    .put("isCloseFriends", item.isCloseFriends)
            )
        }
        return array.toString()
    }
}
