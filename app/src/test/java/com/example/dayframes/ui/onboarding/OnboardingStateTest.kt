package com.example.dayframes.ui.onboarding

import com.example.dayframes.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class OnboardingStateTest {
    @Test
    fun birthdayStatsCountExactDaysAcrossLeapYears() {
        val leapBirth = LocalDate.of(2000, 2, 29)
        val oneYearAfter = LocalDate.of(2001, 3, 1)
        val stats1 = calculateBirthdayStats(leapBirth, oneYearAfter)
        assertEquals(366L, stats1.daysLived)
        assertEquals(1, stats1.ageYears)

        val dob = LocalDate.of(2020, 1, 1)
        val today = LocalDate.of(2025, 1, 1)
        val stats2 = calculateBirthdayStats(dob, today)
        assertEquals(1827L, stats2.daysLived)
        assertEquals(5, stats2.ageYears)

        assertEquals(28, daysInMonth(1900, 2))
        assertEquals(29, daysInMonth(2000, 2))
        assertEquals(29, daysInMonth(2024, 2))
        assertEquals(28, daysInMonth(2026, 2))
    }

    @Test
    fun rememberingLastYearJumpsStraightToReveal() {
        val today = LocalDate.of(2026, 12, 3)
        val result = OnboardingData()
            .submitBirthday(LocalDate.of(1998, 6, 15), today)
            .selectAudience(PhotoAudience.MostlyForMe)
            .answerRecall(remembered = true)

        assertEquals(OnboardingStage.Reveal, result.stage)
        assertEquals(RecallDepth.LastYear, result.recallDepth)
        assertTrue(result.rememberedMoment)
        assertEquals(PhotoAudience.MostlyForMe, result.audience)
        assertEquals(28, result.birthdayStats?.ageYears)
    }

    @Test
    fun blurMovesCloserUntilFirstRememberedOrRevealAfterLastWeek() {
        val skippedAndRememberedMonth = OnboardingData()
            .skipBirthday()
            .selectAudience(PhotoAudience.MostlyToShare)
            .answerRecall(remembered = false)
            .answerRecall(remembered = true)

        assertNull(skippedAndRememberedMonth.birthdayStats)
        assertEquals(OnboardingStage.Reveal, skippedAndRememberedMonth.stage)
        assertEquals(RecallDepth.LastMonth, skippedAndRememberedMonth.recallDepth)
        assertTrue(skippedAndRememberedMonth.rememberedMoment)

        val allBlurred = OnboardingData()
            .skipBirthday()
            .selectAudience(PhotoAudience.RarelyTakePhotos)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)

        assertEquals(OnboardingStage.Reveal, allBlurred.stage)
        assertEquals(RecallDepth.LastWeek, allBlurred.recallDepth)
        assertFalse(allBlurred.rememberedMoment)

        val rememberedLastWeek = OnboardingData()
            .skipBirthday()
            .selectAudience(PhotoAudience.BitOfBoth)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)
            .answerRecall(remembered = true)

        assertEquals(OnboardingStage.Reveal, rememberedLastWeek.stage)
        assertEquals(RecallDepth.LastWeek, rememberedLastWeek.recallDepth)
        assertTrue(rememberedLastWeek.rememberedMoment)
    }

    @Test
    fun relativeDatesMatchLastYearLastMonthAndSevenDaysAgo() {
        val today = LocalDate.of(2026, 12, 3)
        assertEquals(LocalDate.of(2025, 12, 3), lastYearDate(today))
        assertEquals(LocalDate.of(2026, 11, 3), lastMonthDate(today))
        assertEquals(LocalDate.of(2026, 11, 26), lastWeekDate(today))
    }

    @Test
    fun stepBackFromRevealReturnsToExactAnsweredRecallStep() {
        val fromYear = OnboardingData()
            .skipBirthday()
            .selectAudience(PhotoAudience.MostlyForMe)
            .answerRecall(remembered = true)
        assertEquals(OnboardingStage.LastYear, fromYear.stepBack().stage)

        val fromMonth = OnboardingData()
            .skipBirthday()
            .selectAudience(PhotoAudience.MostlyForMe)
            .answerRecall(remembered = false)
            .answerRecall(remembered = true)
        assertEquals(OnboardingStage.LastMonth, fromMonth.stepBack().stage)

        val fromWeek = OnboardingData()
            .skipBirthday()
            .selectAudience(PhotoAudience.MostlyForMe)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)
        assertEquals(OnboardingStage.LastWeek, fromWeek.stepBack().stage)
    }

    @Test
    fun fullFlowAdvancesAndStepsBackAcrossWelcomeIntroWhatMattersAndPromise() {
        val today = LocalDate.of(2026, 12, 3)
        val initial = OnboardingData()
        assertEquals(OnboardingStage.Welcome, initial.stage)
        assertFalse(initial.showTopHeader)
        assertFalse(initial.canNavigateBack)

        val intro = initial.startFromWelcome()
        assertEquals(OnboardingStage.Intro, intro.stage)
        assertFalse(intro.showTopHeader)

        val birthday = intro.startQuestions()
        assertEquals(OnboardingStage.Birthday, birthday.stage)
        assertTrue(birthday.showTopHeader)

        val matters = birthday.submitBirthday(LocalDate.of(2000, 4, 14), today)
        assertEquals(OnboardingStage.WhatMatters, matters.stage)

        val habit = matters.selectPriority(MemoryPriority.PeopleILove)
        assertEquals(OnboardingStage.PhotoHabit, habit.stage)
        assertEquals(MemoryPriority.PeopleILove, habit.priority)

        val reveal = habit
            .selectAudience(PhotoAudience.BitOfBoth)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)
            .answerRecall(remembered = false)
        assertEquals(OnboardingStage.Reveal, reveal.stage)

        val promise = reveal.proceedToPromise()
        assertEquals(OnboardingStage.Promise, promise.stage)

        val firstMemory = promise.proceedToFirstMemory()
        assertEquals(OnboardingStage.FirstMemory, firstMemory.stage)
        assertEquals(OnboardingStage.Promise, firstMemory.stepBack().stage)
        assertEquals(OnboardingStage.Reveal, promise.stepBack().stage)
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
