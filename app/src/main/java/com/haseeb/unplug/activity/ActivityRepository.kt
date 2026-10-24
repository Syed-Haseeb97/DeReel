package com.haseeb.unplug.activity

import com.haseeb.unplug.core.data.model.ActivityItem
import com.haseeb.unplug.core.data.model.PageResult

interface ActivityRepository {
    suspend fun loadPage(cursor: String? = null): Result<PageResult<ActivityItem>>
}
