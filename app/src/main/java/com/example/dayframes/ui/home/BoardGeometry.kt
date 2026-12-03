package com.example.dayframes.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.abs

internal data class BoardTile(val photo: JournalPhoto, val bounds: Rect, val tilt: Float)

// Coordinates are in dp at 100%. Columns stay in place as the viewport zooms.
internal class BoardGeometry(photos: List<JournalPhoto>) {
    private val lanes = List(minOf(5, photos.size)) { mutableListOf<BoardTile>() }
    val bounds: Rect
    val start: Offset

    init {
        val middle = lanes.size / 2
        val order = lanes.indices.sortedWith(compareBy<Int> { abs(it - middle) }.thenBy { it })
        photos.forEachIndexed { index, photo ->
            val laneIndex = order[index % lanes.size]
            val lane = lanes[laneIndex]
            val ratio = photo.aspectRatio?.takeIf { it > 0f && it.isFinite() } ?: 1f
            val width = minOf(if (index % 5 == 0) 151f else 140f, 230f * ratio)
            val height = width / ratio
            val x = laneIndex * 168f + (151f - width) / 2
            val y = lane.lastOrNull()?.bounds?.bottom?.plus(30f)
                ?: (if (laneIndex == middle) 0f else 64f + 22f * (laneIndex % 2))
            lane += BoardTile(photo, Rect(x, y, x + width, y + height),
                when (index % 7) { 2 -> -3f; 5 -> 3f; else -> 0f })
        }
        bounds = Rect(-16f, -20f, (lanes.size - 1).coerceAtLeast(0) * 168f + 167f,
            (lanes.maxOfOrNull { it.last().bounds.bottom } ?: 0f) + 28f)
        start = Offset(lanes.getOrNull(middle)?.first()?.bounds?.center?.x ?: 0f, bounds.top)
    }

    fun visible(area: Rect): List<BoardTile> = buildList {
        for (lane in lanes) {
            if (lane.first().bounds.center.x + 80f < area.left || lane.first().bounds.center.x - 80f > area.right) continue
            var index = lane.binarySearchBy(area.top) { it.bounds.bottom }
            if (index < 0) index = -index - 1
            while (index < lane.size && lane[index].bounds.top <= area.bottom) {
                val tile = lane[index++]
                if (tile.bounds.overlaps(area)) add(tile)
            }
        }
    }

    fun clampCenter(center: Offset, viewport: Size, scale: Float): Offset {
        fun axis(value: Float, min: Float, max: Float, half: Float) =
            if (max - min <= 2 * half) (min + max) / 2 else value.coerceIn(min + half, max - half)
        return Offset(axis(center.x, bounds.left, bounds.right, viewport.width / (2 * scale)),
            axis(center.y, bounds.top, bounds.bottom, viewport.height / (2 * scale)))
    }
}

internal fun zoomCenter(center: Offset, focalFromMiddle: Offset, pan: Offset, oldScale: Float, newScale: Float) =
    center + focalFromMiddle / oldScale - (focalFromMiddle + pan) / newScale
