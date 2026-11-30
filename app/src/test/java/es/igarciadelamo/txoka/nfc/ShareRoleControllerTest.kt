package es.igarciadelamo.txoka.nfc

import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import es.igarciadelamo.txoka.domain.profile.ShareRole
import es.igarciadelamo.txoka.testing.FakeProfileRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareRoleControllerTest {
    @Test
    fun `starts sending`() = runTest {
        val controller = controller()

        assertEquals(ShareRole.Send, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `switches the role`() = runTest {
        val controller = controller()

        controller.select(ShareRole.Receive)

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `arms a return after receiving`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)

        controller.onCardReceived()
        runCurrent()

        assertEquals(ShareRole.Send, controller.state.value.role)
        assertTrue(controller.state.value.returning)
    }

    @Test
    fun `does not arm a return while sending`() = runTest {
        val controller = controller()

        controller.onCardReceived()
        runCurrent()

        assertEquals(ShareRole.Send, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `does not arm a return without a card`() = runTest {
        val controller = controller(profile = null)
        controller.select(ShareRole.Receive)

        controller.onCardReceived()
        runCurrent()

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `offers only the active personal card after receiving`() = runTest {
        val profiles = FakeProfileRepository(CARD)
        val controller = ShareRoleController(profiles, backgroundScope)
        profiles.selectSlot(PersonalCardSlot.WORK)
        controller.select(ShareRole.Receive)

        controller.onCardReceived()
        runCurrent()

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)

        profiles.selectSlot(PersonalCardSlot.LEISURE)
        controller.onCardReceived()
        runCurrent()

        assertEquals(ShareRole.Send, controller.state.value.role)
        assertTrue(controller.state.value.returning)
    }

    @Test
    fun `does not arm a return after the user stops sending`() = runTest {
        val profiles = GatedProfileRepository(CARD)
        val controller = ShareRoleController(profiles, backgroundScope)
        controller.select(ShareRole.Receive)

        controller.onCardReceived()
        runCurrent()
        controller.select(ShareRole.Send)
        profiles.gate.complete(Unit)
        runCurrent()

        assertEquals(ShareRole.Send, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `expires the return window`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        advanceTimeBy(RETURN_WINDOW + 1)
        runCurrent()

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `counts the return window down every second`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        assertEquals(RETURN_WINDOW_SECONDS, controller.state.value.remainingSeconds)

        advanceTimeBy(1_001)
        runCurrent()

        assertEquals(RETURN_WINDOW_SECONDS - 1, controller.state.value.remainingSeconds)
        assertTrue(controller.state.value.returning)

        advanceTimeBy(9_000)
        runCurrent()

        assertEquals(RETURN_WINDOW_SECONDS - 10, controller.state.value.remainingSeconds)
    }

    @Test
    fun `the countdown stops with the window`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        advanceTimeBy(RETURN_WINDOW)
        runCurrent()

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)
        assertEquals(0, controller.state.value.remainingSeconds)
    }

    @Test
    fun `cancelling the return clears the countdown`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        controller.cancelReturn()

        assertFalse(controller.state.value.returning)
        assertEquals(0, controller.state.value.remainingSeconds)
    }

    @Test
    fun `cancelling the return goes back to receiving`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        controller.cancelReturn()

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `a card arriving while returning ends the offer`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        controller.onCardReceived()

        assertEquals(ShareRole.Receive, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    @Test
    fun `choosing a role during the window keeps it`() = runTest {
        val controller = controller()
        controller.select(ShareRole.Receive)
        controller.onCardReceived()
        runCurrent()

        controller.select(ShareRole.Send)
        advanceTimeBy(RETURN_WINDOW + 1)
        runCurrent()

        assertEquals(ShareRole.Send, controller.state.value.role)
        assertFalse(controller.state.value.returning)
    }

    private fun TestScope.controller(profile: Profile? = CARD) =
        ShareRoleController(FakeProfileRepository(profile), backgroundScope)

    /** Holds the profile read open so the role can change before the offer decides. */
    private class GatedProfileRepository(private val stored: Profile) :
        ProfileRepository by FakeProfileRepository(stored) {
        val gate = CompletableDeferred<Unit>()

        override val profile: Flow<Profile?> = flow {
            gate.await()
            emit(stored)
        }
    }

    private companion object {
        const val RETURN_WINDOW = 60_000L
        const val RETURN_WINDOW_SECONDS = 60
        val CARD = Profile(name = "Isidro", phone = "+34600123456")
    }
}
