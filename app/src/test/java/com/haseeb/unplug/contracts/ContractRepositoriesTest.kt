package com.haseeb.unplug.contracts

import com.haseeb.unplug.activity.FirestoreActivityRepository
import com.haseeb.unplug.core.data.model.FeedTab
import com.haseeb.unplug.feed.FirestoreFeedRepository
import com.haseeb.unplug.feed.FirestoreLikeRepository
import com.haseeb.unplug.post.CloudinaryImageUploader
import com.haseeb.unplug.post.FirestorePostRepository
import com.haseeb.unplug.profile.FirestoreFollowRepository
import com.haseeb.unplug.profile.FirestoreModerationRepository
import com.haseeb.unplug.search.FirestoreUserRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractRepositoriesTest {

    @Test
    fun testFirestoreFeedRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestoreFeedRepository()
        val result = repo.loadPage(FeedTab.EVERYONE)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NotImplementedError)
    }

    @Test
    fun testFirestoreLikeRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestoreLikeRepository()
        val setResult = repo.setLiked("post1", true)
        assertTrue(setResult.isFailure)
        assertTrue(setResult.exceptionOrNull() is NotImplementedError)

        val countResult = repo.likeCount("post1")
        assertTrue(countResult.isFailure)
        assertTrue(countResult.exceptionOrNull() is NotImplementedError)
    }

    @Test
    fun testFirestorePostRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestorePostRepository()
        val createResult = repo.createPost("Hello world")
        assertTrue(createResult.isFailure)
        assertTrue(createResult.exceptionOrNull() is NotImplementedError)

        val authorPosts = repo.postsByAuthor("user1")
        assertTrue(authorPosts.isFailure)
        assertTrue(authorPosts.exceptionOrNull() is NotImplementedError)
    }

    @Test
    fun testCloudinaryImageUploaderExists() {
        val uploader = CloudinaryImageUploader()
        assertTrue(uploader is com.haseeb.unplug.post.ImageUploader)
    }

    @Test
    fun testFirestoreUserRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestoreUserRepository()
        val search = repo.search("test")
        assertTrue(search.isFailure)
        assertTrue(search.exceptionOrNull() is NotImplementedError)

        val user = repo.getUser("uid1")
        assertTrue(user.isFailure)
        assertTrue(user.exceptionOrNull() is NotImplementedError)

        val update = repo.updateProfile("uid1", "Name", "Bio")
        assertTrue(update.isFailure)
        assertTrue(update.exceptionOrNull() is NotImplementedError)
    }

    @Test
    fun testFirestoreFollowRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestoreFollowRepository()
        val follow = repo.follow("uid2")
        assertTrue(follow.isFailure)
        assertTrue(follow.exceptionOrNull() is NotImplementedError)

        val unfollow = repo.unfollow("uid2")
        assertTrue(unfollow.isFailure)
        assertTrue(unfollow.exceptionOrNull() is NotImplementedError)

        val isFollowing = repo.isFollowing("uid2")
        assertTrue(isFollowing.isFailure)
        assertTrue(isFollowing.exceptionOrNull() is NotImplementedError)

        val counts = repo.counts("uid2")
        assertTrue(counts.isFailure)
        assertTrue(counts.exceptionOrNull() is NotImplementedError)
    }

    @Test
    fun testFirestoreModerationRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestoreModerationRepository()
        val block = repo.block("uid2")
        assertTrue(block.isFailure)
        assertTrue(block.exceptionOrNull() is NotImplementedError)

        val report = repo.report("post", "post1", "spam")
        assertTrue(report.isFailure)
        assertTrue(report.exceptionOrNull() is NotImplementedError)

        val blockedIds = repo.blockedIds()
        assertTrue(blockedIds.isFailure)
        assertTrue(blockedIds.exceptionOrNull() is NotImplementedError)
    }

    @Test
    fun testFirestoreActivityRepositoryReturnsNotImplemented() = runBlocking {
        val repo = FirestoreActivityRepository()
        val result = repo.loadPage()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NotImplementedError)
    }
}
