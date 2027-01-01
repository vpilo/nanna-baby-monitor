package org.vpilo.babymonitor.camera.data

import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA
import androidx.camera.lifecycle.ProcessCameraProvider

internal fun ProcessCameraProvider.detectCameraSelector(): CameraSelector? =
    when {
        hasCamera(DEFAULT_BACK_CAMERA) -> DEFAULT_BACK_CAMERA
        hasCamera(DEFAULT_FRONT_CAMERA) -> DEFAULT_FRONT_CAMERA
        else -> null
    }
