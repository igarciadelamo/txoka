package es.igarciadelamo.txoka.ui.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.igarciadelamo.txoka.domain.profile.ActivePersonalCard
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import es.igarciadelamo.txoka.domain.profile.ShareRole
import es.igarciadelamo.txoka.domain.profile.ShareSettingsRepository
import es.igarciadelamo.txoka.domain.protocol.fitsInTag
import es.igarciadelamo.txoka.domain.protocol.toVCardPayload
import es.igarciadelamo.txoka.nfc.NfcAvailability
import es.igarciadelamo.txoka.nfc.NfcStatus
import es.igarciadelamo.txoka.nfc.ShareRoleController
import es.igarciadelamo.txoka.nfc.ShareRoleState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

data class ShareUiState(
    val activeCard: ActivePersonalCard? = null,
    val role: ShareRoleState = ShareRoleState(),
    val requireUnlock: Boolean = false,
    val nfc: NfcStatus = NfcStatus.Enabled,
) {
    val profile: Profile? get() = activeCard?.profile

    /**
     * A stored card above the tag limit is published as nothing, so the module explains it instead
     * of waiting for a tap that will never send.
     */
    val cardTooLarge: Boolean
        get() = profile?.toVCardPayload()?.fitsInTag() == false
}

@HiltViewModel
class ShareViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val settingsRepository: ShareSettingsRepository,
    private val roles: ShareRoleController,
    private val nfcAvailability: NfcAvailability,
) : ViewModel() {
    private val _state = MutableStateFlow(ShareUiState(nfc = nfcAvailability.status()))
    val state: StateFlow<ShareUiState> = _state.asStateFlow()
    private val _slotErrors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val slotErrors = _slotErrors.asSharedFlow()

    init {
        viewModelScope.launch {
            nfcAvailability.stateChanges().collect { status -> _state.update { it.copy(nfc = status) } }
        }
        viewModelScope.launch {
            combine(
                profileRepository.activeCard,
                settingsRepository.settings,
                roles.state,
            ) { card, settings, role -> Triple(card, settings.requireDeviceUnlock, role) }
                .collect { (card, requireUnlock, role) ->
                    _state.update { it.copy(activeCard = card, requireUnlock = requireUnlock, role = role) }
                }
        }
        // Without a card there is nothing to send, so the hub listens until one is created.
        viewModelScope.launch {
            profileRepository.profile
                .map { it != null }
                .distinctUntilChanged()
                .collect { hasCard -> roles.select(if (hasCard) ShareRole.Send else ShareRole.Receive) }
        }
    }

    fun refreshNfcStatus() {
        _state.update { it.copy(nfc = nfcAvailability.status()) }
    }

    fun selectSlot(slot: PersonalCardSlot) {
        viewModelScope.launch {
            try {
                profileRepository.selectSlot(slot)
            } catch (_: IOException) {
                _slotErrors.emit(Unit)
            }
        }
    }

    suspend fun importCard(slot: PersonalCardSlot, expected: Profile?, imported: Profile): Boolean =
        profileRepository.replaceIfUnchanged(slot, expected, imported)

    fun onRoleSelected(role: ShareRole) {
        roles.select(role)
    }

    /** The library sent the user back asking to receive, so the hub takes over. */
    fun onReceiveRequested() = roles.select(ShareRole.Receive)

    fun onCancelReturn() {
        roles.cancelReturn()
    }
}
