package com.haseeb.unplug.activity

import com.haseeb.unplug.core.data.model.ActivityItem
import com.haseeb.unplug.core.data.model.PageResult

class FirestoreActivityRepository : ActivityRepository {
    override suspend fun loadPage(cursor: String?): Result<PageResult<ActivityItem>> {
        return Result.failure(NotImplementedError("FirestoreActivityRepository.loadPage not implemented yet"))
    }
}
