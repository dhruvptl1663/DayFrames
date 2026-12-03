package com.example.dayframes.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class BoardGeometryTest {
    @Test fun everyPhotoIsReachableAtEitherZoomLimit() {
        val ratios = listOf(0.5f, 1f, 2.4f)
        val photos = List(240) {
            JournalPhoto(it.toString(), LocalDate.of(2026, 12, 1), File("image-$it"), 0,
                aspectRatio = ratios[it % ratios.size])
        }
        val board = BoardGeometry(photos)
        val all = board.visible(board.bounds)
        assertEquals(photos.size, all.size)
        assertEquals(photos.map { it.id }.toSet(), all.map { it.photo.id }.toSet())
        val size = Size(390f, 650f)
        for (tile in all) {
            assertEquals(tile.photo.aspectRatio!!, tile.bounds.width / tile.bounds.height, .001f)
            for (zoom in listOf(.4f, 3f)) {
                val center = board.clampCenter(tile.bounds.center, size, zoom)
                val half = Offset(size.width, size.height) / (2 * zoom)
                assertTrue(tile in board.visible(Rect(center - half, center + half)))
            }
        }
    }

    @Test fun pinchKeepsTheSamePhotoPointUnderMovingFingers() {
        val center = Offset(400f, 980f)
        val focal = Offset(-42f, 81f)
        val pan = Offset(12f, -5f)
        val worldPoint = center + focal / 1.5f
        val zoomed = zoomCenter(center, focal, pan, 1.5f, 2.5f)
        val after = (worldPoint - zoomed) * 2.5f
        assertEquals(focal.x + pan.x, after.x, .001f)
        assertEquals(focal.y + pan.y, after.y, .001f)
    }
}
