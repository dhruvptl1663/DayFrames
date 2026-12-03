package com.example.dayframes.ui.onboarding

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.temporal.ChronoUnit

internal enum class PhotoAudience {
    MostlyForMe,
    MostlyToShare,
    BitOfBoth,
    RarelyTakePhotos,
}

internal enum class MemoryPriority {
    EverydayCalm,
    PeopleILove,
    PersonalGrowth,
    LittleDetails,
}

internal enum class RecallDepth {
    LastYear,
    LastMonth,
    LastWeek,
}

internal enum class OnboardingStage {
    Welcome,
    Intro,
    Birthday,
    WhatMatters,
    PhotoHabit,
    LastYear,
    LastMonth,
    LastWeek,
    Reveal,
    Promise,
    FirstMemory,
    TimelineResult,
}

internal data class BirthdayStats(
    val birthday: LocalDate,
    val ageYears: Int,
    val daysLived: Long,
)

internal fun calculateBirthdayStats(birthday: LocalDate, today: LocalDate): BirthdayStats {
    val safeBirthday = if (birthday.isAfter(today)) today else birthday
    val days = ChronoUnit.DAYS.between(safeBirthday, today).coerceAtLeast(0L)
    val age = Period.between(safeBirthday, today).years.coerceAtLeast(0)
    return BirthdayStats(
        birthday = safeBirthday,
        ageYears = age,
        daysLived = days,
    )
}

internal fun daysInMonth(year: Int, month: Int): Int = YearMonth.of(year, month).lengthOfMonth()

internal fun lastYearDate(today: LocalDate): LocalDate = today.minusYears(1)

internal fun lastMonthDate(today: LocalDate): LocalDate = today.minusMonths(1)

internal fun lastWeekDate(today: LocalDate): LocalDate = today.minusDays(7)

