package com.example.dayframes.ui.home

import com.example.dayframes.ui.camera.MemoryMood
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Locale

class HomeTodayLogicTest {
    private val day = LocalDate.of(2026, 12, 3)

    private fun moment(
        id: String,
        hour: Int,
        minute: Int,
        date: LocalDate = day,
        title: String? = null,
        location: String? = null,
        mood: String? = null,
    ) = JournalPhoto(
        id = id,
        date = date,
        file = File("$id.jpg"),
        revision = 1L,
        title = title,
        location = location,
        mood = mood,
        capturedAt = OffsetDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute, 0, 0, ZoneOffset.UTC),
    )

    @Test
    fun groupByDaySegmentGroupsChronologicallyIntoTimeOfDayBuckets() {
        val photos = listOf(
            moment("afternoon", 14, 14),
            moment("morning-2", 11, 40),
            moment("morning-1", 8, 5),
            moment("night", 22, 10),
        )

        val groups = groupByDaySegment(photos)
        assertEquals(
            listOf(DaySegmentBucket.Morning, DaySegmentBucket.Afternoon, DaySegmentBucket.Night),
            groups.map { it.bucket },
        )
        assertEquals(listOf("morning-1", "morning-2"), groups[0].photos.map { it.id })
        assertEquals(listOf("afternoon"), groups[1].photos.map { it.id })
        assertEquals(listOf("night"), groups[2].photos.map { it.id })
    }

    @Test
    fun formatVideoDurationFormatsSecondsCleanly() {
        assertEquals("0:00", formatVideoDuration(null))
        assertEquals("0:08", formatVideoDuration(8_000L))
        assertEquals("0:15", formatVideoDuration(15_000L))
        assertEquals("1:05", formatVideoDuration(65_000L))
    }

    @Test
    fun memoriesFilteringAndGroupingMatchesCaptionMoodAndPlace() {
        val photos = listOf(
            moment("p1", 14, 0, date = day, title = "Long lunch", location = "Paris, 11th", mood = "Calm"),
            moment("p2", 23, 2, date = day.minusDays(3), title = "Quiet street", location = "Paris, 11th", mood = "Calm"),
            moment("p3", 10, 30, date = day.minusDays(12), title = "Morning chai", location = "Mumbai", mood = "Happy"),
            moment("p4", 16, 51, date = day.minusYears(2), title = "Cliff walk", location = "Étretat", mood = "Loved"),
        )

        val calmParis = filterMemories(photos, query = "", moodFilter = "Calm", placeFilter = "Paris, 11th")
        assertEquals(listOf("p1", "p2"), calmParis.map { it.id })

        val chaiQuery = filterMemories(photos, query = "chai", moodFilter = null, placeFilter = null)
        assertEquals(listOf("p3"), chaiQuery.map { it.id })

        val flashback = selectFlashbackPhoto(photos, today = day, targetYear = 2024)
        assertEquals("p4", flashback?.id)

        val grouped = groupFilteredMemories(photos, today = day, thisWeekLabel = "THIS WEEK", locale = Locale.US)
        assertEquals(listOf("THIS WEEK", "NOVEMBER", "DECEMBER 2024"), grouped.map { it.title })

        val moodCounts = computeMoodCounts(photos).associate { it.mood to it.count }
        assertEquals(2, moodCounts[MemoryMood.Calm])
        assertEquals(1, moodCounts[MemoryMood.Happy])
        assertEquals(1, moodCounts[MemoryMood.Loved])
        assertEquals(0, moodCounts[MemoryMood.Flat])
    }
}
