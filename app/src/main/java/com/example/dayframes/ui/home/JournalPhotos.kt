package com.example.dayframes.ui.home

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import java.time.OffsetDateTime
import java.util.UUID
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDate

internal data class JournalState(
    val photos: List<JournalPhoto> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val streakIncrease: StreakIncrease? = null,
)

internal class JournalPhotos(app: Application) : AndroidViewModel(app) {
    private val appContext: Context = app
    private val store = MemoryStore(File(app.filesDir, "memories"), ::imageTitle)
    private val mutableState = MutableStateFlow(JournalState())
    val state = mutableState.asStateFlow()

    private val initialLoad = viewModelScope.launch {
        val photos = withContext(Dispatchers.IO) { store.load().map { it.withImageDimensions() } }
        mutableState.update { current ->
            val merged = (current.photos + photos).distinctBy { it.id }.sortedWith(newestMemoryFirst)
            current.copy(photos = merged, loading = false)
        }
    }

    fun save(
        day: LocalDate,
        source: Uri,
        id: UUID = UUID.randomUUID(),
        capturedAt: OffsetDateTime = OffsetDateTime.now(),
        caption: String? = null,
        location: String? = null,
        mood: String? = null,
        onSaved: ((JournalPhoto) -> Unit)? = null,
    ) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                initialLoad.join()
                val photo = withContext(Dispatchers.IO) {
                    val pathHint = source.lastPathSegment.orEmpty()
                    val detectedMime = appContext.contentResolver.getType(source)
                        ?: when {
                            pathHint.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
                            pathHint.endsWith(".mov", ignoreCase = true) -> "video/quicktime"
                            pathHint.endsWith(".webm", ignoreCase = true) -> "video/webm"
                            else -> null
                        }
                    val isVideo = detectedMime?.startsWith("video/") == true ||
                        pathHint.contains("video.", ignoreCase = true) ||
                        pathHint.endsWith(".mp4", ignoreCase = true)
                    if (isVideo) {
                        val extension = MimeTypeMap.getSingleton()
                            .getExtensionFromMimeType(detectedMime)
                            ?.takeIf { it.isNotBlank() }
                            ?: "mp4"
                        val durationMs = readVideoDuration(appContext, source)
                        store.append(
                            id = id,
                            day = day,
                            capturedAt = capturedAt,
                            caption = caption,
                            location = location,
                            mood = mood,
                            mediaType = MediaType.Video,
                            mimeType = detectedMime,
                            durationMs = durationMs,
                            fileName = "video.$extension",
                        ) { temp ->
                            temp.outputStream().use { output ->
                                val input = appContext.contentResolver.openInputStream(source)
                                    ?: throw IOException("Unreadable video")
                                input.use { it.copyTo(output) }
                            }
                            readVideoMetadata(temp) ?: throw IOException("Invalid video")
                        }.withImageDimensions()
                    } else {
                        store.append(id, day, capturedAt, caption, location, mood) { temp ->
                            temp.outputStream().use { output ->
                                val input = appContext.contentResolver.openInputStream(source)
                                    ?: throw IOException("Unreadable photo")
                                input.use { it.copyTo(output) }
                            }
                            val preview = decodePhoto(temp, 256) ?: throw IOException("Invalid image")
                            preview.recycle()
                        }.withImageDimensions()
                    }
                }
                val today = LocalDate.now()
                mutableState.update { old ->
                    val increase = detectStreakIncrease(old.photos.mapTo(mutableSetOf()) { it.date }, photo.date, today)
                    old.copy(
                        photos = (old.photos + photo).distinctBy { it.id }.sortedWith(newestMemoryFirst),
                        streakIncrease = increase ?: old.streakIncrease,
                    )
                }
                onSaved?.invoke(photo)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(saveFailed = true) }
            } finally {
                mutableState.update { it.copy(saving = false) }
            }
        }
    }

    fun dismissStreakIncrease(increase: StreakIncrease) {
        mutableState.update { current ->
            if (current.streakIncrease == increase) current.copy(streakIncrease = null) else current
        }
    }

    private val changes = Mutex()

    suspend fun edit(photo: JournalPhoto, caption: String, location: String, mood: String?) =
        withContext(NonCancellable + Dispatchers.IO) {
            changes.withLock {
                val updated = store.edit(photo, caption, location, mood)
                mutableState.update { state ->
                    state.copy(photos = state.photos.map { if (it.id == updated.id) updated else it })
                }
            }
        }

    suspend fun togglePin(photo: JournalPhoto): JournalPhoto =
        withContext(NonCancellable + Dispatchers.IO) {
            changes.withLock {
                val updated = store.setPinned(photo, !photo.pinned)
                mutableState.update { state ->
                    state.copy(photos = state.photos.map { if (it.id == updated.id) updated else it })
                }
                updated
            }
        }

    suspend fun delete(photo: JournalPhoto) = withContext(NonCancellable + Dispatchers.IO) {
        changes.withLock {
            store.delete(photo)
            mutableState.update { state -> state.copy(photos = state.photos.filterNot { it.id == photo.id }) }
        }
    }

    suspend fun deleteAll() = withContext(NonCancellable + Dispatchers.IO) {
        changes.withLock {
            store.deleteAll()
            mutableState.update { state -> state.copy(photos = emptyList()) }
        }
    }

    fun clearError() { mutableState.update { it.copy(saveFailed = false) } }
}

