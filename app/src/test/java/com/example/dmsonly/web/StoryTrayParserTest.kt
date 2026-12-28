package com.example.dmsonly.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryTrayParserTest {

    @Test
    fun parsesSanitizesDeduplicatesAndSortsUnseenStoriesFirst() {
        val raw = """
            [
              {"username":"seen_friend","fullName":"Seen Friend","avatarUrl":"https://cdn.example/1.jpg","hasUnseen":false,"isCloseFriends":false},
              {"username":"new_friend","fullName":"New Friend","avatarUrl":"https://cdn.example/2.jpg","hasUnseen":true,"isCloseFriends":false},
              {"username":"NEW_FRIEND","fullName":"Duplicate","avatarUrl":"https://cdn.example/dup.jpg","hasUnseen":true,"isCloseFriends":false},
              {"username":"bestie","fullName":"Bestie","avatarUrl":"http://insecure.example/3.jpg","hasUnseen":true,"isCloseFriends":true},
              {"username":"reels","fullName":"Reserved","avatarUrl":"https://cdn.example/4.jpg","hasUnseen":true,"isCloseFriends":false},
              {"username":"bad/user","fullName":"Invalid","avatarUrl":"https://cdn.example/5.jpg","hasUnseen":true,"isCloseFriends":false}
            ]
        """.trimIndent()

        val items = StoryTrayParser.parse(raw)
        assertEquals(3, items.size)
        assertEquals("bestie", items[0].username)
        assertTrue(items[0].isCloseFriends)
        assertEquals("", items[0].avatarUrl) // non-https stripped
        assertEquals("https://www.instagram.com/bestie/", items[0].storyUrl.replace("/stories/", "/"))
        assertEquals("https://www.instagram.com/stories/bestie/", items[0].storyUrl)

        assertEquals("new_friend", items[1].username)
        assertTrue(items[1].hasUnseen)
        assertEquals("seen_friend", items[2].username)
        assertFalse(items[2].hasUnseen)
    }

    @Test
    fun malformedOrEmptyPayloadReturnsEmptyList() {
        assertTrue(StoryTrayParser.parse(null).isEmpty())
        assertTrue(StoryTrayParser.parse("").isEmpty())
        assertTrue(StoryTrayParser.parse("{not-an-array}").isEmpty())
    }
}
