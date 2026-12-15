package es.igarciadelamo.txoka.domain.profile

/**
 * Chooses the text colour of a card. Both gradient stops count, so the content stays readable
 * across the whole card and not only on the first colour.
 */
object CardContrast {
    /** WCAG 2.1 AA for body text. Large text only needs 3:1, so this covers both. */
    const val BODY_MIN_RATIO = 4.5

    /**
     * Visibility floor, not an AA claim: below 2:1 the glyphs disappear into the surface, so white
     * or near-black takes over. A finish that clears it keeps the tone the user picked it for.
     */
    const val VISIBLE_MIN_RATIO = 2.0

    val LightContent = RgbColor(0xFF, 0xFF, 0xFF)
    val DarkContent = RgbColor(0x1C, 0x1B, 0x1F)

    fun contentColor(palette: CardPalette): RgbColor {
        val light = worstRatio(palette, LightContent)
        val dark = worstRatio(palette, DarkContent)
        return if (light >= dark) LightContent else DarkContent
    }

    /** Contrast of [content] against the least readable stop of [palette]. */
    fun worstRatio(palette: CardPalette, content: RgbColor): Double =
        minOf(palette.accent.contrastRatio(content), palette.accent2.contrastRatio(content))

    /**
     * Lettering the user did not colour: the finish keeps its own tone (metal stays metal) while it
     * stays visible on a surface of [luminance], and falls back to white or near-black when it is not.
     */
    fun automaticColor(finish: TextFinish, luminance: Float): RgbColor =
        automaticColor(finish) { content -> content.contrastRatio(luminance.toDouble()) }

    /** The same rule for gradients, where the surface is the palette itself. */
    fun automaticColor(finish: TextFinish, palette: CardPalette): RgbColor =
        automaticColor(finish) { content -> worstRatio(palette, content) }

    private fun automaticColor(finish: TextFinish, ratio: (RgbColor) -> Double): RgbColor {
        val ownTone = finish.defaultColor
        val fallback = if (ratio(LightContent) >= ratio(DarkContent)) LightContent else DarkContent
        return if (ratio(ownTone) >= VISIBLE_MIN_RATIO) ownTone else fallback
    }
}
