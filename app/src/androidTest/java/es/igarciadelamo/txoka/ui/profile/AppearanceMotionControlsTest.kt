package es.igarciadelamo.txoka.ui.profile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.ui.components.CardMotionController
import es.igarciadelamo.txoka.ui.theme.TxokaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppearanceMotionControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun joystickStaysInPlaceWhenAxisValuesChangeLengthOrSign() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val controller = CardMotionController(sensorsAvailable = false)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.5f)) {
                TxokaTheme {
                    AppearanceMotionControls(controller, paused = true, onPausedChange = {})
                }
            }
        }
        val joystick = compose.onNodeWithContentDescription(context.getString(R.string.appearance_joystick))
        val originalBounds = joystick.fetchSemanticsNode().boundsInRoot
        val readoutBounds = compose.onNodeWithText(context.getString(R.string.appearance_tilt, 0, 0))
            .fetchSemanticsNode().boundsInRoot
        for ((x, y) in listOf(-1 to 9, 10 to -10, -100 to -100, 100 to 100, 0 to 0)) {
            compose.runOnIdle { controller.updateManual(x / 100f, y / 100f) }
            val readout = compose.onNodeWithText(context.getString(R.string.appearance_tilt, x, y))
            assertEquals(readoutBounds, readout.fetchSemanticsNode().boundsInRoot)
            assertEquals(originalBounds, joystick.fetchSemanticsNode().boundsInRoot)
        }
    }
}
