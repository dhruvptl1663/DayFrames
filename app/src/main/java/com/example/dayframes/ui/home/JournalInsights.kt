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
        streakDays = activeStreakDays(byDate.keys, today),
        totalDays = byDate.size,
        weekStrip = weekStrip,
        todayMemories = todayMemories,
        flashback = flashback,
        flashbackDaysAgo = flashbackDaysAgo,
    )
}

internal data class StreakIncrease(
    val previousDays: Int,
    val days: Int,
    val earnedDate: LocalDate,
    val today: LocalDate,
)

internal fun detectStreakIncrease(
    existingDates: Set<LocalDate>,
    savedDate: LocalDate,
    today: LocalDate,
): StreakIncrease? {
    if (savedDate in existingDates || savedDate.isAfter(today)) return null
    val previous = activeStreakDays(existingDates, today)
    val updated = activeStreakDays(existingDates + savedDate, today)
    return if (updated > previous) StreakIncrease(previous, updated, savedDate, today) else null
}

private fun activeStreakDays(dates: Set<LocalDate>, today: LocalDate): Int {
    // A streak remains active through today if the last memory was captured yesterday.
    var day = if (today in dates) today else today.minusDays(1)
    var streak = 0
    while (day in dates) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}
