package es.igarciadelamo.txoka.ui.qr

import es.igarciadelamo.txoka.domain.profile.PhoneNumbers
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileLimits
import es.igarciadelamo.txoka.domain.protocol.QrVCardCodec
import es.igarciadelamo.txoka.domain.protocol.VCardPayload
import es.igarciadelamo.txoka.domain.received.IncomingCard

/** Validates a personal card before it may replace the user's NFC sharing identity. */
internal fun decodePersonalQr(text: String): Profile? {
    val data = QrVCardCodec.decode(text)?.takeIf { it.validPersonalFields() } ?: return null
    // Saved profiles use E.164. Never guess a country from the phone doing the restore.
    val phone = data.phone?.let { PhoneNumbers.toE164(it, "ZZ") ?: return null }
    return Profile(data.name, phone, data.email, data.linkedin, data.instagram, data.palette).takeIf(QrVCardCodec::fits)
}

private fun VCardPayload.validPersonalFields(): Boolean {
    val fields = listOf(
        name to ProfileLimits.NAME,
        phone to ProfileLimits.PHONE,
        email to ProfileLimits.EMAIL,
        linkedin to ProfileLimits.HANDLE,
        instagram to ProfileLimits.HANDLE,
    )
    val validSize = fields.all { (field, limit) ->
        field == null || (ProfileLimits.limit(field, limit) == field && field.none(Char::isISOControl))
    }
    val hasContact = listOf(phone, email, linkedin, instagram).any { !it.isNullOrBlank() }
    val validEmail = email == null || ProfileLimits.isValidEmail(email)
    return validSize && hasContact && validEmail && IncomingCard.sanitize(this) != null
}
