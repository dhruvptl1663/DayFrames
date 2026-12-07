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
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
)

internal object OnboardingPreferences {
    private const val PrefsName = "dayframes_prefs"
    private const val KeyCompleted = "onboarding_completed"
    private const val KeyBirthday = "birthday_iso"
    private const val KeyAudience = "photo_audience"
    private const val KeyLanguage = "preferred_language"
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
        return OnboardingRecord(
            completed = p.getBoolean(KeyCompleted, false),
            reminderEnabled = p.getBoolean(KeyReminderEnabled, false),
            reminderHour = p.getInt(KeyReminderHour, 20),
            reminderMinute = p.getInt(KeyReminderMinute, 0),
        )
    }

    fun markCompletedOnly(context: Context) {
        prefs(context).edit().putBoolean(KeyCompleted, true).apply()
    }

    fun saveBirthday(context: Context, birthday: LocalDate) {
        prefs(context).edit().putString(KeyBirthday, birthday.toString()).apply()
    }

    fun saveAudience(context: Context, audience: String) {
        prefs(context).edit().putString(KeyAudience, audience).apply()
    }

    fun loadLanguage(context: Context): String =
        prefs(context).getString(KeyLanguage, null)?.takeIf { it.isNotBlank() } ?: "en"

    fun saveLanguage(context: Context, languageCode: String) {
        prefs(context).edit().putString(KeyLanguage, languageCode).apply()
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
