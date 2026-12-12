@file:Suppress("MagicNumber")

package es.igarciadelamo.txoka.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private val NoiseField = FloatArray(64 * 64).also { field ->
    var seed = 0x6d2b79f5L
    field.indices.forEach { index ->
        seed = (seed * 1664525 + 1013904223) and 0xFFFFFFFFL
        field[index] = (seed / 4294967295.0).toFloat()
    }
}

internal fun noise(x: Float, y: Float): Float {
    val ix = floor(x).toInt()
    val iy = floor(y).toInt()
    val sx = smooth(x - ix)
    val sy = smooth(y - iy)
    val row = (iy and 63) * 64
    val next = ((iy + 1) and 63) * 64
    val a = NoiseField[row + (ix and 63)]
    val b = NoiseField[row + ((ix + 1) and 63)]
    val c = NoiseField[next + (ix and 63)]
    val d = NoiseField[next + ((ix + 1) and 63)]
    return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy
}

internal fun fbm(x: Float, y: Float): Float = noise(x, y) * .57f + noise(x * 2.03f + 7.1f, y * 2.03f + 1.7f) * .28f +
    noise(x * 4.11f + 13.8f, y * 4.11f + 3.4f) * .15f

internal fun unit(value: Float): Float = value.coerceIn(0f, 1f)

internal fun smooth(value: Float): Float {
    val n = unit(value)
    return n * n * (3 - 2 * n)
}

internal fun fraction(value: Float): Float = value - floor(value)

internal fun materialSeed(value: Int): Float {
    val sample = sin(value * 127.1 + 311.7) * 43758.5453123
    return (sample - floor(sample)).toFloat()
}

internal fun argb(alpha: Float, red: Float, green: Float, blue: Float): Int =
    ((unit(alpha) * 255).roundToInt() shl 24) or (red.roundToInt().coerceIn(0, 255) shl 16) or
        (green.roundToInt().coerceIn(0, 255) shl 8) or blue.roundToInt().coerceIn(0, 255)

internal fun foilColor(position: Float, motion: CardMotion, first: Int, second: Int): Int {
    val yaw = motion.x * 50 * PI / 180
    val pitch = motion.y * 50 * PI / 180
    val path = sin(yaw) * cos(pitch) * 440 + sin(pitch) * 360 + position * 510
    fun channel(shift: Int, wavelength: Int): Float {
        val a = first shr shift and 255
        val b = second shr shift and 255
        val tint = a * (1 - unit(position)) + b * unit(position)
        val film = .5 + .5 * cos(2 * PI * path / wavelength)
        return (tint * .46 + (68 + film * 187) * .54).toFloat()
    }
    return argb(1f, channel(16, 650), channel(8, 510), channel(0, 410))
}
