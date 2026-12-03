package com.example.dayframes.ui.home

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.Properties
import java.util.UUID

internal enum class MediaType { Photo, Video }

internal data class JournalPhoto(
    val id: String,
    val date: LocalDate,
    val file: File,
    val revision: Long,
    val title: String? = null,
    val capturedAt: OffsetDateTime? = null,
    val location: String? = null,
    val mood: String? = null,
    val aspectRatio: Float? = null,
    val mediaType: MediaType = MediaType.Photo,
    val mimeType: String? = null,
    val durationMs: Long? = null,
    val pinned: Boolean = false,
)

internal val JournalPhoto.isVideo: Boolean
    get() = mediaType == MediaType.Video

internal val newestMemoryFirst = compareByDescending<JournalPhoto> { it.date }
    .thenByDescending { it.capturedAt?.toInstant()?.toEpochMilli() ?: it.revision }
    .thenBy { it.id }

internal class MemoryStore(private val root: File, private val imageTitle: (File) -> String?) {
    fun load(): List<JournalPhoto> = root.listFiles().orEmpty().mapNotNull { entry ->
        when {
            entry.isFile && entry.extension == "photo" -> {
                val date = runCatching { LocalDate.parse(entry.nameWithoutExtension) }.getOrNull()
                date?.let {
                    val photo = JournalPhoto(entry.nameWithoutExtension, it, entry, entry.lastModified())
                    val sidecar = metadataFile(photo)
                    if (sidecar.exists()) readDetails(photo, sidecar) else photo.copy(title = imageTitle(entry))
                }
            }
            entry.isDirectory && !entry.name.startsWith(".") -> runCatching { readEntry(entry) }.getOrNull()
            else -> null
        }
    }.sortedWith(newestMemoryFirst)

    fun append(
        id: UUID, day: LocalDate, capturedAt: OffsetDateTime, caption: String?, location: String?, mood: String?,
        mediaType: MediaType = MediaType.Photo,
        mimeType: String? = null,
        durationMs: Long? = null,
        fileName: String = if (mediaType == MediaType.Video) "video.mp4" else "image.photo",
        writeImage: (File) -> Unit,
    ): JournalPhoto {
        root.mkdirs()
        val target = File(root, id.toString())
        if (target.exists()) return readEntry(target)
        val staging = Files.createTempDirectory(root.toPath(), ".import-").toFile()
        try {
            val media = File(staging, fileName)
            writeImage(media)
            val metadata = Properties().apply {
                setProperty("date", day.toString())
                setProperty("capturedAt", capturedAt.toString())
                if (mediaType == MediaType.Video) setProperty("mediaType", "video")
                if (fileName != "image.photo") setProperty("mediaFile", fileName)
                mimeType?.trim()?.takeIf { it.isNotEmpty() }?.let { setProperty("mimeType", it) }
                durationMs?.takeIf { it >= 0L }?.let { setProperty("durationMs", it.toString()) }
                val title = if (mediaType == MediaType.Photo) caption ?: imageTitle(media) else caption
                title?.trim()?.takeIf { it.isNotEmpty() }?.let { setProperty("caption", it) }
                location?.trim()?.takeIf { it.isNotEmpty() }?.let { setProperty("location", it) }
                mood?.let { setProperty("mood", it) }
            }
            File(staging, "memory.properties").outputStream().use { metadata.store(it, null) }
            Files.move(staging.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
            return readEntry(target)
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun metadataFile(photo: JournalPhoto): File =
        if (photo.file.parentFile == root) File(root, "${photo.id}.properties")
        else File(photo.file.parentFile, "memory.properties")

    fun edit(
        photo: JournalPhoto,
        caption: String?,
        location: String?,
        mood: String?,
        pinned: Boolean = photo.pinned,
    ): JournalPhoto {
        if (!photo.file.isFile) throw IOException("Missing memory photo")
        val fields = Properties().apply {
            setProperty("date", photo.date.toString())
            photo.capturedAt?.let { setProperty("capturedAt", it.toString()) }
            if (photo.mediaType == MediaType.Video) setProperty("mediaType", "video")
            if (photo.file.parentFile != root && photo.file.name != "image.photo") {
                setProperty("mediaFile", photo.file.name)
            }
            photo.mimeType?.let { setProperty("mimeType", it) }
            photo.durationMs?.let { setProperty("durationMs", it.toString()) }
            caption?.trim()?.takeIf { it.isNotEmpty() }?.let { setProperty("caption", it) }
            location?.trim()?.takeIf { it.isNotEmpty() }?.let { setProperty("location", it) }
            mood?.let { setProperty("mood", it) }
            if (pinned) setProperty("pinned", "true")
        }
        val destination = metadataFile(photo)
        val temp = File.createTempFile(".edit-", ".tmp", destination.parentFile)
        try {
            temp.outputStream().use { fields.store(it, null) }
            Files.move(temp.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temp.delete()
        }
        return photo.copy(
            title = fields.getProperty("caption"),
            location = fields.getProperty("location"),
            mood = fields.getProperty("mood"),
            pinned = pinned,
        )
    }

    fun setPinned(photo: JournalPhoto, pinned: Boolean): JournalPhoto =
        edit(photo, photo.title, photo.location, photo.mood, pinned = pinned)

    fun deleteAll() {
        root.listFiles().orEmpty().forEach { entry ->
            entry.deleteRecursively()
        }
    }

    fun delete(photo: JournalPhoto) {
        if (photo.file.parentFile == root) {
            Files.deleteIfExists(photo.file.toPath())
            metadataFile(photo).delete()
        } else {
            val entry = photo.file.parentFile!!
            val removed = File(root, ".deleted-${UUID.randomUUID()}")
            Files.move(entry.toPath(), removed.toPath(), StandardCopyOption.ATOMIC_MOVE)
            removed.deleteRecursively()
        }
    }

    private fun readDetails(photo: JournalPhoto, sidecar: File): JournalPhoto {
        val fields = Properties().apply { sidecar.inputStream().use { load(it) } }
        return photo.copy(
            title = fields.getProperty("caption"),
            location = fields.getProperty("location"),
            mood = fields.getProperty("mood"),
            pinned = fields.getProperty("pinned") == "true",
        )
    }

    private fun readEntry(entry: File): JournalPhoto {
        val fields = Properties().apply {
            File(entry, "memory.properties").inputStream().use { load(it) }
        }
        val mediaType = if (fields.getProperty("mediaType") == "video") MediaType.Video else MediaType.Photo
        val mediaName = fields.getProperty("mediaFile") ?: "image.photo"
        val media = File(entry, mediaName)
        if (!media.isFile) throw IOException("Missing memory photo")
        val durationMs = fields.getProperty("durationMs")?.toLongOrNull()
        return JournalPhoto(
            id = entry.name,
            date = LocalDate.parse(fields.getProperty("date")),
            file = media,
            revision = media.lastModified(),
            title = fields.getProperty("caption"),
            capturedAt = OffsetDateTime.parse(fields.getProperty("capturedAt")),
            location = fields.getProperty("location"),
            mood = fields.getProperty("mood"),
            mediaType = mediaType,
            mimeType = fields.getProperty("mimeType"),
            durationMs = durationMs,
            pinned = fields.getProperty("pinned") == "true",
        )
    }
}
