package es.igarciadelamo.txoka.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun `only system mode tracks the device theme`() {
        for (systemDark in listOf(true, false)) {
            assertEquals(systemDark, ThemeMode.SYSTEM.isDark(systemDark))
            assertTrue(ThemeMode.DARK.isDark(systemDark))
            assertFalse(ThemeMode.LIGHT.isDark(systemDark))
        }
    }
}
