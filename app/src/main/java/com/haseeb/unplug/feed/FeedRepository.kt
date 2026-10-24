package com.haseeb.unplug.feed

import com.haseeb.unplug.core.data.model.FeedTab
import com.haseeb.unplug.core.data.model.PageResult
import com.haseeb.unplug.core.data.model.Post

interface FeedRepository {
    suspend fun loadPage(tab: FeedTab, cursor: String? = null): Result<PageResult<Post>>
}
