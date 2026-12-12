package org.vpilo.babymonitor.camera.data.ktx

import com.github.sarxos.webcam.Webcam

internal fun getWebcamOrNull(): Webcam? =
    runCatching { Webcam.getDefault() }
        .getOrNull()
