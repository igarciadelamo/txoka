package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.profile.TextFinish
import es.igarciadelamo.txoka.domain.profile.TextSize
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.ui.library.LibraryCard
import es.igarciadelamo.txoka.ui.library.libraryProfile
import es.igarciadelamo.txoka.ui.profile.ScaledCardPreview
import es.igarciadelamo.txoka.ui.theme.TxokaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardProportionsTest {
    @get:Rule
    val compose = createComposeRule()

    private val black = RgbColor(0, 0, 0)
    private val card = ReceivedContact(
        id = 1,
        name = "Luna Ruiz",
        phone = "660 112 233",
        email = "luna@example.com",
        linkedin = "luna-li",
        instagram = "luna-ig",
        card = CardPalette(black, black),
    )

    @Test
    fun denseCardKeepsItsFrameAndLastFieldForEachFinishAndPreset() {
        var palette by mutableStateOf(card.card)
        compose.setContent {
            TxokaTheme {
                Box(Modifier.fillMaxSize()) {
                    ContactCard(card.libraryProfile().copy(card = palette), Modifier.testTag("face"), paused = true)
                }
            }
        }
        val legacy = frame()
        assertEquals("Legacy ID-1 frame", legacy.width / PHYSICAL_CARD_RATIO, legacy.height, 1.5f)
        for (finish in TextFinish.entries) {
            for (size in TextSize.entries) {
                val style = CardTextStyle(finish, size)
                compose.runOnIdle {
                    palette = card.card.copy(appearance = CardAppearance(name = style, data = style))
                }
                val face = frame()
                assertEquals("$finish/$size face height", legacy.height, face.height, 1f)
                val instagram = compose.onNodeWithContentDescription(
                    "luna-ig",
                    substring = true,
                    useUnmergedTree = true,
                ).fetchSemanticsNode().boundsInRoot
                assertTrue("Last field clipped for $finish/$size: $instagram", instagram.height > face.height * .04f)
                assertTrue("Last field outside card: $instagram / $face", instagram.bottom <= face.bottom + 1f)
            }
        }
    }

    @Test
    fun authoredNameAndContactGlyphsScaleWithTheCardAcrossViews() {
        var entry by mutableStateOf(Entry.Viewer)
        val style = CardAppearance(background = CardBackground.FLAT)
        val styled = card.copy(card = card.card.copy(appearance = style))
        val profile = styled.libraryProfile()
        compose.setContent {
            TxokaTheme {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val availableHeight = maxHeight
                    val large = minOf(maxWidth, availableHeight * PHYSICAL_CARD_RATIO)
                    val width = if (entry == Entry.Viewer) large else large * .60f
                    Box(Modifier.width(width).testTag("face")) {
                        when (entry) {
                            Entry.Viewer -> ContactCard(profile, motion = CardMotion(), paused = true)
                            Entry.Editor -> ScaledCardPreview(profile, CardMotion(), true, maxHeight = availableHeight)
                            Entry.Library -> LibraryCard(
                                styled,
                                Modifier.height(width / PHYSICAL_CARD_RATIO),
                                paused = true,
                            )
                        }
                    }
                }
            }
        }
        val large = frame()
        val name = inkHeight(card.name)
        val number = requireNotNull(card.phone)
        val phone = inkHeight(number)
        for (view in listOf(Entry.Editor, Entry.Library)) {
            compose.runOnIdle { entry = view }
            val small = frame()
            val scale = small.width / large.width
            assertEquals(.60f, scale, .01f)
            assertEquals("$view name ink", name * scale, inkHeight(card.name).toFloat(), 2f)
            assertEquals("$view data ink", phone * scale, inkHeight(number).toFloat(), 2f)
        }
    }

    @Test
    fun systemFontScalePreservesTheAuthoredNameAndDataProportions() {
        var fontScale by mutableStateOf(1f)
        val style = CardAppearance(background = CardBackground.FLAT)
        val profile = card.copy(card = card.card.copy(appearance = style)).libraryProfile()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TxokaTheme {
                    ContactCard(profile, Modifier.testTag("face"), motion = CardMotion(), paused = true)
                }
            }
        }
        val original = frame()
        val name = inkHeight(card.name)
        val number = requireNotNull(card.phone)
        val phone = inkHeight(number)
        compose.runOnIdle { fontScale = 2f }
        assertEquals(original, frame())
        assertEquals(name, inkHeight(card.name))
        assertEquals(phone, inkHeight(number))
    }

    private fun frame(): Rect = compose.onNodeWithTag("face").fetchSemanticsNode().boundsInRoot

    private fun inkHeight(text: String): Int {
        val image = compose.onNodeWithText(text, useUnmergedTree = true).captureToImage().toPixelMap()
        val ink = (0 until image.height).filter { y ->
            (0 until image.width).any { x -> image[x, y].red > .70f }
        }
        assertTrue("No glyphs rendered for $text", ink.isNotEmpty())
        return ink.last() - ink.first() + 1
    }

    private enum class Entry { Viewer, Editor, Library }
}
