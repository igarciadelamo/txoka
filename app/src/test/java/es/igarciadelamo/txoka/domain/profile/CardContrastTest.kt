package es.igarciadelamo.txoka.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardContrastTest {
    @Test
    fun `every preset reaches AA on both gradient stops`() {
        CardPalette.Presets.forEach { palette ->
            val content = CardContrast.contentColor(palette)
            val ratio = CardContrast.worstRatio(palette, content)

            assertTrue(
                "Preset ${palette.accent.hex} -> ${palette.accent2.hex} scores $ratio",
                ratio >= CardContrast.BODY_MIN_RATIO,
            )
        }
    }

    @Test
    fun `dark cards get light text and light cards get dark text`() {
        val dark = CardPalette(RgbColor(0x10, 0x10, 0x10), RgbColor(0x33, 0x41, 0x55))
        val light = CardPalette(RgbColor(0xFB, 0xBF, 0x24), RgbColor(0xF9, 0x73, 0x16))

        assertEquals(CardContrast.LightContent, CardContrast.contentColor(dark))
        assertEquals(CardContrast.DarkContent, CardContrast.contentColor(light))
    }

    @Test
    fun `picks the side with the best worst case`() {
        // The second stop decides: cyan is far too light for white text.
        val palette = CardPalette(RgbColor(0x4F, 0x46, 0xE5), RgbColor(0x22, 0xD3, 0xEE))

        assertEquals(CardContrast.DarkContent, CardContrast.contentColor(palette))
        assertTrue(
            CardContrast.worstRatio(palette, CardContrast.DarkContent) >
                CardContrast.worstRatio(palette, CardContrast.LightContent),
        )
    }

    @Test
    fun `custom accents stay readable on the derived gradient`() {
        val palette = CardPalette.fromAccent(RgbColor(0x4F, 0x46, 0xE5))
        val content = CardContrast.contentColor(palette)

        assertTrue(CardContrast.worstRatio(palette, content) >= 4.5)
    }

    @Test
    fun `automatic lettering keeps its finish tone while it stays visible`() {
        val darkMaterial = 0.03f

        assertEquals(CardContrast.LightContent, TextFinish.PLAIN.defaultColor)
        assertEquals(TextFinish.PLAIN.defaultColor, CardContrast.automaticColor(TextFinish.PLAIN, darkMaterial))
        assertEquals(TextFinish.METAL.defaultColor, CardContrast.automaticColor(TextFinish.METAL, darkMaterial))
    }

    @Test
    fun `automatic lettering falls back to dark text on a light surface`() {
        val lightMaterial = 0.6f

        assertEquals(CardContrast.DarkContent, CardContrast.automaticColor(TextFinish.PLAIN, lightMaterial))
        assertEquals(CardContrast.DarkContent, CardContrast.automaticColor(TextFinish.METAL, lightMaterial))
    }

    @Test
    fun `a readable surface keeps the finish tone even when white scores higher`() {
        // 0.28 is where nacre lands behind the lettering: white clears the floor at 3.2:1.
        val nacre = 0.28f

        assertEquals(TextFinish.PLAIN.defaultColor, CardContrast.automaticColor(TextFinish.PLAIN, nacre))
        assertEquals(
            CardContrast.LightContent,
            CardContrast.automaticColor(TextFinish.PLAIN, nacre),
        )
    }

    @Test
    fun `automatic lettering never keeps an invisible tone`() {
        listOf(0f, 0.1f, 0.2f, 0.35f, 0.5f, 0.75f, 1f).forEach { luminance ->
            TextFinish.entries.forEach { finish ->
                val ownTone = finish.defaultColor.contrastRatio(luminance.toDouble())
                val chosen = CardContrast.automaticColor(finish, luminance).contrastRatio(luminance.toDouble())

                if (ownTone < CardContrast.VISIBLE_MIN_RATIO) {
                    assertTrue("$finish on $luminance kept $ownTone instead of $chosen", chosen > ownTone)
                    assertTrue("$finish on $luminance still scores $chosen", chosen >= CardContrast.VISIBLE_MIN_RATIO)
                } else {
                    assertEquals(ownTone, chosen, 1e-12)
                }
            }
        }
    }

    @Test
    fun `a colour the user chose survives the surface`() {
        val chosen = RgbColor(0xF9, 0x73, 0x16)

        assertEquals(chosen, CardTextStyle(color = chosen).colorOn(CardPalette.Default, 0.9f))
        assertEquals(chosen, CardTextStyle(color = chosen).colouredOn(CardPalette.Default, 0.9f).effectiveColor)
    }

    @Test
    fun `metal keeps its tone on a gradient it can read`() {
        // Metallic grey scores 2.2:1 on the default gradient, above the visibility floor.
        assertEquals(
            TextFinish.METAL.defaultColor,
            CardTextStyle(finish = TextFinish.METAL).colorOn(CardPalette.Default),
        )
        assertEquals(
            TextFinish.METAL.defaultColor,
            CardTextStyle(finish = TextFinish.METAL).colorOn(CardPalette.Default, 0.02f),
        )
    }

    @Test
    fun `white lettering stays white on a dark palette`() {
        assertEquals(CardContrast.LightContent, CardTextStyle().colorOn(CardPalette.Default))
    }

    @Test
    fun `a light gradient palette turns default lettering dark`() {
        val light = CardPalette(RgbColor(0xF9, 0x73, 0x16), RgbColor(0xFB, 0xBF, 0x24))

        assertEquals(CardContrast.contentColor(light), CardTextStyle().colorOn(light))
        assertEquals(CardContrast.DarkContent, CardTextStyle().colorOn(light))
        assertEquals(CardContrast.DarkContent, CardTextStyle(finish = TextFinish.METAL).colorOn(light))
    }

    @Test
    fun `surface contrast matches the colour overload`() {
        val surface = RgbColor(0x22, 0xD3, 0xEE)

        assertEquals(
            CardContrast.LightContent.contrastRatio(surface),
            CardContrast.LightContent.contrastRatio(surface.relativeLuminance()),
            1e-12,
        )
    }
}
