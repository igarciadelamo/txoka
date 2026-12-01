package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.nfc.NfcStatus
import es.igarciadelamo.txoka.nfc.ShareRoleState
import es.igarciadelamo.txoka.ui.share.ShareScreen
import es.igarciadelamo.txoka.ui.theme.TxokaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalCardPresentationTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val sample = Profile(name = "Marta Ruiz", email = "marta@example.com")
    private val show = context.getString(R.string.qr_show)
    private val back = context.getString(R.string.qr_back_to_card)
    private val flipAction = SemanticsMatcher("The card can be turned over") { node ->
        node.config.getOrNull(SemanticsActions.CustomActions)?.any { it.label == show || it.label == back } == true
    }

    @Test
    fun landscapeHubFitsTheWholeCardAndFlipsInPlace() {
        compose.setContent {
            TxokaTheme(darkTheme = false) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    PersonalHub(Modifier.fillMaxWidth().height(minOf(maxHeight, maxWidth * .62f)).testTag("hub"))
                }
            }
        }
        val card = cardNode().fetchSemanticsNode().boundsInRoot
        val host = compose.onNodeWithTag("hub").fetchSemanticsNode().boundsInRoot
        val edit = compose.onNodeWithContentDescription(context.getString(R.string.action_edit_card))
            .fetchSemanticsNode().boundsInRoot
        assertEquals(card.width / PHYSICAL_CARD_RATIO, card.height, 2f)
        assertTrue(card.width > host.width * .35f)
        assertTrue(card.top >= host.top && card.bottom < host.bottom)
        assertTrue(card.right <= edit.left || edit.right <= card.left)
        val pixels = compose.onNodeWithTag("hub").captureToImage().toPixelMap()
        val belowCard = pixels[
            (card.center.x - host.left).toInt(),
            (card.bottom - host.top + 2).toInt(),
        ]
        assertTrue("The hub must have no reflective floor", belowCard.red > .7f && belowCard.green > .7f)
        assertBothTurnsKeepHeightAndPosition()
    }

    @Test
    fun portraitHubKeepsTheCardInPlaceWithLargeSystemText() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.5f)) {
                TxokaTheme {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        PersonalHub(Modifier.width(minOf(maxWidth, maxHeight * .55f)).height(maxHeight))
                    }
                }
            }
        }
        assertBothTurnsKeepHeightAndPosition()
    }

    @Test
    fun expandedPersonalCardFlipsInPlace() {
        compose.setContent { TxokaTheme { CardViewer(sample, allowQr = true, onDismiss = {}) } }
        assertBothTurnsKeepHeightAndPosition()
    }

    @Test
    fun expandedReceivedCardHasNoQrActions() {
        compose.setContent { TxokaTheme { CardViewer(sample, allowQr = false, onDismiss = {}) } }
        compose.onAllNodes(flipAction, useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithText(show).assertDoesNotExist()
        compose.onNodeWithText(sample.name, useUnmergedTree = true).performTouchInput { doubleClick() }
        compose.onNodeWithContentDescription(context.getString(R.string.qr_code_description)).assertDoesNotExist()
        compose.onNodeWithText(sample.name, useUnmergedTree = true).assertExists()
    }

    private fun cardNode() = compose.onNode(flipAction, useUnmergedTree = true)

    @Composable
    private fun PersonalHub(modifier: Modifier) {
        ShareScreen(
            profile = sample,
            role = ShareRoleState(),
            requireUnlock = false,
            nfc = NfcStatus.Unavailable,
            onOpenReceived = {},
            onOpenSettings = {},
            onCreateCard = {},
            onEditProfile = {},
            onRoleSelected = {},
            onCancelReturn = {},
            modifier = modifier,
        )
    }

    private fun assertBothTurnsKeepHeightAndPosition() {
        val card = cardNode()
        val front = card.fetchSemanticsNode().boundsInRoot
        compose.mainClock.autoAdvance = false
        try {
            for (label in listOf(back, show)) {
                card.performTouchInput { doubleClick() }
                for (step in listOf(80L, 130L, 240L)) {
                    compose.mainClock.advanceTimeBy(step)
                    val now = card.fetchSemanticsNode().boundsInRoot
                    assertEquals(front.top, now.top, 0f)
                    assertEquals(front.bottom, now.bottom, 0f)
                    assertEquals(front.center.x, now.center.x, .5f)
                }
                compose.onNodeWithText(label).assertExists()
            }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }
}
