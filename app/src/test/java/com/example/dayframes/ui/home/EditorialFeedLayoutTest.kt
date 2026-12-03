package com.example.dayframes.ui.home

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class EditorialFeedLayoutTest {
    private fun samplePhotos(count: Int): List<JournalPhoto> = List(count) { index ->
        JournalPhoto(
            id = "photo-$index",
            date = LocalDate.of(2026, 12, 1).minusDays(index.toLong()),
            file = File("photo-$index.jpg"),
            revision = index.toLong(),
            title = "Memory $index",
        )
    }

    private fun EditorialBlock.photosInBlock(): List<JournalPhoto> = when (this) {
        is EditorialBlock.FullWidth -> listOf(photo)
        is EditorialBlock.GridBlock -> photos
        is EditorialBlock.BentoSplit -> if (heroOnLeft) listOf(hero, sideTop, sideBottom) else listOf(sideTop, sideBottom, hero)
        is EditorialBlock.WidePair -> listOf(left, right)
    }

    @Test
    fun emptyListProducesNoBlocks() {
        assertTrue(buildEditorialBlocks(emptyList()).isEmpty())
    }

    @Test
    fun singlePhotoAlwaysUsesFullWidthBlock() {
        val photos = samplePhotos(1)
        val blocks = buildEditorialBlocks(photos)
        assertEquals(1, blocks.size)
        assertTrue(blocks.single() is EditorialBlock.FullWidth)
        assertEquals(photos, blocks.flatMap { it.photosInBlock() })
    }

    @Test
    fun everyPhotoCountPreservesAllPhotosInOrderWithoutDuplicates() {
        for (seed in listOf(1L, 42L, 999L, -123456L)) {
            for (count in 1..40) {
                val photos = samplePhotos(count)
                val blocks = buildEditorialBlocks(photos, seed)
                val flattened = blocks.flatMap { it.photosInBlock() }
                assertEquals("Count $count seed $seed", photos.map { it.id }, flattened.map { it.id })
                assertEquals("Unique keys for count $count", blocks.size, blocks.map { it.key }.distinct().size)
            }
        }
    }

    @Test
    fun largerFeedMixesMultipleEditorialShapes() {
        val photos = samplePhotos(24)
        val blocks = buildEditorialBlocks(photos, seed = 77L)
        val types = blocks.map { it::class }.toSet()
        assertTrue("Expected varied block types across 24 photos, got $types", types.size >= 3)
    }
}
