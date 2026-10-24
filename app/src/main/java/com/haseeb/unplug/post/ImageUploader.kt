package com.haseeb.unplug.post

import android.net.Uri
import com.haseeb.unplug.core.data.model.UploadState
import kotlinx.coroutines.flow.Flow

interface ImageUploader {
    fun upload(uri: Uri): Flow<UploadState>
}
