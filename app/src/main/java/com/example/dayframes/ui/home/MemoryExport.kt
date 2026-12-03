package com.example.dayframes.ui.home

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

// Journal originals use the .photo suffix or video.* for short clips. Share targets may ask the provider for the actual media type.
class JournalFileProvider : FileProvider() {
    override fun getType(uri: Uri): String? {
        if (uri.pathSegments.firstOrNull() != "memories") return super.getType(uri)
        val path = uri.lastPathSegment
        if (path != null && path.startsWith("video.")) {
            val ext = path.substringAfter('.', "mp4")
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "video/mp4"
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ParcelFileDescriptor.AutoCloseInputStream(openFile(uri, "r")).use { BitmapFactory.decodeStream(it, null, bounds) }
        return bounds.outMimeType
    }
}

private fun JournalPhoto.mimeType(): String {
    if (isVideo) {
        mimeType?.takeIf { it.isNotBlank() }?.let { return it }
        val ext = file.extension.takeIf { it.isNotBlank() } ?: "mp4"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "video/mp4"
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    return bounds.outMimeType ?: throw IOException("Unknown photo format")
}

private fun JournalPhoto.exportName(mime: String): String {
    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: mime.substringAfter('/')
    return "DayFrames-$date-${id.take(8)}.$extension"
}

internal suspend fun shareMemory(context: Context, photo: JournalPhoto) {
    val intent = withContext(Dispatchers.IO) {
        val mime = photo.mimeType()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.camera", photo.file, photo.exportName(mime))
        Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    context.startActivity(Intent.createChooser(intent, null))
}

internal suspend fun saveMemoryToGallery(context: Context, photo: JournalPhoto) = withContext(Dispatchers.IO) {
    val media = if (photo.isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val mime = photo.mimeType()
    val fields = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, photo.exportName(mime))
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        if (Build.VERSION.SDK_INT >= 29) {
            val dir = if (photo.isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$dir/DayFrames")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(media, fields) ?: throw IOException("Cannot create gallery image")
    try {
        val output = resolver.openOutputStream(uri) ?: throw IOException("Cannot open gallery image")
        output.use { destination -> photo.file.inputStream().use { it.copyTo(destination) } }
        if (Build.VERSION.SDK_INT >= 29) {
            fields.clear()
            fields.put(MediaStore.Images.Media.IS_PENDING, 0)
            if (resolver.update(uri, fields, null, null) != 1) throw IOException("Cannot publish gallery image")
        }
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}
