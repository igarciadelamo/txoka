package es.igarciadelamo.txoka.data.profile

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import es.igarciadelamo.txoka.domain.profile.ActivePersonalCard
import es.igarciadelamo.txoka.domain.profile.CardAppearanceCodec
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import es.igarciadelamo.txoka.domain.profile.RgbColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreProfileRepository(private val dataStore: DataStore<Preferences>) : ProfileRepository {
    override val activeCard: Flow<ActivePersonalCard> = dataStore.data.map { preferences ->
        val slot = preferences.selectedSlot()
        ActivePersonalCard(slot, preferences.readProfile(keysFor(slot)))
    }.distinctUntilChanged()

    override suspend fun selectSlot(slot: PersonalCardSlot) {
        dataStore.edit { preferences ->
            when (slot) {
                PersonalCardSlot.WORK -> preferences[selectedSlotKey] = WORK_TOKEN
                PersonalCardSlot.LEISURE -> preferences.remove(selectedSlotKey)
            }
        }
    }

    override suspend fun save(profile: Profile, slot: PersonalCardSlot?) {
        dataStore.edit { preferences ->
            preferences.writeProfile(keysFor(slot ?: preferences.selectedSlot()), profile)
        }
    }

    override suspend fun delete(slot: PersonalCardSlot?) {
        dataStore.edit { preferences ->
            val keys = keysFor(slot ?: preferences.selectedSlot())
            keys.all.forEach { preferences.remove(it) }
        }
    }

    override suspend fun replaceIfUnchanged(slot: PersonalCardSlot, expected: Profile?, imported: Profile): Boolean {
        val keys = keysFor(slot)
        var replaced = false
        dataStore.edit { preferences ->
            if (preferences.readProfile(keys) == expected) {
                preferences.writeProfile(keys, imported)
                replaced = true
            }
        }
        return replaced
    }

    private fun Preferences.selectedSlot(): PersonalCardSlot =
        if (this[selectedSlotKey] == WORK_TOKEN) PersonalCardSlot.WORK else PersonalCardSlot.LEISURE

    private fun Preferences.readProfile(keys: CardKeys): Profile? {
        val name = this[keys.name]?.takeIf(String::isNotBlank) ?: return null
        return Profile(
            name = name,
            phone = this[keys.phone]?.takeIf(String::isNotBlank),
            email = this[keys.email]?.takeIf(String::isNotBlank),
            linkedin = this[keys.linkedin]?.takeIf(String::isNotBlank),
            instagram = this[keys.instagram]?.takeIf(String::isNotBlank),
            card = CardPalette(
                accent = RgbColor.parse(this[keys.accent].orEmpty()) ?: CardPalette.Default.accent,
                accent2 = RgbColor.parse(this[keys.accent2].orEmpty()) ?: CardPalette.Default.accent2,
                appearance = this[keys.appearance]?.let(CardAppearanceCodec::decode),
            ),
        )
    }

    private fun MutablePreferences.writeProfile(keys: CardKeys, profile: Profile) {
        this[keys.name] = profile.name
        this[keys.phone] = profile.phone.orEmpty()
        this[keys.email] = profile.email.orEmpty()
        this[keys.linkedin] = profile.linkedin.orEmpty()
        this[keys.instagram] = profile.instagram.orEmpty()
        this[keys.accent] = profile.card.accent.hex
        this[keys.accent2] = profile.card.accent2.hex
        profile.card.appearance?.let { this[keys.appearance] = CardAppearanceCodec.encode(it) }
            ?: remove(keys.appearance)
    }

    private class CardKeys(prefix: String) {
        val name = stringPreferencesKey("$prefix.name")
        val phone = stringPreferencesKey("$prefix.phone")
        val email = stringPreferencesKey("$prefix.email")
        val linkedin = stringPreferencesKey("$prefix.linkedin")
        val instagram = stringPreferencesKey("$prefix.instagram")
        val accent = stringPreferencesKey("$prefix.card.accent")
        val accent2 = stringPreferencesKey("$prefix.card.accent2")
        val appearance = stringPreferencesKey("$prefix.card.appearance")
        val all = listOf(name, phone, email, linkedin, instagram, accent, accent2, appearance)
    }

    private companion object {
        // Existing installations already store their personal card under the leisure prefix.
        val leisureKeys = CardKeys("profile")
        val workKeys = CardKeys("workProfile")
        val selectedSlotKey = stringPreferencesKey("personalCard.selectedSlot")
        const val WORK_TOKEN = "work"

        fun keysFor(slot: PersonalCardSlot): CardKeys = when (slot) {
            PersonalCardSlot.LEISURE -> leisureKeys
            PersonalCardSlot.WORK -> workKeys
        }
    }
}
