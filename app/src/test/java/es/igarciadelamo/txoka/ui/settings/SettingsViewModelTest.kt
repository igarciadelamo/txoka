package es.igarciadelamo.txoka.ui.settings

import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ShareSettings
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.domain.settings.ThemeMode
import es.igarciadelamo.txoka.domain.settings.ThemeRepository
import es.igarciadelamo.txoka.nfc.FakeTransport
import es.igarciadelamo.txoka.nfc.IncomingCards
import es.igarciadelamo.txoka.nfc.NfcStatus
import es.igarciadelamo.txoka.nfc.ShareRoleController
import es.igarciadelamo.txoka.testing.FakeNfcAvailability
import es.igarciadelamo.txoka.testing.FakeProfileRepository
import es.igarciadelamo.txoka.testing.FakeReceivedContactRepository
import es.igarciadelamo.txoka.testing.FakeShareSettingsRepository
import es.igarciadelamo.txoka.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    private val themes = object : ThemeRepository {
        override val mode = MutableStateFlow(ThemeMode.SYSTEM)

        override suspend fun setMode(mode: ThemeMode) {
            this.mode.value = mode
        }
    }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `theme works without a profile or nfc`() = runTest {
        themes.setMode(ThemeMode.DARK)
        val profile = FakeProfileRepository(null)
        val viewModel = SettingsViewModel(
            profileRepository = profile,
            themeRepository = themes,
            settingsRepository = FakeShareSettingsRepository(),
            receivedRepository = FakeReceivedContactRepository(),
            nfcAvailability = FakeNfcAvailability(NfcStatus.Unavailable),
            fakeTransport = FakeTransport(IncomingCards(), ShareRoleController(profile, backgroundScope)),
        )
        advanceUntilIdle()
        assertEquals(ThemeMode.DARK, viewModel.state.value.themeMode)

        viewModel.onThemeModeChanged(ThemeMode.LIGHT)
        advanceUntilIdle()
        assertEquals(ThemeMode.LIGHT, themes.mode.value)
        assertEquals(ThemeMode.LIGHT, viewModel.state.value.themeMode)
    }

    @Test
    fun `reports whether the user already has a card`() = runTest {
        val viewModel = SettingsViewModel(
            profileRepository = FakeProfileRepository(Profile(name = "Isidro")),
            themeRepository = themes,
            settingsRepository = FakeShareSettingsRepository(),
            receivedRepository = FakeReceivedContactRepository(),
            nfcAvailability = FakeNfcAvailability(),
            fakeTransport = FakeTransport(
                IncomingCards(),
                ShareRoleController(FakeProfileRepository(), backgroundScope),
            ),
        )
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasProfile)
    }

    @Test
    fun `shows sharing only with a card and usable nfc`() {
        assertFalse(SettingsUiState(nfc = NfcStatus.Enabled).showSharing)
        assertTrue(SettingsUiState(hasProfile = true, nfc = NfcStatus.Enabled).showSharing)
        assertTrue(SettingsUiState(hasProfile = true, nfc = NfcStatus.Disabled).showSharing)
        assertFalse(SettingsUiState(hasProfile = true, nfc = NfcStatus.Unavailable).showSharing)
    }

    @Test
    fun `reflects the stored unlock setting`() = runTest {
        val viewModel = SettingsViewModel(
            profileRepository = FakeProfileRepository(null),
            themeRepository = themes,
            settingsRepository = FakeShareSettingsRepository(
                ShareSettings(requireDeviceUnlock = true),
            ),
            receivedRepository = FakeReceivedContactRepository(),
            nfcAvailability = FakeNfcAvailability(),
            fakeTransport = FakeTransport(
                IncomingCards(),
                ShareRoleController(FakeProfileRepository(), backgroundScope),
            ),
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.hasProfile)
        assertTrue(state.requireUnlock)
    }

    @Test
    fun `persists the toggles`() = runTest {
        val viewModel = SettingsViewModel(
            profileRepository = FakeProfileRepository(null),
            themeRepository = themes,
            settingsRepository = FakeShareSettingsRepository(),
            receivedRepository = FakeReceivedContactRepository(),
            nfcAvailability = FakeNfcAvailability(),
            fakeTransport = FakeTransport(
                IncomingCards(),
                ShareRoleController(FakeProfileRepository(), backgroundScope),
            ),
        )
        advanceUntilIdle()

        viewModel.onRequireUnlockChanged(true)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.requireUnlock)
    }

    @Test
    fun `refreshes the nfc status`() = runTest {
        val availability = FakeNfcAvailability(NfcStatus.Enabled)
        val viewModel = SettingsViewModel(
            profileRepository = FakeProfileRepository(null),
            themeRepository = themes,
            settingsRepository = FakeShareSettingsRepository(),
            receivedRepository = FakeReceivedContactRepository(),
            nfcAvailability = availability,
            fakeTransport = FakeTransport(
                IncomingCards(),
                ShareRoleController(FakeProfileRepository(), backgroundScope),
            ),
        )
        advanceUntilIdle()

        availability.status = NfcStatus.Unavailable
        viewModel.refreshNfcStatus()

        assertEquals(NfcStatus.Unavailable, viewModel.state.value.nfc)
    }

    @Test
    fun `counts the received contacts`() = runTest {
        val viewModel = SettingsViewModel(
            profileRepository = FakeProfileRepository(Profile(name = "Isidro")),
            themeRepository = themes,
            settingsRepository = FakeShareSettingsRepository(),
            receivedRepository = FakeReceivedContactRepository(
                listOf(ReceivedContact(id = 1, name = "Marta"), ReceivedContact(id = 2, name = "Luis")),
            ),
            nfcAvailability = FakeNfcAvailability(),
            fakeTransport = FakeTransport(
                IncomingCards(),
                ShareRoleController(FakeProfileRepository(), backgroundScope),
            ),
        )
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.receivedCount)
    }
}
