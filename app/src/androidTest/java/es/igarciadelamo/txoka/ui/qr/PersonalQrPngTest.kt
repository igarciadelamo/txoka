package es.igarciadelamo.txoka.ui.qr

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.igarciadelamo.txoka.domain.profile.CardAppearance
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.protocol.QrVCardCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PersonalQrPngTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun exportedPngCanBeDecodedAndRestoredWithTheAuthoredDesign() = runBlocking {
        val profile = Profile(
            name = "Marta Ruiz 🌿",
            email = "marta@example.com",
            card = CardPalette.Default.copy(appearance = CardAppearance(background = CardBackground.STAINED_GLASS)),
        )
        val image = File.createTempFile("txoka-export-", ".png", context.cacheDir)
        try {
            val uri = Uri.fromFile(image)
            writePersonalQrPng(context.contentResolver, uri, QrVCardCodec.encode(profile))
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(image.path, bounds)
            assertEquals("image/png", bounds.outMimeType)
            assertEquals(1024, bounds.outWidth)
            assertEquals(bounds.outWidth, bounds.outHeight)
            val text = readQrImageText(context.contentResolver, uri)
            assertNotNull(text)
            assertEquals(profile, decodePersonalQr(requireNotNull(text)))
        } finally {
            image.delete()
        }
    }

    @Test
    fun malformedOrNonBitmapInputDoesNotProduceARestoreCandidate() = runBlocking {
        val image = File.createTempFile("txoka-invalid-", ".png", context.cacheDir)
        try {
            image.writeText("<svg/>")
            assertNull(readQrImageText(context.contentResolver, Uri.fromFile(image)))
        } finally {
            image.delete()
        }
    }
}