internal data class OnboardingData(
    val stage: OnboardingStage = OnboardingStage.Welcome,
    val birthday: LocalDate? = null,
    val birthdayStats: BirthdayStats? = null,
    val priority: MemoryPriority? = null,
    val audience: PhotoAudience? = null,
    val recallDepth: RecallDepth? = null,
    val rememberedMoment: Boolean = false,
    val savedMemoryId: String? = null,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
) {
    val showTopHeader: Boolean
        get() = stage != OnboardingStage.Welcome && stage != OnboardingStage.Intro

    val stepProgressIndex: Int
        get() = when (stage) {
            OnboardingStage.Welcome, OnboardingStage.Intro -> 0
            OnboardingStage.Birthday -> 0
            OnboardingStage.WhatMatters -> 1
            OnboardingStage.PhotoHabit -> 2
            OnboardingStage.LastYear, OnboardingStage.LastMonth, OnboardingStage.LastWeek -> 3
            OnboardingStage.Reveal -> 4
            OnboardingStage.Promise -> 5
            OnboardingStage.FirstMemory -> 6
            OnboardingStage.TimelineResult -> 7
        }

    val canNavigateBack: Boolean
        get() = stage != OnboardingStage.Welcome && stage != OnboardingStage.TimelineResult

    fun startFromWelcome(): OnboardingData =
        if (stage == OnboardingStage.Welcome) copy(stage = OnboardingStage.Intro) else this

    fun startQuestions(): OnboardingData =
        if (stage == OnboardingStage.Intro) copy(stage = OnboardingStage.Birthday) else this

    fun submitBirthday(date: LocalDate, today: LocalDate): OnboardingData {
        val stats = calculateBirthdayStats(date, today)
        return copy(
            birthday = stats.birthday,
            birthdayStats = stats,
            stage = OnboardingStage.WhatMatters,
        )
    }

    fun skipBirthday(): OnboardingData = copy(
        birthday = null,
        birthdayStats = null,
        stage = OnboardingStage.WhatMatters,
    )

    fun selectPriority(choice: MemoryPriority): OnboardingData = copy(
        priority = choice,
        stage = OnboardingStage.PhotoHabit,
    )

    fun selectAudience(choice: PhotoAudience): OnboardingData = copy(
        audience = choice,
        stage = OnboardingStage.LastYear,
    )

    fun answerRecall(remembered: Boolean): OnboardingData = when (stage) {
        OnboardingStage.LastYear -> {
            if (remembered) {
                copy(
                    recallDepth = RecallDepth.LastYear,
                    rememberedMoment = true,
                    stage = OnboardingStage.Reveal,
                )
            } else {
                copy(stage = OnboardingStage.LastMonth)
            }
        }
        OnboardingStage.LastMonth -> {
            if (remembered) {
                copy(
                    recallDepth = RecallDepth.LastMonth,
                    rememberedMoment = true,
                    stage = OnboardingStage.Reveal,
                )
            } else {
                copy(stage = OnboardingStage.LastWeek)
            }
        }
        OnboardingStage.LastWeek -> {
            copy(
                recallDepth = RecallDepth.LastWeek,
                rememberedMoment = remembered,
                stage = OnboardingStage.Reveal,
            )
        }
        else -> this
    }

    fun proceedToPromise(): OnboardingData =
        if (stage == OnboardingStage.Reveal) copy(stage = OnboardingStage.Promise) else this

    fun proceedToFirstMemory(): OnboardingData = when (stage) {
        OnboardingStage.Reveal, OnboardingStage.Promise -> copy(stage = OnboardingStage.FirstMemory)
        else -> this
    }

    fun markMemorySaved(memoryId: String): OnboardingData =
        copy(savedMemoryId = memoryId, stage = OnboardingStage.TimelineResult)

    fun stepBack(): OnboardingData = when (stage) {
        OnboardingStage.Intro -> copy(stage = OnboardingStage.Welcome)
        OnboardingStage.Birthday -> copy(stage = OnboardingStage.Intro)
        OnboardingStage.WhatMatters -> copy(stage = OnboardingStage.Birthday)
        OnboardingStage.PhotoHabit -> copy(stage = OnboardingStage.WhatMatters)
        OnboardingStage.LastYear -> copy(stage = OnboardingStage.PhotoHabit)
        OnboardingStage.LastMonth -> copy(stage = OnboardingStage.LastYear)
        OnboardingStage.LastWeek -> copy(stage = OnboardingStage.LastMonth)
        OnboardingStage.Reveal -> when (recallDepth) {
            RecallDepth.LastYear -> copy(stage = OnboardingStage.LastYear)
            RecallDepth.LastMonth -> copy(stage = OnboardingStage.LastMonth)
            RecallDepth.LastWeek, null -> copy(stage = OnboardingStage.LastWeek)
        }
        OnboardingStage.Promise -> copy(stage = OnboardingStage.Reveal)
        OnboardingStage.FirstMemory -> copy(stage = OnboardingStage.Promise)
        OnboardingStage.Welcome, OnboardingStage.TimelineResult -> this
    }

    companion object {
        fun saver(today: LocalDate): Saver<OnboardingData, Any> = listSaver(
            save = { data ->
                listOf(
                    data.stage.name,
                    data.birthday?.toString(),
                    data.priority?.name,
                    data.audience?.name,
                    data.recallDepth?.name,
                    data.rememberedMoment,
                    data.savedMemoryId,
                    data.reminderHour,
                    data.reminderMinute,
                )
            },
            restore = { saved ->
                val stage = (saved[0] as? String)?.let { name -> OnboardingStage.entries.find { it.name == name } }
                    ?: OnboardingStage.Welcome
                val birthday = (saved[1] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val priority = (saved[2] as? String)?.let { name -> MemoryPriority.entries.find { it.name == name } }
                val audience = (saved[3] as? String)?.let { name -> PhotoAudience.entries.find { it.name == name } }
                val recallDepth = (saved[4] as? String)?.let { name -> RecallDepth.entries.find { it.name == name } }
                OnboardingData(
                    stage = stage,
                    birthday = birthday,
                    birthdayStats = birthday?.let { calculateBirthdayStats(it, today) },
                    priority = priority,
                    audience = audience,
                    recallDepth = recallDepth,
                    rememberedMoment = (saved[5] as? Boolean) ?: false,
                    savedMemoryId = saved[6] as? String,
                    reminderHour = (saved[7] as? Int) ?: 20,
                    reminderMinute = (saved[8] as? Int) ?: 0,
                )
            },
        )
    }
}
