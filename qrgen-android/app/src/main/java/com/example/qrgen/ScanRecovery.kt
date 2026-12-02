package com.example.qrgen

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.camera.view.PreviewView
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import kotlin.math.roundToInt

/** Extra local OCR pass for a small bus number. Verify the QR again in the same image. */
internal fun readNumberFromPreview(
    preview: PreviewView,
    qr: Rect,
    payload: String,
    barcodes: BarcodeScanner,
    recognizer: TextRecognizer,
    isActive: () -> Boolean,
    onResult: (String?) -> Unit,
): Boolean {
    val frame = preview.bitmap ?: return false
    val viewWidth = preview.width.coerceAtLeast(1).toFloat()
    val viewHeight = preview.height.coerceAtLeast(1).toFloat()
    val scaleX = frame.width / viewWidth
    val scaleY = frame.height / viewHeight
    val left = ((qr.left - qr.width() * 0.65f) * scaleX).roundToInt().coerceIn(0, frame.width)
    val right = ((qr.right + qr.width() * 0.65f) * scaleX).roundToInt().coerceIn(0, frame.width)
    val top = ((qr.top - qr.height() * 0.25f) * scaleY).roundToInt().coerceIn(0, frame.height)
    val bottom = ((qr.bottom + qr.height() * 2.25f) * scaleY).roundToInt().coerceIn(0, frame.height)
    if (right <= left || bottom <= top) {
        frame.recycle()
        return false
    }

    val crop = Bitmap.createBitmap(frame, left, top, right - left, bottom - top)
    if (crop !== frame) frame.recycle()
    val scaledQrWidth = qr.width() * scaleX
    val scale = (220f / scaledQrWidth).coerceIn(1f, 2.8f)
    val zoomed = Bitmap.createScaledBitmap(crop, (crop.width * scale).roundToInt(), (crop.height * scale).roundToInt(), true)
    if (zoomed !== crop) crop.recycle()

    val input = InputImage.fromBitmap(zoomed, 0)
    barcodes.process(input).onSuccessTask { codes ->
        val matched = codes.filter { it.rawValue == payload }.mapNotNull { it.boundingBox }.singleOrNull()
        if (matched == null || !isActive()) {
            Tasks.forResult<String?>(null)
        } else {
            recognizer.process(input).continueWith { result ->
                if (result.isSuccessful) numberBelowQr(result.result, matched) else null
            }
        }
    }.addOnCompleteListener { result ->
        zoomed.recycle()
        onResult(if (result.isSuccessful) result.result else null)
    }
    return true
}
