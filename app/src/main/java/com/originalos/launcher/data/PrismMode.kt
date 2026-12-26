package com.originalos.launcher.data

import android.content.Context

enum class PrismMode(
    val title: String,
    val description: String
) {
    CASUAL("Casual", "Your everyday phone experience"),
    GAMING("Gaming", "A focused gaming experience"),
    WORK("Work", "Your productivity workspace")
}

data class PrismModeSettings(
    val activeMode: PrismMode = PrismMode.CASUAL,
    val requireConfirmation: Boolean = true,
    val gameDetectionEnabled: Boolean = true,
    val workScheduleEnabled: Boolean = true,
    val gestureActivationEnabled: Boolean = true,
    val voiceActivationEnabled: Boolean = true,
    val workStartMinutes: Int = 9 * 60,
    val workEndMinutes: Int = 17 * 60
)

class PrismModeRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "prism_mode_prefs",
        Context.MODE_PRIVATE
    )

    fun loadSettings(): PrismModeSettings {
        val savedMode = prefs.getString(KEY_ACTIVE_MODE, PrismMode.CASUAL.name)
        val mode = runCatching {
            PrismMode.valueOf(savedMode ?: PrismMode.CASUAL.name)
        }.getOrDefault(PrismMode.CASUAL)

        return PrismModeSettings(
            activeMode = mode,
            requireConfirmation = prefs.getBoolean(KEY_CONFIRM, true),
            gameDetectionEnabled = prefs.getBoolean(KEY_GAME_DETECTION, true),
            workScheduleEnabled = prefs.getBoolean(KEY_WORK_SCHEDULE, true),
            gestureActivationEnabled = prefs.getBoolean(KEY_GESTURES, true),
            voiceActivationEnabled = prefs.getBoolean(KEY_VOICE, true),
            workStartMinutes = prefs.getInt(KEY_WORK_START, 9 * 60).coerceIn(0, 1439),
            workEndMinutes = prefs.getInt(KEY_WORK_END, 17 * 60).coerceIn(0, 1439)
        )
    }

    fun saveSettings(settings: PrismModeSettings) {
        prefs.edit()
            .putString(KEY_ACTIVE_MODE, settings.activeMode.name)
            .putBoolean(KEY_CONFIRM, settings.requireConfirmation)
            .putBoolean(KEY_GAME_DETECTION, settings.gameDetectionEnabled)
            .putBoolean(KEY_WORK_SCHEDULE, settings.workScheduleEnabled)
            .putBoolean(KEY_GESTURES, settings.gestureActivationEnabled)
            .putBoolean(KEY_VOICE, settings.voiceActivationEnabled)
            .putInt(KEY_WORK_START, settings.workStartMinutes.coerceIn(0, 1439))
            .putInt(KEY_WORK_END, settings.workEndMinutes.coerceIn(0, 1439))
            .apply()
    }

    companion object {
        private const val KEY_ACTIVE_MODE = "active_mode"
        private const val KEY_CONFIRM = "require_confirmation"
        private const val KEY_GAME_DETECTION = "game_detection"
        private const val KEY_WORK_SCHEDULE = "work_schedule"
        private const val KEY_GESTURES = "gesture_activation"
        private const val KEY_VOICE = "voice_activation"
        private const val KEY_WORK_START = "work_start_minutes"
        private const val KEY_WORK_END = "work_end_minutes"
    }
}
