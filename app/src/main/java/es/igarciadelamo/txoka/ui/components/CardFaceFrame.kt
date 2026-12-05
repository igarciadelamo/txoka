package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

internal const val PHYSICAL_CARD_RATIO = 85.6f / 53.98f
private const val DESIGN_WIDTH = 400f

/** The card design uses one coordinate system at every size. Controls outside it use device density. */
@Composable
internal fun CardFaceFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(PHYSICAL_CARD_RATIO), propagateMinConstraints = true) {
            val widthPx = constraints.maxWidth
            if (widthPx > 0) {
                val density = remember(widthPx) { Density(widthPx / DESIGN_WIDTH, fontScale = 1f) }
                CompositionLocalProvider(LocalDensity provides density, content = content)
            }
        }
    }
}
