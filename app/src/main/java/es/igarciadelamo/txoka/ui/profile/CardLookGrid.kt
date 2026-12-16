package es.igarciadelamo.txoka.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardEffect
import es.igarciadelamo.txoka.domain.profile.CardMosaic
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.ui.components.CardMotion
import es.igarciadelamo.txoka.ui.components.CardSurface
import es.igarciadelamo.txoka.ui.components.PHYSICAL_CARD_RATIO

/**
 * The card look is the background. Colours and lettering are the design, not a knob: the app
 * adapts the text to whatever the surface paints. Fields this stage cannot draw (mosaic, effect)
 * survive a change of look because cards from later versions must keep them.
 */
internal fun CardPalette.look(background: CardBackground): CardPalette {
    val current = appearance
    return copy(
        appearance = CardAppearance(
            background = background,
            mosaic = current?.mosaic ?: CardMosaic.NONE,
            effect = current?.effect ?: CardEffect.NONE,
        ),
    )
}

internal val CardBackground.label: Int
    get() = when (this) {
        CardBackground.GRADIENT -> R.string.appearance_gradient
        CardBackground.HOLOGRAM -> R.string.appearance_hologram
        CardBackground.STAINED_GLASS -> R.string.appearance_bg_stained_glass
        CardBackground.NACRE -> R.string.appearance_bg_nacre
        CardBackground.BRUSHED_METAL -> R.string.appearance_bg_brushed_metal
        CardBackground.FLAT -> R.string.appearance_flat
    }

@Composable
internal fun LookGrid(card: CardPalette, selected: CardBackground?, onSelect: (CardBackground) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CardBackground.entries.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { background ->
                    LookTile(
                        card = card,
                        background = background,
                        selected = selected == background,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelect(background) },
                    )
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LookTile(
    card: CardPalette,
    background: CardBackground,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(PHYSICAL_CARD_RATIO).clip(RoundedCornerShape(6.dp))) {
                CardSurface(
                    palette = card.look(background),
                    motion = CardMotion(.12f, -.08f),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                stringResource(background.label),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
            )
        }
    }
}

private const val COLUMNS = 3
