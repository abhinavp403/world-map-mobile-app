package dev.abhinav.worldmap.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.abhinav.worldmap.domain.QuizMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode(val key: String) { SYSTEM("system"), LIGHT("light"), DARK("dark") }

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** iso2 codes. */
    val learned: Set<String> = emptySet(),
    val bestScores: Map<QuizMode, Int> = emptyMap(),
)

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    private val themeKey = stringPreferencesKey("theme")
    private val learnedKey = stringSetPreferencesKey("learned")
    private val bestKeys = QuizMode.entries.associateWith { intPreferencesKey("best_${it.key}") }

    val settings: Flow<Settings> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            Settings(
                themeMode = ThemeMode.entries.find { it.key == p[themeKey] } ?: ThemeMode.SYSTEM,
                learned = p[learnedKey].orEmpty(),
                bestScores = buildMap {
                    bestKeys.forEach { (mode, key) -> p[key]?.let { put(mode, it) } }
                },
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeKey] = mode.key }
    }

    suspend fun toggleLearned(iso2: String) {
        dataStore.edit { p ->
            val learned = p[learnedKey].orEmpty()
            p[learnedKey] = if (iso2 in learned) learned - iso2 else learned + iso2
        }
    }

    /** Saves [score] if it beats the stored best, and returns the best as it was before. */
    suspend fun recordScore(mode: QuizMode, score: Int): Int? {
        val key = bestKeys.getValue(mode)
        var previous: Int? = null
        dataStore.edit { p ->
            previous = p[key]
            if (score > (previous ?: -1)) p[key] = score
        }
        return previous
    }
}
