package es.igarciadelamo.txoka.domain.settings

import kotlinx.coroutines.flow.Flow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

interface ThemeRepository {
    val mode: Flow<ThemeMode>

    suspend fun setMode(mode: ThemeMode)
}
