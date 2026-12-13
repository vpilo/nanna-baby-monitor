package org.vpilo.babymonitor.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.vpilo.babymonitor.app.settings.desktop.WindowPlacement
import org.vpilo.babymonitor.app.settings.desktop.WindowPosition
import org.vpilo.babymonitor.app.settings.desktop.WindowSize
import org.vpilo.babymonitor.app.settings.desktop.settingValueToDpSize
import org.vpilo.babymonitor.app.settings.desktop.settingValueToWindowPlacement
import org.vpilo.babymonitor.app.settings.desktop.settingValueToWindowPosition
import org.vpilo.babymonitor.app.settings.desktop.toSettingValue
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.repository.SettingsRepository
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Rectangle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val TAG = "PersistedWindowState"
private val SAVE_DEBOUNCE_DELAY = 1.seconds
private val BOUNDS_SETTLE_DELAY = 200.milliseconds
private val BOUNDS_SETTLE_TIMEOUT = 3.seconds
private val DEFAULT_WINDOW_SIZE = DpSize(800.dp, 800.dp)
private val MIN_RESTORED_WINDOW_SIZE = DpSize(480.dp, 360.dp)

/**
 * Window state restored from the last session, and saved whenever it changes.
 * Sizes and positions are AWT user space units, the same space as the screen bounds, on every platform.
 */
@Composable
internal fun rememberPersistedWindowState(settingsRepository: SettingsRepository): WindowState {
    val restored = remember { runBlocking { loadWindowState(settingsRepository) } }

    @OptIn(FlowPreview::class)
    LaunchedEffect(restored) {
        reapplyBoundsIfDrifted(restored)

        snapshotFlow { Triple(restored.placement, restored.size, restored.position) }
            .debounce(SAVE_DEBOUNCE_DELAY)
            .onEach { (placement, size, position) ->
                settingsRepository.saveDelayed(Setting.WindowPlacement, placement.toSettingValue())
                if (placement != WindowPlacement.Floating || restored.isMinimized || position !is WindowPosition.Absolute) return@onEach
                settingsRepository.saveDelayed(Setting.WindowSize, size.toSettingValue())
                settingsRepository.saveDelayed(Setting.WindowPosition, position.toSettingValue())
            }.collect()
    }

    return restored
}

private suspend fun loadWindowState(settingsRepository: SettingsRepository): WindowState {
    val position =
        settingValueToWindowPosition(settingsRepository.load(Setting.WindowPosition))
            ?.takeIf { screenBoundsAt(it) != null }
    val screenBounds = position?.let(::screenBoundsAt) ?: defaultScreenBounds()
    val size =
        settingValueToDpSize(settingsRepository.load(Setting.WindowSize))
            ?.let {
                DpSize(
                    it.width.coerceAtMost(screenBounds.width.dp).coerceAtLeast(MIN_RESTORED_WINDOW_SIZE.width),
                    it.height.coerceAtMost(screenBounds.height.dp).coerceAtLeast(MIN_RESTORED_WINDOW_SIZE.height),
                )
            }
    return WindowState(
        placement = settingValueToWindowPlacement(settingsRepository.load(Setting.WindowPlacement)) ?: WindowPlacement.Floating,
        position = position ?: WindowPosition.PlatformDefault,
        size = size ?: DEFAULT_WINDOW_SIZE,
    )
}

// On X11 the window decorations are guessed before the window is shown, and a wrong guess shifts and resizes the window once the
// window manager reports the real ones: the requested bounds must be applied again after that.
@OptIn(FlowPreview::class)
private suspend fun reapplyBoundsIfDrifted(windowState: WindowState) {
    if (windowState.placement != WindowPlacement.Floating) return
    val requestedSize = windowState.size
    val requestedPosition = windowState.position as? WindowPosition.Absolute

    fun hasDrifted() = windowState.size != requestedSize || (requestedPosition != null && windowState.position != requestedPosition)

    withTimeoutOrNull(BOUNDS_SETTLE_TIMEOUT) {
        snapshotFlow { windowState.size to windowState.position }
            .debounce(BOUNDS_SETTLE_DELAY)
            .first { hasDrifted() }
    } ?: return
    if (windowState.placement != WindowPlacement.Floating) return

    Logger.d(TAG) {
        "Reapplying bounds: requested $requestedSize at $requestedPosition, got ${windowState.size} at ${windowState.position}"
    }
    windowState.size = requestedSize
    requestedPosition?.let { windowState.position = it }
}

private fun defaultScreenBounds(): Rectangle =
    GraphicsEnvironment
        .getLocalGraphicsEnvironment()
        .defaultScreenDevice
        .defaultConfiguration
        .bounds

private fun screenBoundsAt(position: WindowPosition): Rectangle? {
    val point = Point(position.x.value.roundToInt(), position.y.value.roundToInt())
    return GraphicsEnvironment
        .getLocalGraphicsEnvironment()
        .screenDevices
        .map { it.defaultConfiguration.bounds }
        .firstOrNull { it.contains(point) }
}
