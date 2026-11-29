package es.igarciadelamo.txoka.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.ui.components.CardMotion
import es.igarciadelamo.txoka.ui.components.ContactCard

@Composable
internal fun LibraryCard(
    contact: ReceivedContact,
    modifier: Modifier = Modifier,
    motion: CardMotion = CardMotion(),
    paused: Boolean = true,
) {
    ContactCard(profile = contact.libraryProfile(), modifier = modifier, motion = motion, paused = paused)
}
