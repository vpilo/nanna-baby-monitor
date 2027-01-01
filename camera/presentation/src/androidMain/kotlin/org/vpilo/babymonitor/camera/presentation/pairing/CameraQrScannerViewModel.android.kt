package org.vpilo.babymonitor.camera.presentation.pairing

import android.content.Context
import android.graphics.ImageFormat
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA
import androidx.camera.core.CameraState
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.runtime.Stable
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.google.zxing.BinaryBitmap
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.common.ktx.asExecutor
import org.vpilo.babymonitor.model.viewmodel.AppViewModel
import kotlin.coroutines.CoroutineContext

@Stable
actual class CameraQrScannerViewModel actual constructor(
    private val coroutineContext: CoroutineContext,
) : AppViewModel<Unit, CameraQrScannerState, CameraQrScannerEffect>(
        TAG = "CameraQrScannerViewModel",
        initialState = CameraQrScannerState(),
    ) {
    private val qrReader = QrReader()

    override fun SubscriptionScope.onSubscribed() {
        qrReader.scannedDataFlow
            .subscribe {
                it ?: return@subscribe
                Logger.d(TAG) { "QR code scanned" }
                CameraQrScannerEffect.QrScanned(it).sendEffect()
            }
    }

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest

    private val cameraPreviewUseCase =
        Preview
            .Builder()
            .build()
            .apply {
                setSurfaceProvider { newSurfaceRequest ->
                    _surfaceRequest.update { newSurfaceRequest }
                }
            }

    private val analysisUseCase = ImageAnalysis.Builder().build()

    private val analyzer =
        ImageAnalysis.Analyzer { imageProxy ->
            val image =
                @ExperimentalGetImage
                imageProxy.image
            if (image == null) {
                Logger.w(TAG) { "No image" }
                imageProxy.close()
                return@Analyzer
            }

            if (image.format != ImageFormat.YUV_420_888) {
                Logger.w(TAG) { "Unsupported image format: ${image.format}" }
                imageProxy.close()
                CameraQrScannerEffect.CameraError.sendEffect()
                return@Analyzer
            }

            try {
                // Use directly the Y plane, the first in the `planes` array of a YUV_420_888 image.
                // It contains the luminance data for QR analysis.
                val plane = image.planes[0]
                val buffer =
                    plane.buffer
                        .apply { rewind() }
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)

                val luminanceSource =
                    PlanarYUVLuminanceSource(
                        bytes,
                        plane.rowStride,
                        image.height,
                        0,
                        0,
                        image.width,
                        image.height,
                        false,
                    )
                qrReader.readFrame(BinaryBitmap(HybridBinarizer(luminanceSource)))
            } catch (_: Exception) {
                // Ignore image decoding errors.
            } finally {
                imageProxy.close()
            }
        }

    suspend fun bindToCamera(
        appContext: Context,
        lifecycleOwner: LifecycleOwner,
    ) {
        val processCameraProvider = ProcessCameraProvider.awaitInstance(appContext)
        val cameraSelector =
            when {
                processCameraProvider.hasCamera(DEFAULT_BACK_CAMERA) -> {
                    DEFAULT_BACK_CAMERA
                }

                processCameraProvider.hasCamera(DEFAULT_FRONT_CAMERA) -> {
                    DEFAULT_FRONT_CAMERA
                }

                else -> {
                    Logger.w(TAG) { "No rear or front camera available" }
                    state.copy(isCameraAvailable = false).update()
                    CameraQrScannerEffect.CameraError.sendEffect()
                    return
                }
            }

        analysisUseCase.setAnalyzer(coroutineContext.asExecutor(), analyzer)

        val camera =
            processCameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                cameraPreviewUseCase,
                analysisUseCase,
            )

        val cameraStateObserver =
            Observer<CameraState> { cameraState ->
                val error = cameraState.error ?: return@Observer
                if (error.type != CameraState.ErrorType.CRITICAL) {
                    return@Observer
                }
                Logger.w(TAG, error.cause) { "Camera failed! error=${error.code}" }
                CameraQrScannerEffect.CameraError.sendEffect()
            }
        camera.cameraInfo.cameraState.observe(lifecycleOwner, cameraStateObserver)

        try {
            awaitCancellation()
        } finally {
            camera.cameraInfo.cameraState.removeObserver(cameraStateObserver)
            processCameraProvider.unbindAll()
        }
    }
}
