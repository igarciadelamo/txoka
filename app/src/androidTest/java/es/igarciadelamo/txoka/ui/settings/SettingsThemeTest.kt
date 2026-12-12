package es.igarciadelamo.txoka.ui.settings

import android.content.res.Configuration
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.igarciadelamo.txoka.MainActivity
import es.igarciadelamo.txoka.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SettingsThemeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun themeChoiceUpdatesSystemBarsAndSurvivesRecreation() {
        val activity = compose.activity
        val repository = activity.themeRepository
        val original = runBlocking { repository.mode.first() }
        val nightMode = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val settings = hasContentDescription(activity.getString(R.string.action_settings))
        val dark = activity.getString(R.string.settings_theme_dark)
        val light = activity.getString(R.string.settings_theme_light)
        val system = activity.getString(R.string.settings_theme_system)

        compose.waitUntilExactlyOneExists(settings, TIMEOUT_MS)
        compose.onNode(settings).performClick()
        try {
            compose.onNodeWithText(dark).performClick()
            assertTheme(dark, lightBars = false)
            compose.activityRule.scenario.recreate()
            assertTheme(dark, lightBars = false)

            compose.onNodeWithText(light).performClick()
            assertTheme(light, lightBars = true)
            compose.onNodeWithText(system).performClick()
            assertTheme(system, lightBars = nightMode != Configuration.UI_MODE_NIGHT_YES)
        } finally {
            runBlocking { repository.setMode(original) }
        }
    }

    private fun assertTheme(label: String, lightBars: Boolean) {
        compose.waitUntilExactlyOneExists(hasText(label) and isSelected(), TIMEOUT_MS)
        val window = compose.activity.window
        compose.waitUntil("System bars match $label", TIMEOUT_MS) {
            compose.runOnIdle {
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                bars.isAppearanceLightStatusBars == lightBars && bars.isAppearanceLightNavigationBars == lightBars
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
