@file:Suppress("MagicNumber")

package es.igarciadelamo.txoka.ui.components

import es.igarciadelamo.txoka.domain.profile.RgbColor

/**
 * Mean WCAG luminance of the surface behind the card lettering, so automatic text can pick a
 * readable tone. Materials are generated from artwork the app cannot reason about analytically,
 * so the rendered pixels are the only honest source. The sample is limited to the area the name
 * and the contact rows occupy: a bright corner nobody writes on must not flip the whole card.
 */
internal fun surfaceLuminance(pixels: IntArray, width: Int, height: Int): Float {
    if (width <= 0 || height <= 0 || pixels.size < width * height) return 0f
    val stepX = (width / SAMPLES_PER_AXIS).coerceAtLeast(1)
    val stepY = (height / SAMPLES_PER_AXIS).coerceAtLeast(1)
    var total = 0.0
    var count = 0
    var y = (height * LETTERING_TOP).toInt()
    val bottom = (height * LETTERING_BOTTOM).toInt()
    while (y < bottom) {
        var x = (width * LETTERING_LEFT).toInt()
        val right = (width * LETTERING_RIGHT).toInt()
        while (x < right) {
            total += pixelLuminance(pixels[y * width + x])
            count++
            x += stepX
        }
        y += stepY
    }
    return if (count == 0) 0f else (total / count).toFloat()
}

private fun pixelLuminance(argb: Int): Double =
    RgbColor((argb shr RED_SHIFT) and BYTE_MASK, (argb shr GREEN_SHIFT) and BYTE_MASK, argb and BYTE_MASK)
        .relativeLuminance()

private const val SAMPLES_PER_AXIS = 24

/** The card lays its name and contact rows out in the upper left of the face. */
private const val LETTERING_LEFT = .04
private const val LETTERING_RIGHT = .68
private const val LETTERING_TOP = .04
private const val LETTERING_BOTTOM = .80

private const val BYTE_MASK = 0xFF
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
