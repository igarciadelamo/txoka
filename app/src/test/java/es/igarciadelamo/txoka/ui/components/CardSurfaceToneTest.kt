package es.igarciadelamo.txoka.ui.components

import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardContrast
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.profile.TextFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The card lettering the user did not colour follows the painted surface. These tests render the
 * shipped artwork, so a material that becomes too light or too dark fails here instead of shipping
 * unreadable text.
 */
class CardSurfaceToneTest {
    @Test
    fun `measures the mean luminance of the painted pixels`() {
        assertEquals(1f, surfaceLuminance(IntArray(SIZE * SIZE) { WHITE }, SIZE, SIZE), TOLERANCE)
        assertEquals(0f, surfaceLuminance(IntArray(SIZE * SIZE) { BLACK }, SIZE, SIZE), TOLERANCE)
        // WCAG sRGB grey 128 scores 0.2159, not 0.5.
        assertEquals(0.2159f, surfaceLuminance(IntArray(SIZE * SIZE) { GREY }, SIZE, SIZE), 0.001f)
    }

    @Test
    fun `a bright corner without lettering does not flip the card`() {
        // Left two thirds dark, right third and bottom blown out: that is where a tinted corner sits.
        val pixels = IntArray(SIZE * SIZE) { index ->
            val x = index % SIZE
            val y = index / SIZE
            if (x < SIZE * 2 / 3 && y < SIZE * 4 / 5) BLACK else WHITE
        }

        val luminance = surfaceLuminance(pixels, SIZE, SIZE)

        assertEquals(0f, luminance, 0.001f)
        assertEquals(CardContrast.LightContent, CardTextStyle().colorOn(CardPalette.Default, luminance))
    }

    @Test
    fun `a light surface under the lettering does flip the card`() {
        val luminance = surfaceLuminance(IntArray(SIZE * SIZE) { WHITE }, SIZE, SIZE)

        assertEquals(CardContrast.DarkContent, CardTextStyle().colorOn(CardPalette.Default, luminance))
    }

    @Test
    fun `rejects buffers that do not match the texture size`() {
        assertEquals(0f, surfaceLuminance(IntArray(4), 8, 8), TOLERANCE)
        assertEquals(0f, surfaceLuminance(IntArray(0), 0, 0), TOLERANCE)
    }

    @Test
    fun `automatic lettering stays visible on every shipped material`() {
        materials.forEach { background ->
            palettes.forEach { palette ->
                val luminance = luminance(background, palette)
                val where = "${background.name} with ${palette.accent.hex} at $luminance"

                assertVisible(CardTextStyle(), palette, luminance, where)
                assertVisible(CardTextStyle(finish = TextFinish.METAL), palette, luminance, where)
            }
        }
    }

    /** Either the finish's own tone clears the floor, or a readable one replaces it. */
    private fun assertVisible(style: CardTextStyle, palette: CardPalette, luminance: Float, where: String) {
        val ownTone = style.effectiveColor
        val chosen = style.colorOn(palette, luminance)
        val ownRatio = ownTone.contrastRatio(luminance.toDouble())
        val ratio = chosen.contrastRatio(luminance.toDouble())

        if (ownRatio < CardContrast.VISIBLE_MIN_RATIO) {
            assertNotEquals("${style.finish} kept an invisible tone on $where", ownTone, chosen)
            assertTrue("${style.finish} on $where scores $ratio", ratio > ownRatio)
        } else {
            assertEquals("${style.finish} lost its tone on $where", ownTone, chosen)
        }
    }

    @Test
    fun `metal lettering stops blending into nacre`() {
        val luminance = luminance(CardBackground.NACRE, CardPalette.Default)
        val ownTone = TextFinish.METAL.defaultColor

        assertTrue(
            "The metal finish painted ${ownTone.hex} on nacre at ${ownTone.contrastRatio(luminance.toDouble())}",
            ownTone.contrastRatio(luminance.toDouble()) < CardContrast.VISIBLE_MIN_RATIO,
        )
        val color = CardTextStyle(finish = TextFinish.METAL).colorOn(CardPalette.Default, luminance)
        assertNotEquals(ownTone, color)
        assertTrue(color.contrastRatio(luminance.toDouble()) > ownTone.contrastRatio(luminance.toDouble()))
    }

    @Test
    fun `a light palette turns nacre lettering dark`() {
        val light = CardPalette(RgbColor(0xFB, 0xBF, 0x24), RgbColor(0x22, 0xD3, 0xEE))

        val nacre = luminance(CardBackground.NACRE, light)
        val glass = luminance(CardBackground.STAINED_GLASS, light)

        assertEquals(CardContrast.DarkContent, CardTextStyle().colorOn(CardPalette.Default, nacre))
        assertEquals(CardContrast.DarkContent, CardTextStyle().colorOn(CardPalette.Default, glass))
    }

    private fun luminance(background: CardBackground, palette: CardPalette): Float {
        val artwork = CardMaterialArtwork.fromBytes(asset(PALETTE_ASSETS.getValue(background)))
        val pixels = CardMaterialTexture(WIDTH, HEIGHT, relief = null, artwork = artwork)
            .render(background, palette.copy(appearance = CardAppearance(background = background)), CardMotion())
        return surfaceLuminance(pixels, WIDTH, HEIGHT)
    }

    private fun asset(name: String): ByteArray =
        listOf(File("src/main/assets/card-materials/$name"), File("app/src/main/assets/card-materials/$name"))
            .first { it.isFile }.readBytes()

    companion object {
        private const val WIDTH = 480
        private const val HEIGHT = 303
        private const val SIZE = 16
        private const val TOLERANCE = 0.0001f
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val GREY = 0xFF808080.toInt()
        private val materials = listOf(CardBackground.STAINED_GLASS, CardBackground.NACRE, CardBackground.BRUSHED_METAL)
        private val palettes = listOf(
            CardPalette.Default,
            CardPalette(RgbColor(0xFB, 0xBF, 0x24), RgbColor(0x22, 0xD3, 0xEE)),
            CardPalette(RgbColor(0x10, 0x10, 0x10), RgbColor(0x33, 0x41, 0x55)),
        )
        private val PALETTE_ASSETS = mapOf(
            CardBackground.STAINED_GLASS to "glass-color.rgb",
            CardBackground.NACRE to "nacre-color.rgb",
            CardBackground.BRUSHED_METAL to "metal-color.rgb",
        )
    }
}
