package es.igarciadelamo.txoka.ui.share

import es.igarciadelamo.txoka.domain.profile.ActivePersonalCard
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ShareRole
import es.igarciadelamo.txoka.domain.profile.ShareSettings
import es.igarciadelamo.txoka.nfc.NfcStatus
import es.igarciadelamo.txoka.nfc.ShareRoleController
import es.igarciadelamo.txoka.testing.FakeNfcAvailability
import es.igarciadelamo.txoka.testing.FakeProfileRepository
import es.igarciadelamo.txoka.testing.FakeShareSettingsRepository
import es.igarciadelamo.txoka.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShareViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `the hub switches slots and an import still targets the card that opened the picker`() = runTest {
        val leisure = Profile(name = "Luna", email = "luna@example.com")
        val work = Profile(name = "Luna Studio", email = "studio@example.com")
        val repository = FakeProfileRepository(leisure)
        val viewModel = ShareViewModel(
            repository,
            FakeShareSettingsRepository(),
            ShareRoleController(repository, backgroundScope),
            FakeNfcAvailability(),
        )
        viewModel.selectSlot(PersonalCardSlot.WORK)
        advanceUntilIdle()
        assertEquals(ActivePersonalCard(PersonalCardSlot.WORK, null), viewModel.state.value.activeCard)
        assertEquals(ShareRole.Receive, viewModel.state.value.role.role)

        viewModel.selectSlot(PersonalCardSlot.LEISURE)
        advanceUntilIdle()
        assertTrue(viewModel.importCard(PersonalCardSlot.WORK, expected = null, imported = work))
        assertFalse(viewModel.importCard(PersonalCardSlot.WORK, expected = null, imported = leisure))
        advanceUntilIdle()
        assertEquals(ActivePersonalCard(PersonalCardSlot.LEISURE, leisure), viewModel.state.value.activeCard)
        viewModel.selectSlot(PersonalCardSlot.WORK)
        advanceUntilIdle()
        assertEquals(ActivePersonalCard(PersonalCardSlot.WORK, work), viewModel.state.value.activeCard)
        assertEquals(ShareRole.Send, viewModel.state.value.role.role)
    }

    @Test
    fun `reflects the stored settings`() = runTest {
        val repository = FakeShareSettingsRepository(ShareSettings(requireDeviceUnlock = true))
        val viewModel = ShareViewModel(
            FakeProfileRepository(),
            repository,
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        assertTrue(viewModel.state.value.requireUnlock)
    }

    @Test
    fun `starts on the send role when there is a card`() = runTest {
        val viewModel = ShareViewModel(
            FakeProfileRepository(Profile(name = "Isidro", phone = "+34600123456")),
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        assertEquals(ShareRole.Send, viewModel.state.value.role.role)
        assertFalse(viewModel.state.value.role.returning)
    }

    @Test
    fun `listens while there is no card`() = runTest {
        val viewModel = ShareViewModel(
            FakeProfileRepository(),
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        assertEquals(ShareRole.Receive, viewModel.state.value.role.role)
    }

    @Test
    fun `goes back to sending once a card is created`() = runTest {
        val repository = FakeProfileRepository()
        val viewModel = ShareViewModel(
            repository,
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()
        assertEquals(ShareRole.Receive, viewModel.state.value.role.role)

        repository.save(Profile(name = "Isidro", phone = "+34600123456"))
        advanceUntilIdle()

        assertEquals(ShareRole.Send, viewModel.state.value.role.role)
    }

    @Test
    fun `selects the role`() = runTest {
        val roles = ShareRoleController(FakeProfileRepository(), backgroundScope)
        val viewModel = ShareViewModel(
            FakeProfileRepository(),
            FakeShareSettingsRepository(),
            roles,
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        viewModel.onRoleSelected(ShareRole.Receive)
        advanceUntilIdle()

        assertEquals(ShareRole.Receive, viewModel.state.value.role.role)
    }

    @Test
    fun `cancels the return offer`() = runTest {
        val repository = FakeProfileRepository(Profile(name = "Isidro", phone = "+34600123456"))
        val roles = ShareRoleController(repository, backgroundScope)
        val viewModel = ShareViewModel(
            repository,
            FakeShareSettingsRepository(),
            roles,
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        viewModel.onRoleSelected(ShareRole.Receive)
        roles.onCardReceived()
        runCurrent()
        assertTrue(viewModel.state.value.role.returning)

        viewModel.onCancelReturn()
        runCurrent()

        assertEquals(ShareRole.Receive, viewModel.state.value.role.role)
        assertFalse(viewModel.state.value.role.returning)
    }

    @Test
    fun `enters receive mode when the library asks`() = runTest {
        val viewModel = ShareViewModel(
            FakeProfileRepository(Profile(name = "Isidro", phone = "+34600123456")),
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()
        assertEquals(ShareRole.Send, viewModel.state.value.role.role)

        viewModel.onReceiveRequested()
        advanceUntilIdle()

        assertEquals(ShareRole.Receive, viewModel.state.value.role.role)
    }

    @Test
    fun `follows the adapter while the hub is open`() = runTest {
        val availability = FakeNfcAvailability(NfcStatus.Enabled)
        val viewModel = ShareViewModel(
            FakeProfileRepository(),
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            availability,
        )
        advanceUntilIdle()

        availability.status = NfcStatus.Disabled
        advanceUntilIdle()

        assertEquals(NfcStatus.Disabled, viewModel.state.value.nfc)
    }

    @Test
    fun `refreshes the nfc status on demand`() = runTest {
        val availability = FakeNfcAvailability(NfcStatus.Enabled)
        val viewModel = ShareViewModel(
            FakeProfileRepository(),
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            availability,
        )
        advanceUntilIdle()
        assertEquals(NfcStatus.Enabled, viewModel.state.value.nfc)

        availability.status = NfcStatus.Disabled
        viewModel.refreshNfcStatus()

        assertEquals(NfcStatus.Disabled, viewModel.state.value.nfc)
    }

    @Test
    fun `flags a stored card that no longer fits in the tag`() = runTest {
        val repository = FakeProfileRepository(
            Profile(
                name = "😀".repeat(64),
                phone = "+34600123456",
                email = "a".repeat(115) + "@b.cd",
                linkedin = "a".repeat(60),
                instagram = "b".repeat(60),
            ),
        )
        val viewModel = ShareViewModel(
            repository,
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        assertTrue(viewModel.state.value.cardTooLarge)
    }

    @Test
    fun `does not flag a card that fits`() = runTest {
        val repository = FakeProfileRepository(
            Profile(name = "Isidro", phone = "+34600123456", email = "isidro@example.com"),
        )
        val viewModel = ShareViewModel(
            repository,
            FakeShareSettingsRepository(),
            ShareRoleController(FakeProfileRepository(), backgroundScope),
            FakeNfcAvailability(),
        )
        advanceUntilIdle()

        assertFalse(viewModel.state.value.cardTooLarge)
    }
}
