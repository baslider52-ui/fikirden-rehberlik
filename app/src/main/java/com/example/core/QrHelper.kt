package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

object QrHelper {
    private const val TAG = "QrHelper"
    const val LINK_PREFIX = "FR-LINK:"

    fun buildLinkPayload(studentId: String, linkCode: String): String =
        "$LINK_PREFIX${linkCode.uppercase()}:$studentId"

    fun parseLinkCode(rawValue: String): String {
        val trimmed = rawValue.trim()
        return when {
            trimmed.startsWith(LINK_PREFIX, ignoreCase = true) -> {
                trimmed.removePrefix(LINK_PREFIX).substringBefore(":").trim().uppercase()
            }
            else -> trimmed.uppercase().replace(" ", "")
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512, darkColor: Int = Color.parseColor("#0D2149")): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) darkColor else Color.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            Log.e(TAG, "QR kod oluşturulamadı", e)
            null
        }
    }

    suspend fun decodeQrFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            val scanner = BarcodeScanning.getClient()
            suspendCancellableCoroutine { cont ->
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                        cont.resume(value)
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Görselden QR okunamadı", e)
                        cont.resume(null)
                    }
            }
        } catch (e: Exception) {
            Log.e(TAG, "QR görseli açılamadı", e)
            null
        }
    }
}
