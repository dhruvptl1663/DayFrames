package com.example.dayframes.ui.home

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

internal data class DayRing(
    val date: LocalDate,
    val memory: JournalPhoto?,
    val isToday: Boolean,
)

internal data class JournalInsights(
    val streakDays: Int,
    val totalDays: Int,
    val weekStrip: List<DayRing>,
    val todayMemories: List<JournalPhoto>,
    val flashback: JournalPhoto?,
    val flashbackDaysAgo: Long,
)

internal enum class DayGreeting {
    Morning,
    Afternoon,
    Evening,
    Night,
}

internal fun greetingForHour(hour: Int): DayGreeting = when (hour) {
    in 5..11 -> DayGreeting.Morning
    in 12..16 -> DayGreeting.Afternoon
    in 17..20 -> DayGreeting.Evening
    else -> DayGreeting.Night
}

internal fun currentGreeting(): DayGreeting = greetingForHour(LocalTime.now().hour)

internal fun computeJournalInsights(
    photos: List<JournalPhoto>,
    today: LocalDate,
): JournalInsights {
    val byDate = photos.groupBy { it.date }
    val todayMemories = byDate[today].orEmpty()

    // Streak counts consecutive days with at least one memory ending today,
    // or ending yesterday if today has not been captured yet.
    val anchor = when {
        byDate.containsKey(today) -> today
        byDate.containsKey(today.minusDays(1)) -> today.minusDays(1)
        else -> null
    }
    var streak = 0
    var cursor = anchor
    while (cursor != null && byDate.containsKey(cursor)) {
        streak++
        cursor = cursor.minusDays(1)
    }

    val weekStrip = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        DayRing(
            date = date,
            memory = byDate[date]?.firstOrNull(),
            isToday = offset == 0,
        )
    }

    val older = photos.filter { it.date.isBefore(today.minusDays(1)) }
    val flashback = if (older.isNotEmpty()) {
        older[Math.floorMod(today.dayOfYear, older.size)]
    } else {
        null
    }
    val flashbackDaysAgo = flashback?.let { ChronoUnit.DAYS.between(it.date, today) } ?: 0L

    return JournalInsights(
        streakDays = streak,
        totalDays = byDate.size,
        weekStrip = weekStrip,
        todayMemories = todayMemories,
        flashback = flashback,
        flashbackDaysAgo = flashbackDaysAgo,
    )
}
