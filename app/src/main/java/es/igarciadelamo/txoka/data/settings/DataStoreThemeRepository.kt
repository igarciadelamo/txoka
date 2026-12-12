package es.igarciadelamo.txoka.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import es.igarciadelamo.txoka.domain.settings.ThemeMode
import es.igarciadelamo.txoka.domain.settings.ThemeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreThemeRepository(private val dataStore: DataStore<Preferences>) : ThemeRepository {
    private val darkTheme = booleanPreferencesKey("ui.dark_theme")

    override val mode: Flow<ThemeMode> = dataStore.data
        .map { preferences ->
            when (preferences[darkTheme]) {
                null -> ThemeMode.SYSTEM
                false -> ThemeMode.LIGHT
                true -> ThemeMode.DARK
            }
        }
        .catch { error ->
            if (error !is IOException) throw error
            emit(ThemeMode.SYSTEM)
        }
        .distinctUntilChanged()

    override suspend fun setMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            when (mode) {
                ThemeMode.SYSTEM -> preferences.remove(darkTheme)
                ThemeMode.LIGHT -> preferences[darkTheme] = false
                ThemeMode.DARK -> preferences[darkTheme] = true
            }
        }
    }
}
