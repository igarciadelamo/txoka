package es.igarciadelamo.txoka.ui.profile

import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardContrast
import es.igarciadelamo.txoka.domain.profile.CardEffect
import es.igarciadelamo.txoka.domain.profile.CardMosaic
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.profile.TextFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceEditorStateTest {
    @Test
    fun `name and contact colours are independent and preserve all other layers`() {
        val initial = CardPalette.Default.copy(
            appearance = CardAppearance(
                background = CardBackground.HOLOGRAM,
                mosaic = CardMosaic.NATURE_FISH,
                effect = CardEffect.WATER,
                name = CardTextStyle(finish = TextFinish.METAL),
            ),
        )
        val nameColor = RgbColor(230, 170, 80)
        val dataColor = RgbColor(240, 240, 255)
        val nameChanged = initial.withColour(CardColourTarget.NAME, nameColor)
        val bothChanged = nameChanged.withColour(CardColourTarget.DATA, dataColor)

        assertEquals(nameColor, bothChanged.colourAt(CardColourTarget.NAME))
        assertEquals(dataColor, bothChanged.colourAt(CardColourTarget.DATA))
        assertEquals(initial.accent, bothChanged.accent)
        assertEquals(initial.accent2, bothChanged.accent2)
        assertEquals(initial.appearance?.background, bothChanged.appearance?.background)
        assertEquals(initial.appearance?.mosaic, bothChanged.appearance?.mosaic)
        assertEquals(initial.appearance?.effect, bothChanged.appearance?.effect)
        assertEquals(TextFinish.METAL, bothChanged.appearance?.name?.finish)
    }

    @Test
    fun `changing background colours preserves appearance unsupported by this renderer`() {
        val appearance = CardAppearance(
            background = CardBackground.NACRE,
            mosaic = CardMosaic.NATURE_BIRDS,
            effect = CardEffect.FIRE,
            name = CardTextStyle(finish = TextFinish.EMBOSSED),
            topRight = RgbColor(40, 100, 160),
            bottomLeft = RgbColor(210, 180, 90),
        )
        val initial = CardPalette.Default.copy(appearance = appearance)
        val changed = initial.withColour(CardColourTarget.FIRST, RgbColor(20, 40, 60))
            .withColour(CardColourTarget.SECOND, RgbColor(120, 140, 160))

        assertEquals(appearance, changed.appearance)
        assertEquals(RgbColor(20, 40, 60), changed.accent)
        assertEquals(RgbColor(120, 140, 160), changed.accent2)
    }

    @Test
    fun `changing either gradient colour does not derive or overwrite the other`() {
        val first = RgbColor(250, 210, 150)
        val second = RgbColor(20, 80, 190)
        val initial = CardPalette.Default
        val changed = initial.withColour(CardColourTarget.FIRST, first).withColour(CardColourTarget.SECOND, second)

        assertEquals(first, changed.accent)
        assertEquals(second, changed.accent2)
        assertEquals(CardAppearance(), changed.appearance)
    }

    @Test
    fun `first background or text edit preserves the automatic dark text of a light legacy card`() {
        val legacy = CardPalette(RgbColor(255, 255, 255), RgbColor(245, 235, 225))
        val foreground = CardContrast.contentColor(legacy)
        val explicit = legacy.editableAppearance()
        val background = legacy.copy(appearance = explicit.copy(background = CardBackground.HOLOGRAM))
        val text = legacy.copy(appearance = explicit.copy(name = explicit.name.copy(finish = TextFinish.METAL)))

        assertTrue(foreground.relativeLuminance() < .1)
        listOf(background, text).forEach { changed ->
            assertEquals(foreground, changed.colourAt(CardColourTarget.NAME))
            assertEquals(foreground, changed.colourAt(CardColourTarget.DATA))
            assertEquals(legacy.accent, changed.accent)
            assertEquals(legacy.accent2, changed.accent2)
        }
    }
}
