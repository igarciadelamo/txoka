package es.igarciadelamo.txoka.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardAppearanceSupportTest {
    @Test
    fun `all backgrounds and text choices can render without deferred layers`() {
        CardBackground.entries.forEach { background ->
            TextFinish.entries.forEach { finish ->
                TextSize.entries.forEach { size ->
                    val appearance = CardAppearance(
                        background = background,
                        name = CardTextStyle(finish, size, RgbColor(10, 20, 30)),
                        data = CardTextStyle(finish, size, RgbColor(40, 50, 60)),
                    )
                    assertTrue("$background $finish $size", CardAppearanceSupport.canRender(appearance))
                }
            }
        }
    }

    @Test
    fun `known mosaics remain round trippable while rendering is unavailable`() {
        assertFalse(CardAppearanceSupport.MOSAICS)
        CardMosaic.entries.filter { it != CardMosaic.NONE }.forEach { mosaic ->
            val appearance = CardAppearance(mosaic = mosaic)
            val encoded = CardAppearanceCodec.encode(appearance)

            assertFalse(mosaic.name, CardAppearanceSupport.canRender(appearance))
            assertEquals(appearance, CardAppearanceCodec.decode(encoded))
            assertEquals(encoded, CardAppearanceCodec.encode(appearance))
        }
    }

    @Test
    fun `known effects remain round trippable while rendering is unavailable`() {
        assertFalse(CardAppearanceSupport.EFFECTS)
        CardEffect.entries.filter { it != CardEffect.NONE }.forEach { effect ->
            val appearance = CardAppearance(effect = effect)
            val encoded = CardAppearanceCodec.encode(appearance)

            assertFalse(effect.name, CardAppearanceSupport.canRender(appearance))
            assertEquals(appearance, CardAppearanceCodec.decode(encoded))
            assertEquals(encoded, CardAppearanceCodec.encode(appearance))
        }
    }
}
