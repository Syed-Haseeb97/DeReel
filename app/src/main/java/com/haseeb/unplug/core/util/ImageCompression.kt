package com.haseeb.unplug.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class CompressedImage(val bytes: ByteArray, val mimeType: String = "image/jpeg")

class ImageTooLargeException : IllegalArgumentException("Image is larger than 5 MB after compression")

fun compressImage(context: Context, uri: Uri): Result<CompressedImage> = runCatching {
    val source = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
        ?: error("Could not read the selected image")
    val longest = max(source.width, source.height)
    val scale = minOf(1f, 1080f / longest)
    val resized = if (scale < 1f) Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true) else source
    val output = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 80, output)
    if (resized !== source) resized.recycle()
    source.recycle()
    val bytes = output.toByteArray()
    if (bytes.size > 5 * 1024 * 1024) throw ImageTooLargeException()
    CompressedImage(bytes)
}
