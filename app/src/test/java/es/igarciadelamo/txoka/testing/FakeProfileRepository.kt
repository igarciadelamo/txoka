package es.igarciadelamo.txoka.testing

import es.igarciadelamo.txoka.domain.profile.ActivePersonalCard
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeProfileRepository(initial: Profile? = null) : ProfileRepository {
    private val profiles = mutableMapOf(PersonalCardSlot.LEISURE to initial)
    override val activeCard = MutableStateFlow(ActivePersonalCard(PersonalCardSlot.LEISURE, initial))

    var savedProfile: Profile? = null
        private set

    var deleted: Boolean = false
        private set

    override suspend fun selectSlot(slot: PersonalCardSlot) {
        activeCard.value = ActivePersonalCard(slot, profiles[slot])
    }

    override suspend fun save(profile: Profile, slot: PersonalCardSlot?) {
        savedProfile = profile
        profiles[slot ?: activeCard.value.slot] = profile
        selectSlot(activeCard.value.slot)
    }

    override suspend fun delete(slot: PersonalCardSlot?) {
        deleted = true
        profiles.remove(slot ?: activeCard.value.slot)
        selectSlot(activeCard.value.slot)
    }

    override suspend fun replaceIfUnchanged(slot: PersonalCardSlot, expected: Profile?, imported: Profile): Boolean {
        if (profiles[slot] != expected) return false
        save(imported, slot)
        return true
    }
}
