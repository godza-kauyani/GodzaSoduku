package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sudokuPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kanso_sudoku_prefs"
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    fun next(): ThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highlightSameDigits: Boolean = true,
    val highlightPeers: Boolean = true,
    val autoRemoveNotes: Boolean = true,
    val showConflicts: Boolean = true,
    val checkAgainstSolution: Boolean = true,
    val mistakeLimitEnabled: Boolean = true,
    val showTimer: Boolean = true,
    val hideCompletedDigits: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

class PreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.sudokuPreferencesDataStore)

    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserPreferences(
                themeMode = ThemeMode.fromRaw(prefs[KEY_THEME_MODE]),
                highlightSameDigits = prefs[KEY_HIGHLIGHT_SAME] ?: true,
                highlightPeers = prefs[KEY_HIGHLIGHT_PEERS] ?: true,
                autoRemoveNotes = prefs[KEY_AUTO_REMOVE_NOTES] ?: true,
                showConflicts = prefs[KEY_SHOW_CONFLICTS] ?: true,
                checkAgainstSolution = prefs[KEY_CHECK_SOLUTION] ?: true,
                mistakeLimitEnabled = prefs[KEY_MISTAKE_LIMIT] ?: true,
                showTimer = prefs[KEY_SHOW_TIMER] ?: true,
                hideCompletedDigits = prefs[KEY_HIDE_COMPLETED] ?: true,
                hapticsEnabled = prefs[KEY_HAPTICS] ?: true,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun updateBoolean(key: BooleanPrefKey, value: Boolean) {
        dataStore.edit { it[key.prefKey] = value }
    }

    enum class BooleanPrefKey(internal val prefKey: Preferences.Key<Boolean>) {
        HIGHLIGHT_SAME(KEY_HIGHLIGHT_SAME),
        HIGHLIGHT_PEERS(KEY_HIGHLIGHT_PEERS),
        AUTO_REMOVE_NOTES(KEY_AUTO_REMOVE_NOTES),
        SHOW_CONFLICTS(KEY_SHOW_CONFLICTS),
        CHECK_SOLUTION(KEY_CHECK_SOLUTION),
        MISTAKE_LIMIT(KEY_MISTAKE_LIMIT),
        SHOW_TIMER(KEY_SHOW_TIMER),
        HIDE_COMPLETED(KEY_HIDE_COMPLETED),
        HAPTICS(KEY_HAPTICS),
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_HIGHLIGHT_SAME = booleanPreferencesKey("highlight_same_digits")
        val KEY_HIGHLIGHT_PEERS = booleanPreferencesKey("highlight_peers")
        val KEY_AUTO_REMOVE_NOTES = booleanPreferencesKey("auto_remove_notes")
        val KEY_SHOW_CONFLICTS = booleanPreferencesKey("show_conflicts")
        val KEY_CHECK_SOLUTION = booleanPreferencesKey("check_against_solution")
        val KEY_MISTAKE_LIMIT = booleanPreferencesKey("mistake_limit_enabled")
        val KEY_SHOW_TIMER = booleanPreferencesKey("show_timer")
        val KEY_HIDE_COMPLETED = booleanPreferencesKey("hide_completed_digits")
        val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")
    }
}
