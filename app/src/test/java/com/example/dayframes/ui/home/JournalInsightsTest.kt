package com.example.dayframes.ui.home

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class JournalInsightsTest {
    private val today = LocalDate.of(2026, 12, 1)

    private fun photoOn(daysAgo: Long, id: String = "p-$daysAgo") = JournalPhoto(
        id = id,
        date = today.minusDays(daysAgo),
        file = File("$id.jpg"),
        revision = daysAgo,
    )

    @Test
    fun emptyJournalHasZeroStreakAndSevenEmptyWeekRings() {
        val insights = computeJournalInsights(emptyList(), today)
        assertEquals(0, insights.streakDays)
        assertEquals(0, insights.totalDays)
        assertEquals(7, insights.weekStrip.size)
        assertTrue(insights.weekStrip.last().isToday)
        assertTrue(insights.weekStrip.all { it.memory == null })
        assertNull(insights.flashback)
    }

    @Test
    fun streakIncludesYesterdayWhenTodayNotYetCaptured() {
        val photos = listOf(photoOn(1), photoOn(2), photoOn(3), photoOn(5))
        val insights = computeJournalInsights(photos, today)
        assertEquals(3, insights.streakDays)
        assertEquals(4, insights.totalDays)
        assertTrue(insights.todayMemories.isEmpty())
    }

    @Test
    fun streakBreaksWhenBothTodayAndYesterdayAreMissing() {
        val photos = listOf(photoOn(2), photoOn(3))
        val insights = computeJournalInsights(photos, today)
        assertEquals(0, insights.streakDays)
        assertNotNull(insights.flashback)
        assertTrue(insights.flashbackDaysAgo >= 2L)
    }

    @Test
    fun todayCaptureExtendsStreakAndPopulatesTodayMemories() {
        val photos = listOf(photoOn(0, "a"), photoOn(0, "b"), photoOn(1))
        val insights = computeJournalInsights(photos, today)
        assertEquals(2, insights.streakDays)
        assertEquals(2, insights.todayMemories.size)
        assertEquals("a", insights.weekStrip.last().memory?.id)
    }

    @Test
    fun firstMemoryStartsAStreakCelebration() {
        assertEquals(StreakIncrease(0, 1, today, today), detectStreakIncrease(emptySet(), today, today))
    }

    @Test
    fun firstMemoryTodayExtendsAStreakAndAdditionalMemoriesDoNotReplayIt() {
        val dates = setOf(today.minusDays(1), today.minusDays(2))
        assertEquals(StreakIncrease(2, 3, today, today), detectStreakIncrease(dates, today, today))
        assertNull(detectStreakIncrease(dates + today, today, today))
    }

    @Test
    fun backdatedMemoryCelebratesOnlyIfItExtendsTheActiveStreak() {
        val dates = setOf(today, today.minusDays(2))
        val yesterday = today.minusDays(1)
        assertEquals(StreakIncrease(1, 3, yesterday, today), detectStreakIncrease(dates, yesterday, today))
        assertNull(detectStreakIncrease(dates, today.minusDays(3), today))
        assertNull(detectStreakIncrease(dates, today.plusDays(1), today))
    }
}
