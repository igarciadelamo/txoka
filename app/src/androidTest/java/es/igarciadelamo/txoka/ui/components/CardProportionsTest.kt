package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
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
import es.igarciadelamo.txoka.domain.profile.CardEffect
import es.igarciadelamo.txoka.domain.profile.CardMosaic
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.profile.TextFinish
import es.igarciadelamo.txoka.domain.profile.TextSize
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
    private val card = Profile(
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
                    ContactCard(card.copy(card = palette), Modifier.testTag("face"), motion = CardMotion())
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
        val profile = card.copy(card = card.card.copy(appearance = style))
        compose.setContent {
            TxokaTheme {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val availableHeight = maxHeight
                    val large = minOf(maxWidth, availableHeight * PHYSICAL_CARD_RATIO)
                    val width = if (entry == Entry.Viewer) large else large * .60f
                    Box(Modifier.width(width).testTag("face")) {
                        when (entry) {
                            Entry.Viewer -> ContactCard(profile, motion = CardMotion())
                            Entry.Editor -> ScaledCardPreview(profile, CardMotion(), maxHeight = availableHeight)
                        }
                    }
                }
            }
        }
        val large = frame()
        val name = inkHeight(card.name)
        val number = requireNotNull(card.phone)
        val phone = inkHeight(number)
        compose.runOnIdle { entry = Entry.Editor }
        val small = frame()
        val scale = small.width / large.width
        assertEquals(.60f, scale, .01f)
        assertEquals("Editor name ink", name * scale, inkHeight(card.name).toFloat(), 2f)
        assertEquals("Editor data ink", phone * scale, inkHeight(number).toFloat(), 2f)
    }

    @Test
    fun previouslySavedLayersDoNotMaskBackgroundAndLetteringEdits() {
        var style by mutableStateOf(
            CardAppearance(
                mosaic = CardMosaic.NATURE_FISH,
                effect = CardEffect.WATER,
                name = CardTextStyle(color = RgbColor(0, 255, 0)),
            ),
        )
        compose.setContent {
            TxokaTheme {
                val palette = CardPalette(RgbColor(255, 0, 0), RgbColor(0, 0, 255), style)
                ContactCard(card.copy(card = palette), Modifier.testTag("face"), motion = CardMotion())
            }
        }

        val face = compose.onNodeWithTag("face")
        val gradient = face.captureToImage().toPixelMap()
        compose.runOnIdle { style = style.copy(background = CardBackground.FLAT) }
        val flat = face.captureToImage().toPixelMap()
        val x = flat.width * 4 / 5
        val y = flat.height / 2
        assertTrue("Background did not change", gradient[x, y].blue > .1f && flat[x, y].blue < .05f)
        assertTrue("Flat fill did not use the first colour", flat[x, y].red > .95f)

        val name = compose.onNodeWithText(card.name, useUnmergedTree = true).captureToImage().toPixelMap()
        val hasGreenInk = (0 until name.height).any { row ->
            (0 until name.width).any { col -> name[col, row].green > .9f && name[col, row].red < .1f }
        }
        assertTrue("The name lost its authored colour", hasGreenInk)
    }

    @Test
    fun systemFontScalePreservesTheAuthoredNameAndDataProportions() {
        var fontScale by mutableStateOf(1f)
        val style = CardAppearance(background = CardBackground.FLAT)
        val profile = card.copy(card = card.card.copy(appearance = style))
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TxokaTheme {
                    ContactCard(profile, Modifier.testTag("face"), motion = CardMotion())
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

    private enum class Entry { Viewer, Editor }
}
