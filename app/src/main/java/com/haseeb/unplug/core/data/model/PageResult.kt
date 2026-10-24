package com.haseeb.unplug.core.data.model

data class PageResult<T>(
    val items: List<T>,
    val nextCursor: String? = null
)
