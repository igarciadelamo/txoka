package es.igarciadelamo.txoka.ui.library

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import es.igarciadelamo.txoka.domain.received.ReceivedContact

@Composable
internal fun rememberLibraryPagerState(contacts: List<ReceivedContact>, centeredId: Long?): PagerState {
    val ids = contacts.map(ReceivedContact::id)
    // Keep an old pager's count consistent with its item callbacks until it leaves composition.
    return key(ids) {
        rememberPagerState(
            initialPage = ids.indexOfFirst { it == centeredId }.coerceAtLeast(0),
            pageCount = { ids.size },
        )
    }
}
