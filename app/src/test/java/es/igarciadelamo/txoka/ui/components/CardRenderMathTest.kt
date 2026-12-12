package es.igarciadelamo.txoka.ui.components

import es.igarciadelamo.txoka.domain.profile.CardPalette
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CardRenderMathTest {
    @Test
    fun `holographic diffraction responds to small tilts on both axes`() {
        val first = CardPalette.Default.accent.argb.toInt()
        val second = CardPalette.Default.accent2.argb.toInt()
        val initial = foilColor(.4f, CardMotion(), first, second)
        assertNotEquals(initial, foilColor(.4f, CardMotion(.1f, 0f), first, second))
        assertNotEquals(initial, foilColor(.4f, CardMotion(0f, .1f), first, second))
    }
}
