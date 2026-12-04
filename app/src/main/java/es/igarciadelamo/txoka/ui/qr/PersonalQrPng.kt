package es.igarciadelamo.txoka.ui.qr

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

internal fun personalQrMatrix(text: String, side: Int = 0): BitMatrix = QRCodeWriter().encode(
    text,
    BarcodeFormat.QR_CODE,
    side,
    side,
    mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to QUIET_ZONE_MODULES,
    ),
)

internal suspend fun writePersonalQrPng(resolver: ContentResolver, uri: Uri, text: String) =
    withContext(Dispatchers.IO) {
        val matrix = personalQrMatrix(text, EXPORT_SIDE)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        val png = ByteArrayOutputStream()
        try {
            val row = IntArray(matrix.width)
            for (y in 0 until matrix.height) {
                for (x in row.indices) row[x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
            }
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, png)) throw IOException("PNG encoding failed")
        } finally {
            bitmap.recycle()
        }
        val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Document is unavailable")
        output.use(png::writeTo)
    }

private const val EXPORT_SIDE = 1024
private const val QUIET_ZONE_MODULES = 4
private const val PNG_QUALITY = 100
