package es.igarciadelamo.txoka.nfc

import es.igarciadelamo.txoka.domain.protocol.NdefMessage
import es.igarciadelamo.txoka.domain.received.IncomingCard
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Base64

/** Keeps the hand-written NFC fixtures aligned with the current vCard and NDEF encoding. */
class TagFixtureTest {
    @Test
    fun `valid fixture decodes to the expected card`() {
        val records = records("txoka-card.json")
        val payload = requireNotNull(IncomingCard.fromNdef(NdefMessage.encode(vCard(records)))) {
            "The fixture must decode as a card; regenerate it with VCardSerializer.encode"
        }

        assertEquals("Marta Ruiz", payload.name)
        assertEquals("+34 600 111 222", payload.phone)
        assertEquals("marta@example.com", payload.email)
        assertEquals("marta-ruiz", payload.linkedin)
        assertEquals("marta.ruiz", payload.instagram)

        val aar = records.first { it.string("type") == "external" }
        assertEquals("android.com", aar.string("domain"))
        assertEquals("pkg", aar.string("typeName"))
        assertEquals(
            NdefMessage.APP_PACKAGE,
            String(Base64.getDecoder().decode(aar.string("valueBase64")), Charsets.UTF_8),
        )
    }

    @Test
    fun `invalid fixture is rejected`() {
        val vCard = vCard(records("txoka-invalid.json"))

        assertNull(IncomingCard.fromNdef(NdefMessage.encode(vCard)))
    }

    private fun records(name: String): List<JsonObject> {
        val file = File("src/androidTest/resources/nfc/$name")
        assertTrue(
            "Missing fixture ${file.path}; regenerate it from VCardSerializer.encode",
            file.isFile,
        )
        return Json.parseToJsonElement(file.readText()).jsonObject["records"]!!.jsonArray.map { it.jsonObject }
    }

    private fun vCard(records: List<JsonObject>): String {
        val record = records.first { it.string("type") == "mime" }
        assertEquals(NdefMessage.MIME_TYPE, record.string("mime"))
        return String(Base64.getDecoder().decode(record.string("valueBase64")), Charsets.UTF_8)
    }

    private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content
}
