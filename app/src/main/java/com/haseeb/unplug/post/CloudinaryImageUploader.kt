package com.haseeb.unplug.post

import android.net.Uri
import com.haseeb.unplug.core.data.model.UploadState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class CloudinaryImageUploader : ImageUploader {
    override fun upload(uri: Uri): Flow<UploadState> = flow {
        emit(UploadState.Failed("CloudinaryImageUploader.upload not implemented yet"))
    }
}
