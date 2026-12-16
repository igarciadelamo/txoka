package es.igarciadelamo.txoka.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class CardMotionTest {
    @Test
    fun `first sensor sample calibrates both axes and small tilts have equal sensitivity`() {
        val projection = CardMotionProjection()
        assertEquals(CardMotion(), projection.update(.2f, -.3f))
        var result = CardMotion()
        repeat(40) { result = projection.update(.3f, -.2f) }
        assertEquals(.26f, result.x, .001f)
        assertEquals(.26f, result.y, .001f)
    }

    @Test
    fun `sensor noise keeps the joystick still both at centre and at a held tilt`() {
        val projection = CardMotionProjection()
        projection.update(0f, 0f)
        for (offset in listOf(.003f, -.004f, .005f, -.001f)) {
            assertEquals(CardMotion(), projection.update(offset, -offset))
        }
        repeat(60) { projection.update(.2f, -.1f) }
        val held = projection.update(.2f, -.1f)
        for (offset in listOf(.003f, -.004f, .005f, -.001f)) {
            assertEquals(held, projection.update(.2f + offset, -.1f - offset))
        }
        repeat(60) { projection.update(0f, 0f) }
        assertEquals(CardMotion(), projection.update(0f, 0f))
    }

    @Test
    fun `deliberate slow tilt accumulates on both axes`() {
        val projection = CardMotionProjection()
        projection.update(0f, 0f)
        var pose = CardMotion()
        for (step in 1..40) {
            pose = projection.update(step * .001f, -step * .001f)
        }
        assertTrue(pose.x > .07f && pose.y < -.07f)
    }

    @Test
    fun `motion saturates and invalid samples preserve the previous pose`() {
        val projection = CardMotionProjection()
        projection.update(0f, 0f)
        var result = CardMotion()
        repeat(60) { result = projection.update(1f, -1f) }
        assertEquals(1f, result.x, .001f)
        assertEquals(-1f, result.y, .001f)
        assertEquals(result, projection.update(Float.NaN, .5f))
        assertEquals(result, projection.update(.5f, Float.POSITIVE_INFINITY))
    }

    @Test
    fun `centering establishes a fresh origin without changing sensor gain`() {
        val projection = CardMotionProjection()
        projection.update(0f, 0f)
        repeat(30) { projection.update(.5f, .5f) }
        projection.center()
        assertEquals(CardMotion(), projection.update(-.6f, .4f))
        val result = projection.update(-.5f, .3f)
        assertTrue(result.x > 0f)
        assertTrue(result.y < 0f)
    }

    @Test
    fun `a pose is bounded before it reaches the renderer`() {
        assertEquals(CardMotion(1f, -1f), CardMotion(3f, -2f).bounded())
        assertEquals(CardMotion(0f, 1f), CardMotion(Float.NaN, 8f).bounded())
    }

    @Test
    fun `centering a controller clears the pose it publishes`() {
        val controller = CardMotionController()
        val upright = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        val angle = (10 * PI / 180).toFloat()
        val tilted = floatArrayOf(cos(angle), 0f, sin(angle), sin(angle), 0f, -cos(angle), 0f, 1f, 0f)

        controller.updateSensor(upright)
        repeat(50) { controller.updateSensor(tilted) }

        assertTrue(controller.motion != CardMotion())
        controller.center()
        assertEquals(CardMotion(), controller.motion)
    }

    @Test
    fun `upright phones retain full sensitivity to pitch and yaw`() {
        val upright = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        val angle = (10 * PI / 180).toFloat()
        val c = cos(angle)
        val s = sin(angle)
        val tiltedHorizontally = floatArrayOf(c, 0f, s, s, 0f, -c, 0f, 1f, 0f)
        val tiltedVertically = floatArrayOf(1f, 0f, 0f, 0f, -s, -c, 0f, c, -s)
        fun project(rotation: FloatArray): CardMotion {
            val projection = CardMotionProjection()
            assertEquals(CardMotion(), projection.updateRotation(upright))
            var result = CardMotion()
            repeat(50) { result = projection.updateRotation(rotation) }
            return result
        }
        val horizontal = project(tiltedHorizontally)
        val vertical = project(tiltedVertically)
        assertEquals(.4515f, horizontal.x, .001f)
        assertEquals(0f, horizontal.y, .001f)
        assertEquals(0f, vertical.x, .001f)
        assertEquals(.4515f, vertical.y, .001f)
    }

    @Test
    fun `relative normals cross angular wraparound without jumping`() {
        fun yaw(degrees: Int): FloatArray {
            val angle = (degrees * PI / 180).toFloat()
            val c = cos(angle)
            val s = sin(angle)
            return floatArrayOf(c, 0f, s, 0f, 1f, 0f, -s, 0f, c)
        }
        val projection = CardMotionProjection()
        projection.updateRotation(yaw(179))
        var result = CardMotion()
        repeat(50) { result = projection.updateRotation(yaw(-179)) }
        assertEquals(.0907f, result.x, .001f)
        assertEquals(0f, result.y, .001f)
        assertEquals(result, projection.updateRotation(floatArrayOf(Float.NaN)))
    }

    @Test
    fun `recentering after screen rotation forgets the previous coordinate basis`() {
        val projection = CardMotionProjection()
        val first = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        val turned = floatArrayOf(0f, 0f, 1f, 0f, 1f, 0f, -1f, 0f, 0f)
        projection.updateRotation(first)
        repeat(30) { projection.updateRotation(turned) }
        projection.center()
        assertEquals(CardMotion(), projection.updateRotation(turned))
        assertEquals(CardMotion(), projection.updateRotation(turned))
    }
}
