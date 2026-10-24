package com.haseeb.unplug.contracts

import com.haseeb.unplug.core.data.model.ActivityItem
import com.haseeb.unplug.core.data.model.FeedTab
import com.haseeb.unplug.core.data.model.FollowCounts
import com.haseeb.unplug.core.data.model.PageResult
import com.haseeb.unplug.core.data.model.Post
import com.haseeb.unplug.core.data.model.UploadState
import com.haseeb.unplug.core.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractModelsTest {

    @Test
    fun testUserProfile() {
        val user = UserProfile(
            uid = "user123",
            username = "alice",
            displayName = "Alice Wonderland",
            photoUrl = "https://example.com/avatar.jpg",
            bio = "Hello world"
        )
        assertEquals("user123", user.uid)
        assertEquals("alice", user.username)
        assertEquals("Alice Wonderland", user.displayName)
        assertEquals("https://example.com/avatar.jpg", user.photoUrl)
        assertEquals("Hello world", user.bio)
    }

    @Test
    fun testPost() {
        val post = Post(
            id = "post1",
            authorId = "user123",
            authorUsername = "alice",
            authorPhotoUrl = null,
            text = "First post",
            imageUrl = "https://example.com/post.jpg",
            createdAt = 1000L,
            likeCount = 5L,
            likedByMe = true
        )
        assertEquals("post1", post.id)
        assertEquals("user123", post.authorId)
        assertEquals("alice", post.authorUsername)
        assertNull(post.authorPhotoUrl)
        assertEquals("First post", post.text)
        assertEquals("https://example.com/post.jpg", post.imageUrl)
        assertEquals(1000L, post.createdAt)
        assertEquals(5L, post.likeCount)
        assertTrue(post.likedByMe)
    }

    @Test
    fun testPageResult() {
        val result = PageResult(
            items = listOf("item1", "item2"),
            nextCursor = "cursor123"
        )
        assertEquals(2, result.items.size)
        assertEquals("cursor123", result.nextCursor)
    }

    @Test
    fun testFeedTabEnum() {
        val tabs = FeedTab.entries
        assertTrue(tabs.contains(FeedTab.FOLLOWING))
        assertTrue(tabs.contains(FeedTab.EVERYONE))
        assertEquals(2, tabs.size)
    }

    @Test
    fun testActivityItem() {
        val item = ActivityItem(
            id = "act1",
            type = "like",
            actorId = "user2",
            actorUsername = "bob",
            actorPhotoUrl = null,
            targetPostId = "post1",
            createdAt = 2000L
        )
        assertEquals("act1", item.id)
        assertEquals("like", item.type)
        assertEquals("user2", item.actorId)
        assertEquals("bob", item.actorUsername)
        assertNull(item.actorPhotoUrl)
        assertEquals("post1", item.targetPostId)
        assertEquals(2000L, item.createdAt)
    }

    @Test
    fun testUploadState() {
        val progress: UploadState = UploadState.Progress(0.5f)
        val done: UploadState = UploadState.Done("https://example.com/image.jpg")
        val failed: UploadState = UploadState.Failed("Network error")

        assertEquals(0.5f, (progress as UploadState.Progress).percentage, 0.001f)
        assertEquals("https://example.com/image.jpg", (done as UploadState.Done).url)
        assertEquals("Network error", (failed as UploadState.Failed).message)
    }

    @Test
    fun testFollowCounts() {
        val counts = FollowCounts(followers = 10L, following = 20L, posts = 30L)
        assertEquals(10L, counts.followers)
        assertEquals(20L, counts.following)
        assertEquals(30L, counts.posts)
    }
}
