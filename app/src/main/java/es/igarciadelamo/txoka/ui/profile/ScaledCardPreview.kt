package es.igarciadelamo.txoka.ui.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.ui.components.CardMotion
import es.igarciadelamo.txoka.ui.components.ContactCard
import es.igarciadelamo.txoka.ui.components.PHYSICAL_CARD_RATIO

@Composable
internal fun ScaledCardPreview(
    profile: Profile,
    motion: CardMotion,
    maxHeight: Dp,
    onSurfaceLuminance: ((Float) -> Unit)? = null,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        ContactCard(
            profile = profile,
            modifier = Modifier.widthIn(max = maxHeight * PHYSICAL_CARD_RATIO),
            motion = motion,
            onSurfaceLuminance = onSurfaceLuminance,
        )
    }
}
