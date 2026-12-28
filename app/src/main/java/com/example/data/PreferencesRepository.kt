package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.PinotebookThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.pinotebookDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pinotebook_preferences"
)

enum class ImageQualityPreset(val label: String, val maxDim: Int, val jpegQuality: Int) {
    COMPACT("Compact", 1080, 68),
    BALANCED("Balanced", 1400, 80),
    SHARP("Sharp", 1800, 88);

    companion object {
        fun fromName(name: String): ImageQualityPreset =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

data class AppSettings(
    val themeId: String = PinotebookThemes.MidnightGlass.id,
    val batterySaver: Boolean = false,
    val compactCards: Boolean = false,
    val showNotePreview: Boolean = true,
    val editorFontSizeSp: Int = 15,
    val defaultMonospace: Boolean = false,
    val use24HourTime: Boolean = false,
    val autoSaveDelayMs: Long = 650L,
    val confirmBeforeDelete: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val defaultCategory: String = "Personal",
    val defaultTaskPriority: String = TaskPriority.MEDIUM.name,
    val imageQualityPreset: String = ImageQualityPreset.BALANCED.name,
    val notificationSound: Boolean = true,
    val notificationVibrate: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")
        val SHOW_NOTE_PREVIEW = booleanPreferencesKey("show_note_preview")
        val EDITOR_FONT_SIZE_SP = intPreferencesKey("editor_font_size_sp")
        val DEFAULT_MONOSPACE = booleanPreferencesKey("default_monospace")
        val USE_24_HOUR_TIME = booleanPreferencesKey("use_24_hour_time")
        val AUTO_SAVE_DELAY_MS = longPreferencesKey("auto_save_delay_ms")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val DEFAULT_TASK_PRIORITY = stringPreferencesKey("default_task_priority")
        val IMAGE_QUALITY_PRESET = stringPreferencesKey("image_quality_preset")
        val NOTIFICATION_SOUND = booleanPreferencesKey("notification_sound")
        val NOTIFICATION_VIBRATE = booleanPreferencesKey("notification_vibrate")
    }

    val settingsFlow: Flow<AppSettings> = context.pinotebookDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            AppSettings(
                themeId = prefs[Keys.THEME_ID] ?: PinotebookThemes.MidnightGlass.id,
                batterySaver = prefs[Keys.BATTERY_SAVER] ?: false,
                compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
                showNotePreview = prefs[Keys.SHOW_NOTE_PREVIEW] ?: true,
                editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE_SP] ?: 15).coerceIn(13, 20),
                defaultMonospace = prefs[Keys.DEFAULT_MONOSPACE] ?: false,
                use24HourTime = prefs[Keys.USE_24_HOUR_TIME] ?: false,
                autoSaveDelayMs = prefs[Keys.AUTO_SAVE_DELAY_MS] ?: 650L,
                confirmBeforeDelete = prefs[Keys.CONFIRM_BEFORE_DELETE] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                defaultCategory = prefs[Keys.DEFAULT_CATEGORY] ?: "Personal",
                defaultTaskPriority = prefs[Keys.DEFAULT_TASK_PRIORITY] ?: TaskPriority.MEDIUM.name,
                imageQualityPreset = prefs[Keys.IMAGE_QUALITY_PRESET] ?: ImageQualityPreset.BALANCED.name,
                notificationSound = prefs[Keys.NOTIFICATION_SOUND] ?: true,
                notificationVibrate = prefs[Keys.NOTIFICATION_VIBRATE] ?: true
            )
        }

    suspend fun setThemeId(id: String) {
        context.pinotebookDataStore.edit { it[Keys.THEME_ID] = id }
    }

    suspend fun setBatterySaver(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun setCompactCards(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.COMPACT_CARDS] = enabled }
    }

    suspend fun setShowNotePreview(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.SHOW_NOTE_PREVIEW] = enabled }
    }

    suspend fun setEditorFontSizeSp(sizeSp: Int) {
        context.pinotebookDataStore.edit { it[Keys.EDITOR_FONT_SIZE_SP] = sizeSp.coerceIn(13, 20) }
    }

    suspend fun setDefaultMonospace(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.DEFAULT_MONOSPACE] = enabled }
    }

    suspend fun setUse24HourTime(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.USE_24_HOUR_TIME] = enabled }
    }

    suspend fun setAutoSaveDelayMs(delayMs: Long) {
        context.pinotebookDataStore.edit { it[Keys.AUTO_SAVE_DELAY_MS] = delayMs.coerceIn(250L, 3000L) }
    }

    suspend fun setConfirmBeforeDelete(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.CONFIRM_BEFORE_DELETE] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultCategory(category: String) {
        context.pinotebookDataStore.edit { it[Keys.DEFAULT_CATEGORY] = category.ifBlank { "Personal" } }
    }

    suspend fun setDefaultTaskPriority(priority: String) {
        context.pinotebookDataStore.edit { it[Keys.DEFAULT_TASK_PRIORITY] = priority }
    }

    suspend fun setImageQualityPreset(preset: String) {
        context.pinotebookDataStore.edit { it[Keys.IMAGE_QUALITY_PRESET] = preset }
    }

    suspend fun setNotificationSound(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.NOTIFICATION_SOUND] = enabled }
    }

    suspend fun setNotificationVibrate(enabled: Boolean) {
        context.pinotebookDataStore.edit { it[Keys.NOTIFICATION_VIBRATE] = enabled }
    }
}
