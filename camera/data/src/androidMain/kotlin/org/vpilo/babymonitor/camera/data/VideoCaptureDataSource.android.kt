package org.vpilo.babymonitor.camera.data

import android.annotation.SuppressLint
import android.content.Context
import android.util.Range
import android.util.Size
import android.view.OrientationEventListener
import android.view.Surface
import androidx.annotation.MainThread
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA
import androidx.camera.core.CameraSelector.LENS_FACING_BACK
import androidx.camera.core.CameraSelector.LENS_FACING_FRONT
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.SessionConfig
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.VideoCapture
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.android.service.AndroidService
import org.vpilo.babymonitor.android.service.AndroidServiceRegistry
import org.vpilo.babymonitor.camera.model.CameraResolution
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.common.ktx.prettify
import org.vpilo.babymonitor.model.AndroidServerVideoStream
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.OpaqueVideoStream
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds

internal actual class VideoCaptureDataSource(
    private val mainDispatcher: CoroutineDispatcher,
    backgroundDispatcher: CoroutineDispatcher,
) : AndroidService {
    actual constructor() : this(Dispatchers.Main, Dispatchers.Default)

    private val mutableVideoStream = AndroidServerVideoStream()
    actual val videoStream: OpaqueVideoStream = mutableVideoStream

    override val role: AppRole = AppRole.SERVER

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null

    private var serviceContext: Context? = null
    private var serviceLifecycleOwner: LifecycleOwner? = null

    private val mainExecutor = mainDispatcher.asExecutor()

    private var resolution: CameraResolution = CameraResolution.Medium
    private var lowLightBoostEnabled: Boolean = true

    private var videoCapture: VideoCapture<EncoderVideoOutput>? = null

    private val rendererLock = Any()

    @Suppress("VarCouldBeVal")
    private var renderer: CameraGlRenderer =
        CameraGlRenderer(
            bridgeSize = resolution.toSize(),
            onFrameRendered = { mutableVideoStream.signalFrameRendered() },
        )
        get() =
            // Multiple collectors on any thread can call this; once a renderer is released only one must be made.
            synchronized(rendererLock) {
                if (field.isReleased()) {
                    Logger.w(TAG) { "Renderer was released, creating a new one" }
                    field =
                        CameraGlRenderer(
                            bridgeSize = resolution.toSize(),
                            onFrameRendered = { mutableVideoStream.signalFrameRendered() },
                        )
                    field.setLowLightBoostEnabled(lowLightBoostEnabled)
                }
                field
            }

    private val resolutionSelector: ResolutionSelector
        get() {
            val size = resolution.toSize()
            return ResolutionSelector
                .Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(size, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                ).build()
        }

    private var orientationListener: OrientationEventListener? = null

    private var sensorRotationDegrees: Int = DEFAULT_SENSOR_ROTATION_DEGREES

    private val backgroundScope = CoroutineScope(backgroundDispatcher)

    init {
        // Publish the configured frame size early, so consumer surfaces are created at the correct dimensions.
        // This avoids that surfaces are created with an unexpected size (or better: with an unexpected aspect ratio).
        refreshCurrentFrameSize()

        backgroundScope.launch {
            mutableVideoStream.isActive.collect { active ->
                Logger.d(TAG) { "Data source is ${if (active) "starting" else "stopping"}" }
                if (active) {
                    AndroidServiceRegistry.register(this@VideoCaptureDataSource)
                } else {
                    AndroidServiceRegistry.unregister(this@VideoCaptureDataSource)
                }
            }
        }
        // Drive renderer attach/detach for the encoder.
        backgroundScope.launch {
            var currentRenderer: CameraGlRenderer? = null
            mutableVideoStream.consumeEncoderSurface(
                attach = { surface ->
                    val current = renderer
                    currentRenderer = current
                    current.attachEncoder(surface)
                    Logger.d(TAG) { "Encoder attached" }
                },
                detach = {
                    currentRenderer?.detachEncoder()
                    currentRenderer = null
                    Logger.d(TAG) { "Encoder detached" }
                },
            )
        }
        // Drive renderer attach/detach for the viewfinder.
        backgroundScope.launch {
            var currentRenderer: CameraGlRenderer? = null
            mutableVideoStream.consumeSurface(
                attach = { surface ->
                    val current = renderer
                    currentRenderer = current
                    current.attachViewfinder(surface)
                    Logger.d(TAG) { "Viewfinder attached" }
                },
                detach = {
                    currentRenderer?.detachViewfinder()
                    currentRenderer = null
                    Logger.d(TAG) { "Viewfinder detached" }
                },
            )
        }
    }

    private fun ProcessCameraProvider.detectCameraSelector(): CameraSelector? =
        when {
            hasCamera(DEFAULT_BACK_CAMERA) -> {
                DEFAULT_BACK_CAMERA
            }

            hasCamera(DEFAULT_FRONT_CAMERA) -> {
                DEFAULT_FRONT_CAMERA
            }

            else -> {
                Logger.e(TAG) { "No rear or front camera available" }
                null
            }
        }

    @MainThread
    private fun bind(
        cameraProvider: ProcessCameraProvider,
        context: Context,
        lifecycleOwner: LifecycleOwner,
    ) {
        val cameraSelector = cameraProvider.detectCameraSelector() ?: return
        val cameraInfo = cameraProvider.getCameraInfo(cameraSelector)

        // Lock targetRotation so CameraX adds no rotation of its own: device rotation is carried as stream metadata instead, to allow
        // clients to rotate independently of the stream.
        // CameraX subtracts target rotation for rear cameras and adds it for front cameras. Choose the target that
        // makes the relative rotation zero. Use the actual sensor mount angle when sizing surfaces.
        sensorRotationDegrees = cameraInfo.sensorRotationDegrees
        val targetRotationDegrees =
            if (cameraInfo.lensFacing == LENS_FACING_FRONT) (360 - sensorRotationDegrees) % 360 else sensorRotationDegrees
        val sensorTargetRotation = sensorRotationToSurfaceRotation(targetRotationDegrees)

        val videoCapture =
            @SuppressLint("RestrictedApi")
            VideoCapture
                .Builder(EncoderVideoOutput(resolution, renderer, mainExecutor))
                .setResolutionSelector(resolutionSelector)
                .setTargetRotation(sensorTargetRotation)
                .build()

        val supportedFpsRanges =
            cameraInfo
                .supportedFrameRateRanges
                .sortedBy { it.upper }
        val desiredFpsRange =
            when (resolution) {
                CameraResolution.Low -> Range(CameraConstants.MIN_FPS, CameraConstants.MAX_FPS_LOW_QUALITY)
                CameraResolution.Medium -> Range(CameraConstants.MIN_FPS, CameraConstants.MAX_FPS_MEDIUM_QUALITY)
                CameraResolution.High -> Range(CameraConstants.MIN_FPS, CameraConstants.MAX_FPS_HIGH_QUALITY)
            }
        val fpsRange =
            desiredFpsRange
                .takeIf { supportedFpsRanges.contains(it) }
                ?: supportedFpsRanges
                    .map { it to abs(it.lower - desiredFpsRange.lower + it.upper - desiredFpsRange.upper) }
                    .also {
                        Logger.w(TAG) {
                            "FPS range $desiredFpsRange not supported, selecting one from: ${it.joinToString(", ")}"
                        }
                    }.minBy { it.second }
                    .first
        Logger.i(TAG) { "Selected FPS range: $fpsRange" }

        val sessionConfig = SessionConfig(useCases = listOf(videoCapture), frameRateRange = fpsRange)

        camera = null
        camera =
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, sessionConfig)
            } catch (
                @Suppress("TooGenericExceptionCaught") ex: Exception,
            ) {
                Logger.e(TAG) { "Failed to bind camera: ${ex.prettify()}" }
                return
            }

        this.videoCapture = videoCapture

        val resolutionInfo = videoCapture.resolutionInfo
        val sensorResolution = resolutionInfo?.resolution ?: resolution.toSize()
        swapIfLandscape(sensorResolution).let { size ->
            Logger.d(TAG) {
                val lensFacing =
                    when (val facing = cameraInfo.lensFacing) {
                        LENS_FACING_BACK -> "rear"
                        LENS_FACING_FRONT -> "front"
                        else -> "unknown ($facing)"
                    }
                val cameraXRotation = resolutionInfo?.rotationDegrees?.let { "$it°" } ?: "unavailable"
                "Camera bound, lens=$lensFacing sensor=$sensorRotationDegrees° targetRotation=$targetRotationDegrees° " +
                    "cameraXRotation=$cameraXRotation sensorResolution=$sensorResolution content=$size"
            }
            mutableVideoStream.setFrameSize(size.width, size.height)
        }

        orientationListener?.disable()
        orientationListener =
            object : OrientationEventListener(context) {
                private var lastRotationDegrees = -1

                init {
                    enable()
                }

                override fun onOrientationChanged(orientation: Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return

                    val rotation = ((orientation + 45) / 90 * 90) % 360
                    if (rotation == lastRotationDegrees) return
                    lastRotationDegrees = rotation

                    Logger.i(TAG) { "Device rotation changed: $rotation°" }
                    mutableVideoStream.setRotation(rotation)
                }
            }

        backgroundScope.launch {
            delay(AUTOFOCUS_DELAY)
            requestAutofocus()
        }
    }

    actual fun setResolution(resolution: CameraResolution) {
        if (this.resolution == resolution) return
        this.resolution = resolution
        refreshCurrentFrameSize()
        val provider = cameraProvider
        val context = serviceContext
        val owner = serviceLifecycleOwner
        if (provider != null && context != null && owner != null) {
            Logger.i(TAG) { "Resolution changed to $resolution" }
            owner.lifecycleScope.launch(mainDispatcher) { bind(provider, context, owner) }
        }
    }

    actual fun setLowLightBoostEnabled(enabled: Boolean) {
        lowLightBoostEnabled = enabled
        renderer.setLowLightBoostEnabled(enabled)
    }

    override fun onServiceStarted(
        context: Context,
        lifecycleOwner: LifecycleOwner,
    ) {
        serviceContext = context
        serviceLifecycleOwner = lifecycleOwner
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider
                lifecycleOwner.lifecycleScope.launch(mainDispatcher) {
                    bind(provider, context, lifecycleOwner)
                }
            },
            mainExecutor,
        )
    }

    override fun onServiceStopped() {
        serviceLifecycleOwner?.lifecycleScope?.launch(mainDispatcher) {
            // Do not reset the frame size to re-create surfaces already correctly on the next start.
            mutableVideoStream.setRotation(0)
            camera = null
            cameraProvider?.unbindAll()
            cameraProvider = null
            videoCapture = null
            orientationListener?.disable()
            orientationListener = null
            renderer.release()
            serviceContext = null
            serviceLifecycleOwner = null
        }
    }

    private fun refreshCurrentFrameSize() {
        val size = swapIfLandscape(resolution.toSize())
        mutableVideoStream.setFrameSize(size.width, size.height)
    }

    private fun requestAutofocus() {
        val camera = camera ?: return

        Logger.d(TAG) { "Auto-focus started" }
        val size = mutableVideoStream.frameSize.value
        val meteringPointFactory = SurfaceOrientedMeteringPointFactory(size.width.toFloat(), size.height.toFloat())

        val meteringAction = FocusMeteringAction.Builder(meteringPointFactory.createPoint(.5f, .5f)).build()

        val result =
            runCatching {
                camera.cameraControl
                    .startFocusAndMetering(meteringAction)
                    .get()
                    .isFocusSuccessful
            }
        if (result.isSuccess && result.getOrNull() == true) {
            Logger.d(TAG) { "Auto-focus succeeded" }
        } else {
            Logger.w(TAG) { "Auto-focus failed: ${result.exceptionOrNull()?.prettify()}" }
        }
    }

    // CameraX delivers content made upright to the sensor's natural orientation: a 90°/270°-mounted
    // sensor (the usual case) yields portrait content. The published frame size sizes both the
    // viewfinder and encoder surfaces, so it must swap the sensor-native dimensions to match the
    // content's true aspect; otherwise the GL full-quad squeezes it (anamorphic distortion).
    private fun swapIfLandscape(size: Size): Size =
        if (sensorRotationDegrees == 90 || sensorRotationDegrees == 270) Size(size.height, size.width) else size

    private fun CameraResolution.toSize(): Size =
        when (this) {
            CameraResolution.Low -> Size(640, 480)
            CameraResolution.Medium -> Size(1280, 720)
            CameraResolution.High -> Size(1920, 1080)
        }

    private fun sensorRotationToSurfaceRotation(sensorDegrees: Int): Int =
        when (sensorDegrees) {
            90 -> Surface.ROTATION_90
            180 -> Surface.ROTATION_180
            270 -> Surface.ROTATION_270
            else -> Surface.ROTATION_0
        }

    private companion object {
        private const val TAG = "VideoCaptureDataSource"

        // Default rotation assumed for a typical phone back-camera mount.
        // This is assumed before the camera binds, to align the initial frame size to the most common case, and not need to recreate
        // the surface.
        private const val DEFAULT_SENSOR_ROTATION_DEGREES = 90

        private val AUTOFOCUS_DELAY = 4.seconds
    }
}
