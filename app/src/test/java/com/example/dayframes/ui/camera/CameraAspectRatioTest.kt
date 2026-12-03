package com.example.dayframes.ui.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraAspectRatioTest {
    @Test fun nextCyclesThroughAllRatios() {
        val sequence = generateSequence(CameraAspectRatio.Standard) { it.next() }
            .take(CameraAspectRatio.entries.size + 1)
            .toList()
        assertEquals(
            listOf(
                CameraAspectRatio.Standard,
                CameraAspectRatio.Square,
                CameraAspectRatio.Wide,
                CameraAspectRatio.Full,
                CameraAspectRatio.Standard,
            ),
            sequence,
        )
    }

    @Test fun termsAdaptToOrientation() {
        assertEquals(3 to 4, CameraAspectRatio.Standard.terms(landscape = false))
        assertEquals(4 to 3, CameraAspectRatio.Standard.terms(landscape = true))
        assertEquals(1 to 1, CameraAspectRatio.Square.terms(landscape = false))
        assertEquals(1 to 1, CameraAspectRatio.Square.terms(landscape = true))
        assertEquals(9 to 16, CameraAspectRatio.Wide.terms(landscape = false))
        assertEquals(16 to 9, CameraAspectRatio.Wide.terms(landscape = true))
        assertEquals(0 to 0, CameraAspectRatio.Full.terms(landscape = false))
        assertEquals(0 to 0, CameraAspectRatio.Full.terms(landscape = true))
    }

    @Test fun fitBoundsProducesExactRatiosWithinContainer() {
        val containers = listOf(
            1080 to 1920,
            1082 to 1901,
            720 to 1280,
            320 to 480,
            2400 to 1080,
            1920 to 1080,
            800 to 300,
            1000 to 1000,
        )
        for ((maxW, maxH) in containers) {
            val landscape = maxW > maxH
            for (ratio in CameraAspectRatio.entries) {
                val (w, h) = ratio.fitBounds(maxW, maxH)
                assertTrue("width $w out of bounds $maxW for $ratio", w in 1..maxW)
                assertTrue("height $h out of bounds $maxH for $ratio", h in 1..maxH)
                when (ratio) {
                    CameraAspectRatio.Full -> assertEquals(maxW to maxH, w to h)
                    CameraAspectRatio.Square -> {
                        val side = minOf(maxW, maxH)
                        assertEquals(side to side, w to h)
                    }
                    CameraAspectRatio.Standard, CameraAspectRatio.Wide -> {
                        val (num, den) = ratio.terms(landscape)
                        assertEquals(0, w % num)
                        assertEquals(0, h % den)
                        assertEquals(w * den, h * num)
                    }
                }
            }
        }
    }

    @Test fun fitBoundsFallsBackGracefullyOnTinyContainers() {
        assertEquals(4 to 4, CameraAspectRatio.Wide.fitBounds(4, 4))
        assertEquals(1 to 1, CameraAspectRatio.Standard.fitBounds(0, 0))
    }

    @Test fun centerCropBoundsMatchesTargetRatioCentered() {
        assertEquals(CropBounds(0, 500, 3000, 3000), centerCropBounds(3000, 4000, 1f))
        assertEquals(CropBounds(375, 0, 2250, 4000), centerCropBounds(3000, 4000, 9f / 16f))
        assertEquals(CropBounds(0, 375, 4000, 2250), centerCropBounds(4000, 3000, 16f / 9f))
    }
}
