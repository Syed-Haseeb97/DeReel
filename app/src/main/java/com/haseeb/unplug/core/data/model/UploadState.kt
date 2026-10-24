package com.haseeb.unplug.core.data.model

sealed interface UploadState {
    data class Progress(val percentage: Float = 0f) : UploadState
    data class Done(val url: String) : UploadState
    data class Failed(val message: String) : UploadState
}
