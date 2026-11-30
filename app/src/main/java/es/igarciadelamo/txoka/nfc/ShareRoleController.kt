package es.igarciadelamo.txoka.nfc

import es.igarciadelamo.txoka.di.ApplicationScope
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import es.igarciadelamo.txoka.domain.profile.ShareRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The role picked for this session, plus whether the phone is currently offering a return card and
 * how many seconds that offer has left.
 */
data class ShareRoleState(
    val role: ShareRole = ShareRole.Send,
    val returning: Boolean = false,
    val remainingSeconds: Int = 0,
)

/**
 * Keeps the share role in memory and drives the one-shot return offer.
 *
 * A tap only travels one way, so after receiving a card the phone offers its own for a short window.
 * Only a phone that was receiving and has a card arms the offer, and the offer is consumed by the
 * next card it gets, which is what stops two phones from bouncing cards forever.
 *
 * The window runs on the real clock: it keeps counting while the app is in the background, because
 * HCE can still answer the other phone there, and the countdown only reflects the time that is
 * actually left.
 */
@Singleton
class ShareRoleController @Inject constructor(
    private val profiles: ProfileRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(ShareRoleState())
    val state: StateFlow<ShareRoleState> = _state.asStateFlow()

    private var window: Job? = null

    fun select(role: ShareRole) {
        window?.cancel()
        window = null
        _state.value = ShareRoleState(role = role)
    }

    /** Called when a card has just been read from another phone. */
    fun onCardReceived() {
        val current = _state.value
        when {
            current.returning -> endReturn()
            current.role == ShareRole.Receive -> offerReturn()
        }
    }

    fun cancelReturn() = endReturn()

    /**
     * A phone without a card has nothing to offer back, and opening the window would stop reader
     * mode for a minute, so the stored profile decides whether the offer exists at all.
     */
    private fun offerReturn() {
        scope.launch {
            if (profiles.profile.first() == null) return@launch
            // The role may have changed while the profile was being read.
            if (_state.value.role != ShareRole.Receive) return@launch
            startReturn()
        }
    }

    private fun startReturn() {
        _state.value = ShareRoleState(
            role = ShareRole.Send,
            returning = true,
            remainingSeconds = RETURN_WINDOW_SECONDS,
        )
        window = scope.launch {
            repeat(RETURN_WINDOW_SECONDS) { elapsed ->
                delay(TICK_MS)
                val left = RETURN_WINDOW_SECONDS - elapsed - 1
                _state.update { if (it.returning) it.copy(remainingSeconds = left) else it }
            }
            if (_state.value.returning) {
                _state.value = ShareRoleState(role = ShareRole.Receive)
            }
            window = null
        }
    }

    private fun endReturn() {
        window?.cancel()
        window = null
        if (_state.value.returning) {
            _state.value = ShareRoleState(role = ShareRole.Receive)
        }
    }

    private companion object {
        /** Long enough to line the phones up again, short enough to not drift into a tap later. */
        const val RETURN_WINDOW_MS = 60_000L
        const val TICK_MS = 1_000L
        val RETURN_WINDOW_SECONDS = (RETURN_WINDOW_MS / TICK_MS).toInt()
    }
}
