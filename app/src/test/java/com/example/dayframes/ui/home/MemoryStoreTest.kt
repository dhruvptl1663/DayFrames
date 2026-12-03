package com.example.dayframes.ui.home

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.OffsetDateTime
import java.util.UUID

class MemoryStoreTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun sameDayMemoriesAndLegacyPhotoSurviveReloadAndRetry() {
        val root = folder.newFolder("memories")
        val store = MemoryStore(root) { null }
        val morning = OffsetDateTime.parse("2026-11-30T08:15:00+05:30")
        val day = morning.toLocalDate()
        File(root, "$day.photo").apply { writeText("legacy"); setLastModified(1) }
        val first = store.append(UUID.randomUUID(), day, morning, "Breakfast", "Surat", "Happy") { it.writeText("first") }
        val secondId = UUID.randomUUID()
        val second = store.append(secondId, day, morning.plusHours(8), "", "", null) { it.writeText("second") }
        store.append(secondId, day, morning, null, null, null) { fail("Retry rewrote the image") }
        val loaded = MemoryStore(root) { null }.load()
        assertEquals(listOf(second.id, first.id, day.toString()), loaded.map { it.id })
        assertEquals(listOf("second", "first", "legacy"), loaded.map { it.file.readText() })
        assertEquals(first, loaded[1])
        assertEquals("Breakfast", loaded[1].title)
        assertEquals("Surat", loaded[1].location)
        assertEquals("Happy", loaded[1].mood)
        assertNull(loaded[0].title)
    }

    @Test fun editingAndDeletingOneMemoryPreservesItsSameDayNeighbor() {
        val store = MemoryStore(folder.root) { null }
        val time = OffsetDateTime.parse("2026-11-30T17:42:00+05:30")
        val photo = store.append(UUID.randomUUID(), time.toLocalDate(), time, "Wave", null, null) { it.writeText("original") }
        val neighbor = store.append(UUID.randomUUID(), time.toLocalDate(), time.plusMinutes(5), null, null, null) {
            it.writeText("neighbor")
        }
        val edited = store.edit(photo, " Last wave ", " Ocean Beach ", "Calm")
        assertEquals(photo.copy(title = "Last wave", location = "Ocean Beach", mood = "Calm"), edited)
        assertEquals(listOf(neighbor, edited), store.load())
        assertEquals("original", edited.file.readText())
        store.delete(edited)
        assertEquals(listOf(neighbor), store.load())
        assertFalse(edited.file.exists())
    }

    @Test fun legacyPhotoCanClearItsOriginalCaptionAndBeDeleted() {
        val store = MemoryStore(folder.root) { "Original caption" }
        val image = File(folder.root, "2026-11-30.photo").apply { writeText("original") }
        val legacy = store.load().single()
        val edited = store.edit(legacy, "", "Surat", "Happy")
        assertEquals(legacy.copy(title = null, location = "Surat", mood = "Happy"), edited)
        assertEquals(edited, store.load().single())
        store.delete(edited)
        assertFalse(image.exists())
        assertTrue(folder.root.listFiles()!!.isEmpty())
    }

    @Test fun interruptedImportCanRetryWithoutPublishingPartialMemory() {
        val store = MemoryStore(folder.root) { null }
        val time = OffsetDateTime.now()
        val id = UUID.randomUUID()
        try {
            store.append(id, time.toLocalDate(), time, null, null, null) {
                it.writeText("partial")
                throw IOException()
            }
            fail("Expected import failure")
        } catch (_: IOException) { }
        assertTrue(store.load().isEmpty())
        store.append(id, time.toLocalDate(), time, null, null, null) { it.writeText("complete") }
        assertEquals("complete", store.load().single().file.readText())
    }

    @Test fun videoMemoryPersistsMetadataAcrossReloadAndEdit() {
        val store = MemoryStore(folder.root) { null }
        val time = OffsetDateTime.parse("2026-12-03T18:10:00+05:30")
        val id = UUID.randomUUID()
        val saved = store.append(
            id = id,
            day = time.toLocalDate(),
            capturedAt = time,
            caption = "Evening walk",
            location = null,
            mood = null,
            mediaType = MediaType.Video,
            mimeType = "video/mp4",
            durationMs = 8500L,
            fileName = "video.mp4",
        ) { it.writeText("video-bytes") }

        assertTrue(saved.isVideo)
        assertEquals("video.mp4", saved.file.name)
        assertEquals(8500L, saved.durationMs)
        assertEquals("video/mp4", saved.mimeType)

        val reloaded = store.load().single()
        assertEquals(saved, reloaded)

        val edited = store.edit(reloaded, "Quiet dusk", "Park", "Calm")
        assertTrue(edited.isVideo)
        assertEquals("Quiet dusk", edited.title)
        assertEquals(8500L, edited.durationMs)
        assertEquals(edited, store.load().single())
    }

    @Test fun pinningAndDeletingAllMemoriesPersistsAcrossReload() {
        val store = MemoryStore(folder.root) { null }
        val time = OffsetDateTime.parse("2026-12-03T14:14:00+05:30")
        val first = store.append(UUID.randomUUID(), time.toLocalDate(), time, "Lunch", "Paris, 11th", "Calm") {
            it.writeText("first")
        }
        val second = store.append(UUID.randomUUID(), time.toLocalDate(), time.plusHours(2), "Walk", null, "Happy") {
            it.writeText("second")
        }
        assertFalse(first.pinned)

        val pinnedFirst = store.setPinned(first, true)
        assertTrue(pinnedFirst.pinned)
        assertEquals(true, store.load().first { it.id == first.id }.pinned)
        assertEquals(false, store.load().first { it.id == second.id }.pinned)

        val editedPinned = store.edit(pinnedFirst, "Long lunch", "Rue Oberkampf", "Calm")
        assertTrue(editedPinned.pinned)
        assertEquals(true, store.load().first { it.id == first.id }.pinned)

        store.deleteAll()
        assertTrue(store.load().isEmpty())
    }
}
