package com.example.dayframes.ui.onboarding

import android.content.Context
import java.time.LocalDate

internal data class DaylineSettings(
    val profileName: String = "Alexie",
    val appLockEnabled: Boolean = false,
    val cameraDefaultVideo: Boolean = false,
    val videoLengthSeconds: Int = 15,
    val saveCopyToPhotos: Boolean = false,
)

internal data class OnboardingRecord(
    val completed: Boolean,
    val birthday: LocalDate?,
    val priority: MemoryPriority?,
    val audience: PhotoAudience?,
    val recallDepth: RecallDepth?,
    val rememberedMoment: Boolean,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
)

internal object OnboardingPreferences {
    private const val PrefsName = "dayframes_prefs"
    private const val KeyCompleted = "onboarding_completed"
    private const val KeyBirthday = "birthday_iso"
    private const val KeyPriority = "memory_priority"
    private const val KeyAudience = "photo_audience"
    private const val KeyRecallDepth = "recall_depth"
    private const val KeyRecallRemembered = "recall_remembered"
    private const val KeyReminderEnabled = "reminder_enabled"
    private const val KeyReminderHour = "reminder_hour"
    private const val KeyReminderMinute = "reminder_minute"
    private const val KeyProfileName = "profile_name"
    private const val KeyAppLock = "app_lock_enabled"
    private const val KeyCameraDefaultVideo = "camera_default_video"
    private const val KeyVideoLengthSeconds = "video_length_seconds"
    private const val KeySaveCopyToPhotos = "save_copy_to_photos"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    fun hasCompletedFlag(context: Context): Boolean =
        prefs(context).contains(KeyCompleted)

    fun isCompleted(context: Context): Boolean =
        prefs(context).getBoolean(KeyCompleted, false)

    fun load(context: Context): OnboardingRecord {
        val p = prefs(context)
        val birthday = p.getString(KeyBirthday, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val priority = p.getString(KeyPriority, null)?.let { name -> MemoryPriority.entries.find { it.name == name } }
        val audience = p.getString(KeyAudience, null)?.let { name -> PhotoAudience.entries.find { it.name == name } }
        val recallDepth = p.getString(KeyRecallDepth, null)?.let { name -> RecallDepth.entries.find { it.name == name } }
        return OnboardingRecord(
            completed = p.getBoolean(KeyCompleted, false),
            birthday = birthday,
            priority = priority,
            audience = audience,
            recallDepth = recallDepth,
            rememberedMoment = p.getBoolean(KeyRecallRemembered, false),
            reminderEnabled = p.getBoolean(KeyReminderEnabled, false),
            reminderHour = p.getInt(KeyReminderHour, 20),
            reminderMinute = p.getInt(KeyReminderMinute, 0),
        )
    }

    fun markCompletedOnly(context: Context) {
        prefs(context).edit().putBoolean(KeyCompleted, true).apply()
    }

    fun saveCompletion(
        context: Context,
        data: OnboardingData,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
    ) {
        prefs(context).edit().apply {
            putBoolean(KeyCompleted, true)
            if (data.birthday != null) putString(KeyBirthday, data.birthday.toString())
            else remove(KeyBirthday)
            if (data.priority != null) putString(KeyPriority, data.priority.name)
            if (data.audience != null) putString(KeyAudience, data.audience.name)
            if (data.recallDepth != null) putString(KeyRecallDepth, data.recallDepth.name)
            putBoolean(KeyRecallRemembered, data.rememberedMoment)
            putBoolean(KeyReminderEnabled, reminderEnabled)
            putInt(KeyReminderHour, reminderHour)
            putInt(KeyReminderMinute, reminderMinute)
            apply()
        }
    }

    fun updateReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        prefs(context).edit()
            .putBoolean(KeyReminderEnabled, enabled)
            .putInt(KeyReminderHour, hour)
            .putInt(KeyReminderMinute, minute)
            .apply()
    }

    fun resetForReplay(context: Context) {
        prefs(context).edit().putBoolean(KeyCompleted, false).apply()
    }

    fun loadSettings(context: Context): DaylineSettings {
        val p = prefs(context)
        return DaylineSettings(
            profileName = p.getString(KeyProfileName, null)?.takeIf { it.isNotBlank() } ?: "Alexie",
            appLockEnabled = p.getBoolean(KeyAppLock, false),
            cameraDefaultVideo = p.getBoolean(KeyCameraDefaultVideo, false),
            videoLengthSeconds = p.getInt(KeyVideoLengthSeconds, 15),
            saveCopyToPhotos = p.getBoolean(KeySaveCopyToPhotos, false),
        )
    }

    fun updateSettings(context: Context, settings: DaylineSettings) {
        prefs(context).edit()
            .putString(KeyProfileName, settings.profileName)
            .putBoolean(KeyAppLock, settings.appLockEnabled)
            .putBoolean(KeyCameraDefaultVideo, settings.cameraDefaultVideo)
            .putInt(KeyVideoLengthSeconds, settings.videoLengthSeconds)
            .putBoolean(KeySaveCopyToPhotos, settings.saveCopyToPhotos)
            .apply()
    }
}
