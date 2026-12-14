package com.example.camera

import android.content.Context
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
data class FaceTelemetry(
    val faceDetected: Boolean = false,
    val headYaw: Float = 0f,
    val headPitch: Float = 0f,
    val headRoll: Float = 0f,
    val faceCenterRatioX: Float = 0.5f,
    val faceCenterRatioY: Float = 0.5f,
    val cameraReady: Boolean = false,
    val cameraError: String? = null
)

class LightweightFaceAnalyzer(
    private val onTelemetry: (FaceTelemetry) -> Unit
) : ImageAnalysis.Analyzer {

    private val isProcessing = AtomicBoolean(false)

    private val detector: FaceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.18f)
            .build()
        FaceDetection.getClient(options)
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: androidx.camera.core.ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || !isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        val width = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
        val height = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                if (primaryFace != null) {
                    val box = primaryFace.boundingBox
                    val centerX = if (width > 0) box.centerX().toFloat() / width else 0.5f
                    val centerY = if (height > 0) box.centerY().toFloat() / height else 0.5f
                    onTelemetry(
                        FaceTelemetry(
                            faceDetected = true,
                            headYaw = primaryFace.headEulerAngleY,
                            headPitch = primaryFace.headEulerAngleX,
                            headRoll = primaryFace.headEulerAngleZ,
                            faceCenterRatioX = centerX.coerceIn(0f, 1f),
                            faceCenterRatioY = centerY.coerceIn(0f, 1f),
                            cameraReady = true,
                            cameraError = null
                        )
                    )
                } else {
                    onTelemetry(
                        FaceTelemetry(
                            faceDetected = false,
                            cameraReady = true,
                            cameraError = null
                        )
                    )
                }
            }
            .addOnFailureListener { e ->
                onTelemetry(
                    FaceTelemetry(
                        faceDetected = false,
                        cameraReady = true,
                        cameraError = e.localizedMessage
                    )
                )
            }
            .addOnCompleteListener {
                isProcessing.set(false)
                imageProxy.close()
            }
    }

    fun close() {
        runCatching { detector.close() }
    }
}

@Composable
fun FrontCameraMonitor(
    enabled: Boolean,
    showPreview: Boolean,
    modifier: Modifier = Modifier,
    onTelemetry: (FaceTelemetry) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnTelemetry by rememberUpdatedState(onTelemetry)

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        LightweightFaceAnalyzer { telemetry ->
            currentOnTelemetry(telemetry)
        }
    }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(enabled, showPreview, lifecycleOwner) {
        if (!enabled) {
            onDispose { }
        } else {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            var boundProvider: ProcessCameraProvider? = null

            cameraProviderFuture.addListener(
                {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        boundProvider = cameraProvider
                        cameraProvider.unbindAll()

                        val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        } else {
                            currentOnTelemetry(
                                FaceTelemetry(
                                    faceDetected = false,
                                    cameraReady = false,
                                    cameraError = "No camera hardware available"
                                )
                            )
                            return@addListener
                        }

                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(480, 360),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            )
                            .build()

                        val imageAnalysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(analysisExecutor, analyzer) }

                        if (showPreview) {
                            val preview = Preview.Builder()
                                .build()
                                .also { it.surfaceProvider = previewView.surfaceProvider }
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imageAnalysis
                            )
                        } else {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                imageAnalysis
                            )
                        }
                        currentOnTelemetry(FaceTelemetry(cameraReady = true))
                    } catch (t: Throwable) {
                        currentOnTelemetry(
                            FaceTelemetry(
                                faceDetected = false,
                                cameraReady = false,
                                cameraError = t.localizedMessage ?: "Camera unavailable"
                            )
                        )
                    }
                },
                mainExecutor
            )

            onDispose {
                boundProvider?.unbindAll()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analyzer.close()
            analysisExecutor.shutdown()
        }
    }

    if (showPreview && enabled) {
        AndroidView(
            factory = { previewView },
            modifier = modifier
        )
    }
}
