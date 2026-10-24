package com.haseeb.unplug.post

import com.haseeb.unplug.core.data.model.PageResult
import com.haseeb.unplug.core.data.model.Post

interface PostRepository {
    suspend fun createPost(text: String, imageUrl: String? = null): Result<Post>
    suspend fun postsByAuthor(uid: String, cursor: String? = null): Result<PageResult<Post>>
}
