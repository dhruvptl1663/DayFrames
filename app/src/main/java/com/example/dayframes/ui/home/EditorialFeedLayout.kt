package com.example.dayframes.ui.home

import kotlin.random.Random

internal sealed interface EditorialBlock {
    val key: String

    data class FullWidth(val photo: JournalPhoto) : EditorialBlock {
        override val key: String = "full-${photo.id}"
    }

    data class GridBlock(
        val photos: List<JournalPhoto>,
        val columns: Int,
        val rows: Int,
    ) : EditorialBlock {
        override val key: String = "grid-${columns}x$rows-${photos.first().id}"
    }

    data class BentoSplit(
        val hero: JournalPhoto,
        val sideTop: JournalPhoto,
        val sideBottom: JournalPhoto,
        val heroOnLeft: Boolean,
    ) : EditorialBlock {
        override val key: String = "bento-${if (heroOnLeft) "l" else "r"}-${hero.id}"
    }

    data class WidePair(
        val left: JournalPhoto,
        val right: JournalPhoto,
        val leftWider: Boolean,
    ) : EditorialBlock {
        override val key: String = "wide-${if (leftWider) "l" else "r"}-${left.id}"
    }
}

private enum class BlockKind(val size: Int, val group: Int) {
    FullWidth(1, 0),
    PairRow(2, 1),
    WidePairLeft(2, 2),
    WidePairRight(2, 2),
    TripleRow(3, 3),
    BentoLeft(3, 4),
    BentoRight(3, 4),
    Grid2x2(4, 1),
    Grid2x3(6, 1),
    Grid3x2(6, 3),
}

internal fun editorialSeed(photos: List<JournalPhoto>): Long =
    photos.fold(0x5A17C3E9L) { acc, photo -> acc * 31L + photo.id.hashCode().toLong() }

/**
 * Partitions [photos] in original order into varied editorial collage blocks
 * (full-width single frames, 2x2 / 2x3 / 3x2 grids, 3-up strips, wide pairs,
 * and 1+2 bento splits) without dropping, duplicating, or leaving orphan slots.
 */
internal fun buildEditorialBlocks(
    photos: List<JournalPhoto>,
    seed: Long = editorialSeed(photos),
): List<EditorialBlock> {
    if (photos.isEmpty()) return emptyList()
    val rng = Random(seed)
    val result = mutableListOf<EditorialBlock>()
    var index = 0
    var lastKind: BlockKind? = null
    var lastGroup: Int? = null

    while (index < photos.size) {
        val remaining = photos.size - index
        val eligible = BlockKind.entries.filter { it.size <= remaining }
        val avoidSameGroup = eligible.filter { it.group != lastGroup }
        val pool = when {
            avoidSameGroup.isNotEmpty() -> avoidSameGroup
            eligible.any { it != lastKind } -> eligible.filter { it != lastKind }
            else -> eligible
        }
        val chosen = pool[rng.nextInt(pool.size)]

        result += when (chosen) {
            BlockKind.FullWidth -> EditorialBlock.FullWidth(photos[index])
            BlockKind.PairRow -> EditorialBlock.GridBlock(photos.subList(index, index + 2), columns = 2, rows = 1)
            BlockKind.WidePairLeft -> EditorialBlock.WidePair(photos[index], photos[index + 1], leftWider = true)
            BlockKind.WidePairRight -> EditorialBlock.WidePair(photos[index], photos[index + 1], leftWider = false)
            BlockKind.TripleRow -> EditorialBlock.GridBlock(photos.subList(index, index + 3), columns = 3, rows = 1)
            BlockKind.BentoLeft -> EditorialBlock.BentoSplit(
                hero = photos[index],
                sideTop = photos[index + 1],
                sideBottom = photos[index + 2],
                heroOnLeft = true,
            )
            BlockKind.BentoRight -> EditorialBlock.BentoSplit(
                hero = photos[index + 2],
                sideTop = photos[index],
                sideBottom = photos[index + 1],
                heroOnLeft = false,
            )
            BlockKind.Grid2x2 -> EditorialBlock.GridBlock(photos.subList(index, index + 4), columns = 2, rows = 2)
            BlockKind.Grid2x3 -> EditorialBlock.GridBlock(photos.subList(index, index + 6), columns = 2, rows = 3)
            BlockKind.Grid3x2 -> EditorialBlock.GridBlock(photos.subList(index, index + 6), columns = 3, rows = 2)
        }

        index += chosen.size
        lastKind = chosen
        lastGroup = chosen.group
    }

    return result
}
