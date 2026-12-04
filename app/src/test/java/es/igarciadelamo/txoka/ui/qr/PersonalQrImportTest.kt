package es.igarciadelamo.txoka.ui.qr

import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardEffect
import es.igarciadelamo.txoka.domain.profile.CardMosaic
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.ProfileLimits
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.protocol.QrVCardCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonalQrImportTest {
    private val card = Profile(
        name = "Ana  García 👩‍🔧",
        phone = "+34600123456",
        email = "ana@example.com",
        linkedin = "ana-garcia",
        instagram = "ana.garcia",
        card = CardPalette.Default.copy(
            appearance = CardAppearance(
                background = CardBackground.NACRE,
                mosaic = CardMosaic.NATURE_BIRDS,
                effect = CardEffect.WATER,
                topRight = RgbColor(18, 104, 130),
                bottomLeft = RgbColor(150, 30, 88),
            ),
        ),
    )

    @Test
    fun `restores all authored fields and design with Unicode spacing and joined emoji intact`() {
        assertEquals(card, decodePersonalQr(QrVCardCodec.encode(card)))
        val legacy = card.copy(card = CardPalette.Default)
        assertEquals(legacy, decodePersonalQr(QrVCardCodec.encode(legacy)))
    }

    @Test
    fun `rejects oversized or unusable fields before replacing a personal card`() {
        val invalid = listOf(
            card.copy(name = "a".repeat(ProfileLimits.NAME + 1)),
            card.copy(name = "\u200B"),
            card.copy(email = "missing-domain"),
            card.copy(phone = "600123456"),
            card.copy(phone = null, email = null, linkedin = null, instagram = null),
        )
        invalid.forEach { assertNull(decodePersonalQr(QrVCardCodec.encode(it))) }
        assertNull(decodePersonalQr("not a contact"))
    }
}
