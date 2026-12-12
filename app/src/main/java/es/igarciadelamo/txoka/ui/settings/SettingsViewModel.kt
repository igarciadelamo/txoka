package es.igarciadelamo.txoka.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import es.igarciadelamo.txoka.domain.profile.ShareSettingsRepository
import es.igarciadelamo.txoka.domain.received.ReceivedContactRepository
import es.igarciadelamo.txoka.domain.settings.ThemeMode
import es.igarciadelamo.txoka.domain.settings.ThemeRepository
import es.igarciadelamo.txoka.nfc.FakeTransport
import es.igarciadelamo.txoka.nfc.NfcAvailability
import es.igarciadelamo.txoka.nfc.NfcStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hasProfile: Boolean = false,
    val requireUnlock: Boolean = false,
    val nfc: NfcStatus = NfcStatus.Enabled,
    val receivedCount: Int = 0,
    val isLoading: Boolean = true,
) {
    /** There is nothing to protect without a card, and nothing to configure without NFC. */
    val showSharing: Boolean
        get() = hasProfile && nfc != NfcStatus.Unavailable
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    profileRepository: ProfileRepository,
    private val settingsRepository: ShareSettingsRepository,
    private val themeRepository: ThemeRepository,
    receivedRepository: ReceivedContactRepository,
    private val nfcAvailability: NfcAvailability,
    private val fakeTransport: FakeTransport,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState(nfc = nfcAvailability.status()))
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                profileRepository.profile,
                settingsRepository.settings,
                receivedRepository.contacts,
                themeRepository.mode,
            ) { profile, settings, contacts, theme ->
                SettingsUiState(
                    themeMode = theme,
                    hasProfile = profile != null,
                    requireUnlock = settings.requireDeviceUnlock,
                    nfc = nfcAvailability.status(),
                    receivedCount = contacts.size,
                    isLoading = false,
                )
            }.collect { state -> _state.value = state }
        }
    }

    fun refreshNfcStatus() {
        _state.update { it.copy(nfc = nfcAvailability.status()) }
    }

    fun onRequireUnlockChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRequireDeviceUnlock(enabled) }
    }

    fun onThemeModeChanged(mode: ThemeMode) {
        viewModelScope.launch { themeRepository.setMode(mode) }
    }

    /** Pushes a demo card through the same confirmation flow as a real tag. */
    fun onSimulateIncomingCard() {
        fakeTransport.emitDemoCard()
    }

    /** Queues two cards from different senders to exercise the confirmation queue. */
    fun onSimulateIncomingCards() {
        fakeTransport.emitDemoCards()
    }
}