// Read only the header so the list can lay out legacy photos before loading thumbnails.
internal fun JournalPhoto.withImageDimensions(): JournalPhoto {
    if (isVideo) {
        val meta = readVideoMetadata(file) ?: return this
        val ratio = meta.aspectRatio
        return copy(
            aspectRatio = ratio ?: aspectRatio,
            durationMs = durationMs ?: meta.durationMs,
        )
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return this
    val orientation = runCatching {
        ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val ratio = if (orientation in 5..8) bounds.outHeight.toFloat() / bounds.outWidth
        else bounds.outWidth.toFloat() / bounds.outHeight
    return copy(aspectRatio = ratio)
}

internal data class VideoMeta(
    val durationMs: Long?,
    val aspectRatio: Float?,
)

private fun readVideoDuration(context: Context, uri: Uri): Long? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

internal fun readVideoMetadata(file: File): VideoMeta? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.path)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val ratio = if (width != null && height != null && width > 0 && height > 0) {
            if (rotation == 90 || rotation == 270) height.toFloat() / width else width.toFloat() / height
        } else null
        val frame = retriever.getFrameAtTime(0)
        if (frame == null && ratio == null) return null
        frame?.recycle()
        VideoMeta(durationMs = duration, aspectRatio = ratio)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

internal fun decodeMediaThumbnail(photo: JournalPhoto, longest: Int): Bitmap? =
    if (photo.isVideo) decodeVideoThumbnail(photo.file, longest) else decodePhoto(photo.file, longest)

internal fun decodeVideoThumbnail(file: File, longest: Int): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.path)
        val raw = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(-1)
            ?: return null
        val maxSide = maxOf(raw.width, raw.height).coerceAtLeast(1)
        if (maxSide <= longest) return raw
        val scale = longest.toFloat() / maxSide
        val w = (raw.width * scale).toInt().coerceAtLeast(1)
        val h = (raw.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(raw, w, h, true).also {
            if (it !== raw) raw.recycle()
        }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun imageTitle(file: File): String? = runCatching {
    ExifInterface(file.path).getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION)?.trim()?.ifBlank { null }
}.getOrNull()

internal fun cameraUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.camera", file)

internal fun decodePhoto(file: File, longest: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val scale = (longest.toDouble() / maxOf(info.size.width, info.size.height)).coerceAtMost(1.0)
            decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1))
        }
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, options)
    if (options.outWidth <= 0 || options.outHeight <= 0) return null
    options.inJustDecodeBounds = false
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize.coerceAtLeast(1) > longest * 2) {
        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
    }
    val bitmap = BitmapFactory.decodeFile(file.path, options) ?: return null
    val exif = try { ExifInterface(file.path) } catch (_: IOException) { return bitmap }
    val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
    val transform = Matrix().apply {
        when (orientation) {
            2 -> setScale(-1f, 1f)
            3 -> setRotate(180f)
            4 -> setScale(1f, -1f)
            5 -> { setRotate(90f); postScale(-1f, 1f) }
            6 -> setRotate(90f)
            7 -> { setRotate(-90f); postScale(-1f, 1f) }
            8 -> setRotate(-90f)
            else -> return bitmap
        }
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        .also { if (it !== bitmap) bitmap.recycle() }
}
