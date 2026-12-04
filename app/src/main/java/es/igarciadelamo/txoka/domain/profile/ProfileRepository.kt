package es.igarciadelamo.txoka.domain.profile

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class PersonalCardSlot { LEISURE, WORK }

data class ActivePersonalCard(val slot: PersonalCardSlot, val profile: Profile?)

interface ProfileRepository {
    /** The selected slot and the card it currently contains, read together. */
    val activeCard: Flow<ActivePersonalCard>

    val profile: Flow<Profile?>
        get() = activeCard.map { it.profile }.distinctUntilChanged()

    suspend fun selectSlot(slot: PersonalCardSlot)

    /** A caller editing an open card supplies the slot it opened. */
    suspend fun save(profile: Profile, slot: PersonalCardSlot? = null)

    suspend fun delete(slot: PersonalCardSlot? = null)

    /** Replaces the card that was shown at import confirmation, even when that slot was empty. */
    suspend fun replaceIfUnchanged(slot: PersonalCardSlot, expected: Profile?, imported: Profile): Boolean
}
