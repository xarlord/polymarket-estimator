package com.gravitywell.game.data.datasource.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore preferences for game settings and quick access data.
 */
@Singleton
class GamePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val formatter = DateTimeFormatter.ofPattern(DATE_FORMAT)

    // Settings keys
    private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    private val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    private val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    private val SELECTED_SKIN = stringPreferencesKey("selected_skin")
    private val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
    private val COLORBLIND_MODE = stringPreferencesKey("colorblind_mode")

    // Gameplay keys
    private val CURRENT_SCORE = stringPreferencesKey("current_score")
    private val CURRENT_DISTANCE = stringPreferencesKey("current_distance")
    private val LAST_PLAYED_DATE = stringPreferencesKey("last_played_date")
    private val LOGIN_STREAK = stringPreferencesKey("login_streak")

    /**
     * Observes sound enabled preference.
     */
    val soundEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[SOUND_ENABLED] ?: true
    }

    /**
     * Observes haptics enabled preference.
     */
    val hapticsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[HAPTICS_ENABLED] ?: true
    }

    /**
     * Observes music enabled preference.
     */
    val musicEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[MUSIC_ENABLED] ?: true
    }

    /**
     * Observes selected skin ID.
     */
    val selectedSkin: Flow<String> = dataStore.data.map { prefs ->
        prefs[SELECTED_SKIN] ?: "default"
    }

    /**
     * Observes high contrast mode.
     */
    val highContrastMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[HIGH_CONTRAST_MODE] ?: false
    }

    /**
     * Observes colorblind mode.
     * Values: "none", "protanopia", "deuteranopia", "tritanopia"
     */
    val colorblindMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[COLORBLIND_MODE] ?: "none"
    }

    /**
     * Sets sound enabled.
     */
    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SOUND_ENABLED] = enabled
        }
    }

    /**
     * Sets haptics enabled.
     */
    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[HAPTICS_ENABLED] = enabled
        }
    }

    /**
     * Sets music enabled.
     */
    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[MUSIC_ENABLED] = enabled
        }
    }

    /**
     * Sets selected skin ID.
     */
    suspend fun setSelectedSkin(skinId: String) {
        dataStore.edit { prefs ->
            prefs[SELECTED_SKIN] = skinId
        }
    }

    /**
     * Sets high contrast mode.
     */
    suspend fun setHighContrastMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[HIGH_CONTRAST_MODE] = enabled
        }
    }

    /**
     * Sets colorblind mode.
     */
    suspend fun setColorblindMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[COLORBLIND_MODE] = mode
        }
    }

    /**
     * Gets today's date string.
     */
    fun getTodayDate(): String {
        return LocalDate.now().format(formatter)
    }

    /**
     * Checks if the last played date was today.
     */
    suspend fun isLastPlayedToday(): Boolean {
        val lastDate = dataStore.data.map { prefs ->
            prefs[LAST_PLAYED_DATE]
        }
        return lastDate.map { date ->
            date == getTodayDate()
        }.first() ?: false
    }

    /**
     * Gets current login streak.
     */
    fun getLoginStreak(): Flow<Int> = dataStore.data.map { prefs ->
        prefs[LOGIN_STREAK]?.toIntOrNull() ?: 0
    }

    /**
     * Updates login streak based on last played date.
     * Returns new streak value.
     */
    suspend fun updateLoginStreak(): Int {
        val today = getTodayDate()
        val yesterday = LocalDate.now().minusDays(1).format(formatter)

        // Get current values
        val lastDate = dataStore.data.first()[LAST_PLAYED_DATE]
        val currentStreak = dataStore.data.first()[LOGIN_STREAK]?.toIntOrNull() ?: 0

        val newStreak = when {
            lastDate == today -> currentStreak // Already played today
            lastDate == yesterday -> currentStreak + 1 // Played yesterday, increment
            else -> 1 // Missed days, reset to 1
        }

        // Update dataStore
        dataStore.edit { prefs ->
            prefs[LOGIN_STREAK] = newStreak.toString()
            prefs[LAST_PLAYED_DATE] = today
        }

        return newStreak
    }

    /**
     * Resets login streak to 1.
     */
    suspend fun resetLoginStreak() {
        dataStore.edit { prefs ->
            prefs[LOGIN_STREAK] = "1"
        }
    }

    /**
     * Gets current saved game score.
     */
    fun getCurrentScore(): Flow<Int> = dataStore.data.map { prefs ->
        prefs[CURRENT_SCORE]?.toIntOrNull() ?: 0
    }

    /**
     * Saves current game score.
     */
    suspend fun saveCurrentScore(score: Int) {
        dataStore.edit { prefs ->
            prefs[CURRENT_SCORE] = score.toString()
        }
    }

    /**
     * Gets current saved game distance.
     */
    fun getCurrentDistance(): Flow<Float> = dataStore.data.map { prefs ->
        prefs[CURRENT_DISTANCE]?.toFloatOrNull() ?: 0f
    }

    /**
     * Saves current game distance.
     */
    suspend fun saveCurrentDistance(distance: Float) {
        dataStore.edit { prefs ->
            prefs[CURRENT_DISTANCE] = distance.toString()
        }
    }

    /**
     * Clears all current game data (used on game over/reset).
     */
    suspend fun clearCurrentGame() {
        dataStore.edit { prefs ->
            prefs.remove(CURRENT_SCORE)
            prefs.remove(CURRENT_DISTANCE)
        }
    }

    companion object {
        private const val DATE_FORMAT = "yyyy-MM-dd"
    }
}
