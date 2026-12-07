package com.example.dayframes.ui.onboarding

import com.example.dayframes.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class OnboardingStateTest {
    @Test
    fun daysInMonthHandlesLeapYearsCorrectly() {
        assertEquals(28, daysInMonth(1900, 2))
        assertEquals(29, daysInMonth(2000, 2))
        assertEquals(29, daysInMonth(2024, 2))
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(31, daysInMonth(2001, 12))
    }

    @Test
    fun reminderSchedulerSchedulesTomorrowWhenStartTomorrowTrueOrTimePassed() {
        val zone = ZoneId.of("Asia/Kolkata")
        val morning = ZonedDateTime.of(2026, 12, 3, 10, 0, 0, 0, zone)

        val tomorrowExplicit = ReminderScheduler.nextReminderDateTime(20, 0, morning, startTomorrow = true)
        assertEquals(LocalDate.of(2026, 12, 4), tomorrowExplicit.toLocalDate())
        assertEquals(20, tomorrowExplicit.hour)
        assertEquals(0, tomorrowExplicit.minute)

        val tonight = ReminderScheduler.nextReminderDateTime(20, 0, morning, startTomorrow = false)
        assertEquals(LocalDate.of(2026, 12, 3), tonight.toLocalDate())

        val alreadyPassedToday = ReminderScheduler.nextReminderDateTime(9, 0, morning, startTomorrow = false)
        assertEquals(LocalDate.of(2026, 12, 4), alreadyPassedToday.toLocalDate())
    }
}
