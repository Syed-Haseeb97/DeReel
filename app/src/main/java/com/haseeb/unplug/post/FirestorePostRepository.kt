package com.haseeb.unplug.post

import com.haseeb.unplug.core.data.model.PageResult
import com.haseeb.unplug.core.data.model.Post

class FirestorePostRepository : PostRepository {
    override suspend fun createPost(text: String, imageUrl: String?): Result<Post> {
        return Result.failure(NotImplementedError("FirestorePostRepository.createPost not implemented yet"))
    }

    override suspend fun postsByAuthor(uid: String, cursor: String?): Result<PageResult<Post>> {
        return Result.failure(NotImplementedError("FirestorePostRepository.postsByAuthor not implemented yet"))
    }
}
