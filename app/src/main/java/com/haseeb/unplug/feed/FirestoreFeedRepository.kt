package com.haseeb.unplug.feed

import com.haseeb.unplug.core.data.model.FeedTab
import com.haseeb.unplug.core.data.model.PageResult
import com.haseeb.unplug.core.data.model.Post

class FirestoreFeedRepository : FeedRepository {
    override suspend fun loadPage(tab: FeedTab, cursor: String?): Result<PageResult<Post>> {
        return Result.failure(NotImplementedError("FirestoreFeedRepository.loadPage not implemented yet"))
    }
}
