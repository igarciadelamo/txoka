package es.igarciadelamo.txoka.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.PhoneCountries
import es.igarciadelamo.txoka.domain.profile.PhoneCountry
import es.igarciadelamo.txoka.domain.profile.PhoneNumbers
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileLimits
import es.igarciadelamo.txoka.domain.profile.ProfileRepository
import es.igarciadelamo.txoka.domain.profile.SimRegionSource
import es.igarciadelamo.txoka.domain.profile.SocialHandle
import es.igarciadelamo.txoka.domain.profile.SocialNetwork
import es.igarciadelamo.txoka.domain.protocol.NdefMessage
import es.igarciadelamo.txoka.domain.protocol.QrVCardCodec
import es.igarciadelamo.txoka.domain.protocol.VCardSerializer
import es.igarciadelamo.txoka.domain.protocol.toVCardPayload
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class ProfileEditorUiState(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val linkedin: String = "",
    val instagram: String = "",
    val country: PhoneCountry = PhoneCountries.byIsoOrFallback(PhoneCountries.FALLBACK_REGION),
    val card: CardPalette = CardPalette.Default,
    val nameError: Boolean = false,
    val phoneError: Boolean = false,
    val emailError: Boolean = false,
    val linkedinError: Boolean = false,
    val instagramError: Boolean = false,
    val contactError: Boolean = false,
    val isEditing: Boolean = false,
    val slot: PersonalCardSlot? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
) {
    /** True as soon as any of the four detail fields carries text. */
    val hasContact: Boolean
        get() = phone.isNotBlank() || email.isNotBlank() || linkedin.isNotBlank() || instagram.isNotBlank()

    val ndefByteSize: Int
        get() = NdefMessage.encodedSize(VCardSerializer.encode(toPreview().toVCardPayload()))

    val ndefFits: Boolean
        get() = ndefByteSize <= NdefMessage.MAX_MESSAGE_BYTES

    val qrByteSize: Int
        get() = QrVCardCodec.byteSize(toPreview())

    val qrFits: Boolean
        get() = qrByteSize <= QrVCardCodec.MAX_QR_VCARD_BYTES

    /** QR-only cards may be saved; HCE keeps publishing nothing above its separate NFC limit. */
    val cardTooLarge: Boolean
        get() = !qrFits

    val canSave: Boolean
        get() = name.isNotBlank() && hasContact && !cardTooLarge

    fun toPreview(): Profile = Profile(
        name = name.trim(),
        phone = phone.trim().ifEmpty { null }?.let { PhoneNumbers.toE164(it, country.iso) ?: it },
        email = email.trim().ifEmpty { null },
        linkedin = SocialHandle.normalize(linkedin, SocialNetwork.LinkedIn),
        instagram = SocialHandle.normalize(instagram, SocialNetwork.Instagram),
        card = card,
    )
}

@HiltViewModel
class ProfileEditorViewModel @Inject constructor(
    private val repository: ProfileRepository,
    regionSource: SimRegionSource,
) : ViewModel() {
    private val deviceCountry: PhoneCountry = PhoneCountries.byIsoOrFallback(
        PhoneCountries.resolveRegion(
            simRegion = regionSource.simRegion(),
            networkRegion = regionSource.networkRegion(),
            localeRegion = Locale.getDefault().country,
        ),
    )

    private val _uiState = MutableStateFlow(ProfileEditorUiState(country = deviceCountry))
    val uiState: StateFlow<ProfileEditorUiState> = _uiState.asStateFlow()

    private val editingSlot = viewModelScope.async {
        val opening = repository.activeCard.first()
        _uiState.update { current ->
            (opening.profile?.let { current.withProfile(it) } ?: current).copy(slot = opening.slot)
        }
        opening.slot
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(name = ProfileLimits.limit(value, ProfileLimits.NAME), nameError = false)
        }
    }

    fun onPhoneChange(value: String) {
        _uiState.update {
            it.copy(
                phone = ProfileLimits.limit(value, ProfileLimits.PHONE),
                phoneError = false,
                contactError = false,
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = ProfileLimits.limit(value, ProfileLimits.EMAIL),
                emailError = false,
                contactError = false,
            )
        }
    }

    fun onLinkedInChange(value: String) {
        _uiState.update {
            it.copy(
                linkedin = ProfileLimits.limit(value, ProfileLimits.HANDLE),
                linkedinError = false,
                contactError = false,
            )
        }
    }

    fun onInstagramChange(value: String) {
        _uiState.update {
            it.copy(
                instagram = ProfileLimits.limit(value, ProfileLimits.HANDLE),
                instagramError = false,
                contactError = false,
            )
        }
    }

    fun onCountrySelected(country: PhoneCountry) {
        _uiState.update { it.copy(country = country, phoneError = false) }
    }

    fun onPresetSelected(palette: CardPalette) {
        _uiState.update { it.copy(card = palette.copy(appearance = it.card.appearance)) }
    }

    fun onCustomColourSelected(palette: CardPalette) {
        _uiState.update { it.copy(card = palette.copy(appearance = it.card.appearance)) }
    }

    fun onCardChange(palette: CardPalette) {
        _uiState.update { it.copy(card = palette) }
    }

    fun save() {
        val state = _uiState.value
        if (state.cardTooLarge) return

        val name = state.name.trim()
        val email = state.email.trim()
        val rawPhone = state.phone.trim()
        val phone = if (rawPhone.isEmpty()) null else PhoneNumbers.toE164(rawPhone, state.country.iso)

        val nameError = name.isEmpty()
        val phoneError = rawPhone.isNotEmpty() && phone == null
        val emailError = email.isNotEmpty() && !ProfileLimits.isValidEmail(email)
        val linkedin = SocialHandle.normalize(state.linkedin, SocialNetwork.LinkedIn)
        val instagram = SocialHandle.normalize(state.instagram, SocialNetwork.Instagram)
        val linkedinError = state.linkedin.isNotBlank() && linkedin == null
        val instagramError = state.instagram.isNotBlank() && instagram == null
        // The button already blocks a blank card; this keeps the rule true outside the UI.
        val contactError = !state.hasContact

        val errors = listOf(nameError, phoneError, emailError, linkedinError, instagramError, contactError)
        if (errors.any { it }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    phoneError = phoneError,
                    emailError = emailError,
                    linkedinError = linkedinError,
                    instagramError = instagramError,
                    contactError = contactError,
                )
            }
            return
        }

        val profile = Profile(
            name = name,
            phone = phone,
            email = email.ifEmpty { null },
            linkedin = linkedin,
            instagram = instagram,
            card = state.card,
        )

        if (!QrVCardCodec.fits(profile)) return

        viewModelScope.launch {
            repository.save(profile, editingSlot.await())
            _uiState.update {
                it.copy(
                    phone = phone.orEmpty(),
                    linkedin = linkedin.orEmpty(),
                    instagram = instagram.orEmpty(),
                    isEditing = true,
                    saved = true,
                )
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            repository.delete(editingSlot.await())
            _uiState.update { it.copy(deleted = true) }
        }
    }

    private fun ProfileEditorUiState.withProfile(profile: Profile): ProfileEditorUiState = copy(
        name = profile.name,
        phone = profile.phone.orEmpty(),
        email = profile.email.orEmpty(),
        linkedin = profile.linkedin.orEmpty(),
        instagram = profile.instagram.orEmpty(),
        country = profile.phone?.let { PhoneCountries.countryOf(it, country) } ?: country,
        card = profile.card,
        isEditing = true,
    )
}
