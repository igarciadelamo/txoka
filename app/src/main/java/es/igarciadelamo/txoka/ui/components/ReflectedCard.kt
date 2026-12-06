package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private const val REFLECTION_HEIGHT = .15f
private const val FLOOR_GAP = .008f
private const val REFLECTION_SCALE = .72f
private const val STAGE_HEIGHT = 1f + 2f * (FLOOR_GAP + REFLECTION_HEIGHT)
private const val FLOOR_SHADOW_ALPHA = .92f
internal const val REFLECTED_CARD_RATIO = PHYSICAL_CARD_RATIO / STAGE_HEIGHT

internal fun Modifier.cardFloorBackground(left: Color, right: Color = left): Modifier = background(
    Brush.horizontalGradient(
        listOf(left, right).map { Color.Black.copy(alpha = FLOOR_SHADOW_ALPHA).compositeOver(it) },
    ),
)

/** The category colours darken into a tinted floor at the foot of the centred card. */
@Suppress("MagicNumber")
internal fun Modifier.cardStageBackground(
    topLeft: Color,
    topRight: Color = topLeft,
    cardWidthFraction: Float = 1f,
): Modifier = clipToBounds().drawWithCache {
    val width = minOf(size.width * cardWidthFraction, size.height * REFLECTED_CARD_RATIO)
    val faceHeight = width / PHYSICAL_CARD_RATIO
    val baseline = (size.height + faceHeight) / 2f
    val tint = Brush.horizontalGradient(listOf(topLeft, topRight))
    val shadows = Brush.verticalGradient(
        0f to Color.Transparent,
        .42f to Color.Black.copy(alpha = .18f),
        .77f to Color.Black.copy(alpha = .78f),
        1f to Color.Black.copy(alpha = FLOOR_SHADOW_ALPHA),
        endY = baseline.coerceAtLeast(1f),
    )
    onDrawBehind {
        drawRect(tint)
        drawRect(shadows)
    }
}

/** Replays the card's pixels on the floor without creating a second composable or sensor listener. */
@Composable
internal fun ReflectedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.aspectRatio(REFLECTED_CARD_RATIO), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(PHYSICAL_CARD_RATIO).drawFloorReflection(),
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

@Suppress("MagicNumber")
private fun Modifier.drawFloorReflection(): Modifier = drawWithCache {
    val width = size.width.roundToInt()
    val faceHeight = size.height.roundToInt()
    val floorStart = faceHeight * (1f + FLOOR_GAP)
    val mirrorHeight = (faceHeight * REFLECTION_HEIGHT).roundToInt().coerceAtLeast(0)
    val card = obtainGraphicsLayer()
    val mirror = obtainGraphicsLayer().apply { compositingStrategy = CompositingStrategy.Offscreen }
    val fade = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .48f),
        .45f to Color.White.copy(alpha = .22f),
        1f to Color.Transparent,
        endY = mirrorHeight.toFloat().coerceAtLeast(1f),
    )
    onDrawWithContent {
        if (width > 0 && faceHeight > 0) {
            card.record(size = IntSize(width, faceHeight)) { this@onDrawWithContent.drawContent() }
            drawLayer(card)
            if (mirrorHeight > 0) {
                mirror.record(size = IntSize(width, mirrorHeight)) {
                    scale(1f, -REFLECTION_SCALE, pivot = Offset.Zero) {
                        translate(top = -faceHeight.toFloat()) { drawLayer(card) }
                    }
                    drawRect(fade, blendMode = BlendMode.DstIn)
                }
                translate(top = floorStart) { drawLayer(mirror) }
            }
        }
    }
}
