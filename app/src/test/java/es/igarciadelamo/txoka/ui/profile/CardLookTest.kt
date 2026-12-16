package es.igarciadelamo.txoka.ui.profile

import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardEffect
import es.igarciadelamo.txoka.domain.profile.CardMosaic
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.profile.TextFinish
import es.igarciadelamo.txoka.domain.profile.TextSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardLookTest {
    @Test
    fun `picking a look keeps the fields this stage cannot draw`() {
        val card = CardPalette.Default.copy(
            appearance = CardAppearance(
                background = CardBackground.NACRE,
                mosaic = CardMosaic.NATURE_BIRDS,
                effect = CardEffect.FIRE,
            ),
        )

        val picked = card.look(CardBackground.GRADIENT)

        assertEquals(CardBackground.GRADIENT, picked.appearance?.background)
        assertEquals(CardMosaic.NATURE_BIRDS, picked.appearance?.mosaic)
        assertEquals(CardEffect.FIRE, picked.appearance?.effect)
    }

    @Test
    fun `a look is the background, so lettering and corners go back to the design`() {
        val card = CardPalette.Default.copy(
            appearance = CardAppearance(
                background = CardBackground.STAINED_GLASS,
                name = CardTextStyle(finish = TextFinish.METAL, size = TextSize.XL, color = RgbColor(1, 2, 3)),
                data = CardTextStyle(finish = TextFinish.FRAME, size = TextSize.S),
                topRight = RgbColor(10, 20, 30),
                bottomLeft = RgbColor(40, 50, 60),
            ),
        )

        val picked = card.look(CardBackground.HOLOGRAM)

        assertEquals(CardAppearance().name, picked.appearance?.name)
        assertEquals(CardAppearance().data, picked.appearance?.data)
        assertNull(picked.appearance?.topRight)
        assertNull(picked.appearance?.bottomLeft)
    }

    @Test
    fun `the card keeps its accent colours across looks`() {
        val legacy = CardPalette(RgbColor(0xF9, 0x73, 0x16), RgbColor(0xFB, 0xBF, 0x24))

        val picked = legacy.look(CardBackground.HOLOGRAM)

        assertEquals(CardBackground.HOLOGRAM, picked.appearance?.background)
        assertEquals(legacy.accent, picked.accent)
        assertEquals(legacy.accent2, picked.accent2)
    }

    @Test
    fun `a legacy card gains an appearance the first time it picks a look`() {
        val legacy = CardPalette(RgbColor(0x4F, 0x46, 0xE5), RgbColor(0x0E, 0x74, 0x90))
        assertNull(legacy.appearance)

        val picked = legacy.look(CardBackground.FLAT)

        assertEquals(CardAppearance(background = CardBackground.FLAT), picked.appearance)
    }
}
