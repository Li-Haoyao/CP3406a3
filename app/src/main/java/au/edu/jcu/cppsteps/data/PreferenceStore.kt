package au.edu.jcu.cppsteps.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import au.edu.jcu.cppsteps.model.*
import kotlinx.coroutines.flow.*
import java.io.IOException

private val Context.learningPreferences by preferencesDataStore("learning_preferences")
interface PreferenceStore {
    val preferences: Flow<LearningPreferences>
    suspend fun save(value: LearningPreferences)
}
class DataStorePreferences(context: Context) : PreferenceStore {
    private val store = context.applicationContext.learningPreferences
    override val preferences = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }.map { p ->
        LearningPreferences(
            language = Language.entries.find { it.name == p[LANGUAGE] } ?: Language.EN,
            difficulty = Difficulty.entries.find { it.name == p[DIFFICULTY] } ?: Difficulty.FOUNDATION,
            questionCount = (p[COUNT] ?: 5).coerceIn(1, 10),
            theme = ThemeMode.entries.find { it.name == p[THEME] } ?: ThemeMode.SYSTEM)
    }
    override suspend fun save(value: LearningPreferences) {
        require(value.questionCount in 1..10)
        store.edit { p ->
            p[LANGUAGE] = value.language.name; p[DIFFICULTY] = value.difficulty.name
            p[COUNT] = value.questionCount; p[THEME] = value.theme.name
        }
    }
    companion object {
        private val LANGUAGE = stringPreferencesKey("language")
        private val DIFFICULTY = stringPreferencesKey("difficulty")
        private val COUNT = intPreferencesKey("question_count")
        private val THEME = stringPreferencesKey("theme")
    }
}
