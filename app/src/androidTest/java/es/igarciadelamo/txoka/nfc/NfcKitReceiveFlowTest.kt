package es.igarciadelamo.txoka.nfc

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.igarciadelamo.nfctest.DeliveryMode
import es.igarciadelamo.nfctest.DeliveryResult
import es.igarciadelamo.nfctest.NfcKit
import es.igarciadelamo.nfctest.TagBehavior
import es.igarciadelamo.nfctest.TagRecord
import es.igarciadelamo.nfctest.TagSpec
import es.igarciadelamo.txoka.MainActivity
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.protocol.NdefMessage
import es.igarciadelamo.txoka.domain.protocol.VCardPayload
import es.igarciadelamo.txoka.domain.protocol.VCardSerializer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Base64

/**
 * Exercises the receive flow with fake tags built by NFC Kit.
 *
 * `foreground` and `implicit` cover intent delivery. `reader` opts into NFC Kit 0.5.0's simulated
 * `Ndef.connect()` and drives the same reader-mode callback as a real tag. HCE and phone-to-phone
 * exchange are still out of reach.
 */
@RunWith(AndroidJUnit4::class)
class NfcKitReceiveFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()
        drainPendingCard()
    }

    @After
    fun tearDown() {
        drainPendingCard()
        // MainActivity calls setIntent in onNewIntent, and ActivityScenario ignores lifecycle
        // events once the intent differs. Restore the launch intent so close() can see DESTROYED.
        runCatching {
            scenario.onActivity { activity ->
                activity.intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClass(activity, MainActivity::class.java)
                }
                activity.finish()
            }
        }
        runCatching { scenario.close() }
    }

    @Test
    fun foregroundCardOpensConfirmation() {
        val result = NfcKit.tap(cardSpec(), DeliveryMode.FOREGROUND)

        assertEquals(result.message, DeliveryResult.CODE_DELIVERED, result.code)
        assertConfirmationShown()
    }

    @Test
    fun implicitCardOpensConfirmation() {
        val result = NfcKit.tap(cardSpec(), DeliveryMode.IMPLICIT)

        assertEquals(result.message, DeliveryResult.CODE_DELIVERED, result.code)
        assertTrue(result.message, result.message.contains("implicit"))
        assertConfirmationShown()
    }

    @Test
    fun readerModeCardOpensConfirmation() {
        assumeTrue("NDEF_READ is unsupported on API ${Build.VERSION.SDK_INT}", Build.VERSION.SDK_INT in READABLE_APIS)

        // A fresh install has no card, so the hub starts in Receive and registers reader mode.
        val result = tapReaderWhenRegistered()

        assertEquals(result.message, DeliveryResult.CODE_DELIVERED, result.code)
        assertConfirmationShown()
    }

    @Test
    fun invalidCardIsRejectedWithoutOpeningTheSheet() {
        val invalid = context.getString(R.string.received_invalid_card)
        assertTrue(
            "A stale rejection message would make this test pass by accident",
            awaitGone(invalid),
        )

        val result = NfcKit.tap(invalidSpec(), DeliveryMode.FOREGROUND)

        assertEquals(result.message, DeliveryResult.CODE_DELIVERED, result.code)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(invalid).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(invalid).assertIsDisplayed()
        composeRule.onAllNodesWithText(context.getString(R.string.action_save_contact)).assertCountEquals(0)
        composeRule.onAllNodesWithText(context.getString(R.string.action_update_contact)).assertCountEquals(0)
    }

    /** Reader mode is enabled from a coroutine, so retry until the facade reports a registration. */
    private fun tapReaderWhenRegistered(): DeliveryResult {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        var result = NfcKit.tap(cardSpec(), DeliveryMode.READER, TagBehavior.NDEF_READ)
        while (result.code == DeliveryResult.CODE_NO_READER && System.currentTimeMillis() < deadline) {
            Thread.sleep(POLL_MS)
            result = NfcKit.tap(cardSpec(), DeliveryMode.READER, TagBehavior.NDEF_READ)
        }
        return result
    }

    private fun assertConfirmationShown() {
        val sharedViaNfc = context.getString(R.string.sheet_shared_via_nfc)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(sharedViaNfc).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(sharedViaNfc).assertIsDisplayed()
        assertTrue(
            "The sender name must be on the confirmation screen",
            composeRule.onAllNodesWithText(CARD_NAME, substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    /** Waits for [text] to disappear; returns false when it is still there at the deadline. */
    private fun awaitGone(text: String): Boolean {
        if (composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()) return true
        return runCatching {
            composeRule.waitUntil(SNACKBAR_MS) {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
            }
        }.isSuccess
    }

    private fun drainPendingCard() {
        composeRule.waitForIdle()
        val discard = context.getString(R.string.action_discard)
        if (composeRule.onAllNodesWithText(discard).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText(discard).performClick()
            composeRule.waitForIdle()
        }
    }

    private fun cardSpec(): TagSpec {
        val vCard = VCardSerializer.encode(
            VCardPayload(
                name = CARD_NAME,
                phone = CARD_PHONE,
                email = CARD_EMAIL,
                linkedin = CARD_LINKEDIN,
                instagram = CARD_INSTAGRAM,
                palette = CardPalette.Presets[2],
            ),
        )
        return spec(
            TagRecord.Mime(NdefMessage.MIME_TYPE, base64(vCard)),
            TagRecord.External(AAR_DOMAIN, AAR_TYPE, base64(NdefMessage.APP_PACKAGE)),
        )
    }

    private fun invalidSpec(): TagSpec {
        val namelessVCard = "BEGIN:VCARD\r\nVERSION:3.0\r\nEND:VCARD\r\n"
        return spec(TagRecord.Mime(NdefMessage.MIME_TYPE, base64(namelessVCard)))
    }

    private fun spec(vararg records: TagRecord): TagSpec = TagSpec(
        uid = UID,
        readOnly = false,
        records = records.toList(),
    )

    private fun base64(value: String): String = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val SNACKBAR_MS = 6_000L
        const val POLL_MS = 100L
        val UID = byteArrayOf(0x01, 0x02, 0x03, 0x04)
        val READABLE_APIS = setOf(26, 30, 34, 35, 36)
        const val AAR_DOMAIN = "android.com"
        const val AAR_TYPE = "pkg"
        const val CARD_NAME = "Marta Ruiz"
        const val CARD_PHONE = "+34 600 111 222"
        const val CARD_EMAIL = "marta@example.com"
        const val CARD_LINKEDIN = "marta-ruiz"
        const val CARD_INSTAGRAM = "marta.ruiz"
    }
}
