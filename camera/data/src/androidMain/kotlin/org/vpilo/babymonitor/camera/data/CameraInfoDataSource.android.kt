package org.vpilo.babymonitor.camera.data

import android.content.Context
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.common.ktx.prettify

internal actual class CameraInfoDataSource(
    private val mainDispatcher: CoroutineDispatcher,
) {
    actual constructor() : this(Dispatchers.Main)

    actual suspend fun isCameraAvailable(): Boolean =
        withContext(mainDispatcher) {
            val context = KoinPlatform.getKoin().get<Context>()
            val isAvailable =
                try {
                    ProcessCameraProvider.awaitInstance(context).detectCameraSelector() != null
                } catch (ex: CancellationException) {
                    throw ex
                } catch (
                    @Suppress("TooGenericExceptionCaught") ex: Exception,
                ) {
                    Logger.e(TAG) { "Failed to query cameras: ${ex.prettify()}" }
                    false
                }
            Logger.i(TAG) { "Camera is ${if (isAvailable) "available" else "unavailable"}" }
            isAvailable
        }

    private companion object {
        private const val TAG = "CameraInfoDataSource"
    }
}
