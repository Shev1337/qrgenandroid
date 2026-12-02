package com.example.qrgen

import android.graphics.Rect as PixelRect
import android.net.Uri
import android.os.SystemClock
import android.util.Size as ResolutionSize
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.text.Text as RecognizedText
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private val FrameAccent = BrandColors.Blush

@Composable
internal fun ScannerView(
    onScanResult: (payload: String, number: String?) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnResult by rememberUpdatedState(onScanResult)
    val preview = remember(context) {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }
    val controller = remember(context) { LifecycleCameraController(context.applicationContext) }
    var detectedPayload by remember { mutableStateOf<String?>(null) }
    var detectedBounds by remember { mutableStateOf<PixelRect?>(null) }
    var finished by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }

    val closeScanner = {
        finished = true
        onClose()
    }
    BackHandler(onBack = closeScanner)

    DisposableEffect(preview, controller, lifecycleOwner) {
        val barcodeScanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAllPotentialBarcodes()
                .build()
        )
        val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val consensus = ScanNumberConsensus()
        var nextAutoZoomAtMillis = 0L
        var nextFocusAt = 0L
        var nextRecoveryAt = 0L
        var currentPayload: String? = null
        var targetSince = 0L
        var targetLastSeen = 0L
        var recoveryInFlight = false
        var recoveryAttempts = 0
        var recoveredNumber: String? = null
        var recoveredAt = 0L

        fun finish(payload: String, number: String) {
            if (finished) return
            finished = true
            currentOnResult(payload, number)
        }

        val analyzer = MlKitAnalyzer(
            listOf(barcodeScanner, textRecognizer),
            ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
            mainExecutor,
        ) { result ->
            if (finished || preview.width == 0 || preview.height == 0) return@MlKitAnalyzer
            val width = preview.width.toFloat()
            val height = preview.height.toFloat()
            val visibleCodes = result.getValue(barcodeScanner).orEmpty()
                .mapNotNull { code -> code.boundingBox?.let { DetectedQr(code.rawValue, it) } }
                .filter { (_, box) ->
                    !box.isEmpty && box.exactCenterX() in 0f..width && box.exactCenterY() in 0f..height
                }
                .sortedByDescending { (_, box) -> box.width() * box.height() }

            val decoded = visibleCodes.filter { !it.payload.isNullOrBlank() }
            val text = result.getValue(textRecognizer)
            val paired = decoded.firstNotNullOfOrNull { code ->
                numberBelowQr(text, code.bounds)?.let { code to it }
            }
            val target = paired?.first ?: decoded.firstOrNull() ?: visibleCodes.firstOrNull()
            detectedBounds = target?.bounds
            val payload = target?.payload?.takeUnless { it.isBlank() }
            if (payload != null) detectedPayload = payload

            val printedNumber = paired?.second
            val encodedNumber = payload?.let { findBusNumber(Uri.decode(it)) }
            val number = printedNumber ?: encodedNumber
            val now = SystemClock.elapsedRealtime()
            if (payload != null && (payload != currentPayload || now - targetLastSeen > 2_000)) {
                currentPayload = payload
                targetSince = now
                recoveryAttempts = 0
                recoveredNumber = null
            }
            if (payload != null) targetLastSeen = now
            if (payload != null && number != null &&
                (printedNumber == null || consensus.isStable(payload, number, now) ||
                    (number == recoveredNumber && now - recoveredAt < 5_000))
            ) {
                finish(payload, number)
                return@MlKitAnalyzer
            }

            if (target == null || printedNumber != null) return@MlKitAnalyzer
            if (now >= nextAutoZoomAtMillis && adjustZoomForQr(controller, target.bounds, width, height)) {
                nextAutoZoomAtMillis = now + 650
                nextRecoveryAt = maxOf(nextRecoveryAt, now + 350)
            }
            if (now >= nextFocusAt) {
                nextFocusAt = now + 2_400
                focusOnCode(controller, preview, target.bounds)
            }
            if (payload != null && !recoveryInFlight && recoveryAttempts < 6 && now >= nextRecoveryAt && now - targetSince >= 450 &&
                preview.previewStreamState.value == PreviewView.StreamState.STREAMING
            ) {
                nextRecoveryAt = now + 900
                recoveryInFlight = readNumberFromPreview(
                    preview, target.bounds, payload, barcodeScanner, textRecognizer,
                    isActive = {
                        !finished && currentPayload == payload && SystemClock.elapsedRealtime() - targetLastSeen < 2_000
                    },
                ) { recovered ->
                    recoveryInFlight = false
                    val receivedAt = SystemClock.elapsedRealtime()
                    if (!finished && currentPayload == payload && receivedAt - targetLastSeen < 2_000 && recovered != null) {
                        if (recoveredNumber == recovered && receivedAt - recoveredAt < 5_000) {
                            finish(payload, recovered)
                        }
                        recoveredNumber = recovered
                        recoveredAt = receivedAt
                    }
                }
                if (recoveryInFlight) recoveryAttempts++
            }
        }

        val flashObserver = Observer<PreviewView.StreamState> { streamState ->
            if (streamState == PreviewView.StreamState.STREAMING) {
                hasFlash = controller.cameraInfo?.hasFlashUnit() == true
            }
        }
        preview.previewStreamState.observe(lifecycleOwner, flashObserver)
        try {
            controller.cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            controller.setImageAnalysisResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(
                        ResolutionStrategy(ResolutionSize(1920, 1080), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                    )
                    .build()
            )
            controller.setImageAnalysisAnalyzer(mainExecutor, analyzer)
            controller.bindToLifecycle(lifecycleOwner)
            preview.controller = controller
        } catch (_: RuntimeException) {
            cameraFailed = true
        }

        onDispose {
            finished = true
            preview.previewStreamState.removeObserver(flashObserver)
            controller.clearImageAnalysisAnalyzer()
            preview.controller = null
            controller.unbind()
            barcodeScanner.close()
            textRecognizer.close()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { preview }, modifier = Modifier.fillMaxSize())
        detectedBounds?.let { bounds ->
            Canvas(Modifier.matchParentSize()) {
                drawRoundRect(
                    color = FrameAccent,
                    topLeft = Offset(bounds.left.toFloat(), bounds.top.toFloat()),
                    size = Size(bounds.width().toFloat(), bounds.height().toFloat()),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(BrandColors.Ink.copy(alpha = 0.72f))
                .systemBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = closeScanner, modifier = Modifier.background(BrandColors.Ink.copy(alpha = 0.90f), CircleShape)) {
                Icon(Icons.Filled.Close, contentDescription = "Закрыть сканер", tint = Color.White)
            }
            Text(
                text = "Сканер QR",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            if (hasFlash) {
                IconButton(
                    onClick = {
                        torchEnabled = !torchEnabled
                        controller.enableTorch(torchEnabled)
                    },
                    modifier = Modifier.background(BrandColors.Ink.copy(alpha = 0.90f), CircleShape),
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = if (torchEnabled) "Выключить фонарик" else "Включить фонарик",
                        tint = Color.White,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(if (cameraFailed) Alignment.Center else Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .background(BrandColors.Ink.copy(alpha = 0.94f), RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val payload = detectedPayload
            Text(
                text = when {
                    cameraFailed -> "Не удалось открыть камеру."
                    payload != null -> "QR считан. Ищу номер автобуса под ним."
                    else -> "Покажите камере QR и номер автобуса под ним."
                },
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            if (payload != null && !cameraFailed) {
                FilledTonalButton(onClick = {
                    if (!finished) {
                        finished = true
                        currentOnResult(payload, null)
                    }
                }) {
                    Text("Ввести номер вручную")
                }
            }
        }
    }
}

private data class DetectedQr(val payload: String?, val bounds: PixelRect)

private fun focusOnCode(controller: LifecycleCameraController, preview: PreviewView, qr: PixelRect) {
    val camera = controller.cameraControl ?: return
    val point = preview.meteringPointFactory.createPoint(
        qr.exactCenterX(),
        qr.exactCenterY().coerceIn(0f, preview.height.toFloat()),
        0.22f,
    )
    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
        .setAutoCancelDuration(2, TimeUnit.SECONDS)
        .build()
    if (controller.cameraInfo?.isFocusMeteringSupported(action) == true) {
        camera.startFocusAndMetering(action)
    }
}

private fun adjustZoomForQr(
    controller: LifecycleCameraController,
    qr: PixelRect,
    width: Float,
    height: Float,
): Boolean {
    val zoom = controller.zoomState.value ?: return false
    val qrSize = maxOf(qr.width(), qr.height()).toFloat()
    val desiredSize = minOf(width, height) * 0.42f
    // Zoom is centered on the camera. Leave room below the QR for the printed number.
    val horizontalExtent = abs(qr.exactCenterX() - width / 2) + qrSize * 0.8f
    val verticalExtent = maxOf(abs(qr.top - height / 2), abs(qr.bottom + qrSize - height / 2))
    val sizeStep = desiredSize / qrSize
    val safeStep = minOf(
        width * 0.50f / horizontalExtent,
        height * 0.50f / verticalExtent,
    )
    val step = if (sizeStep >= 1f) {
        minOf(sizeStep, safeStep, minOf(zoom.maxZoomRatio, 3.2f) / zoom.zoomRatio)
    } else {
        sizeStep.coerceAtLeast(zoom.minZoomRatio / zoom.zoomRatio)
    }
    if (abs(step - 1f) < 0.08f) return false
    controller.setZoomRatio((zoom.zoomRatio * step).coerceIn(zoom.minZoomRatio, minOf(zoom.maxZoomRatio, 3.2f)))
    return true
}

internal fun numberBelowQr(text: RecognizedText?, qr: PixelRect): String? =
    text?.textBlocks.orEmpty()
        .asSequence()
        .flatMap { it.lines.asSequence() }
        .mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            val distanceBelow = box.exactCenterY() - qr.bottom
            val distanceAcross = abs(qr.exactCenterX() - box.exactCenterX())
            if (distanceBelow <= 0 || distanceBelow > qr.height() * 2.20f || distanceAcross > qr.width() * 1.20f) {
                return@mapNotNull null
            }
            findBusNumber(line.text)?.let { it to (distanceBelow + distanceAcross) }
        }
        .minByOrNull { it.second }
        ?.first
