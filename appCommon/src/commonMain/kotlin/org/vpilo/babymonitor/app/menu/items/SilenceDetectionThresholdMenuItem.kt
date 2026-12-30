package org.vpilo.babymonitor.app.menu.items

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.vpilo.babymonitor.camera.model.settings.LowLightBoost
import org.vpilo.babymonitor.camera.model.settings.SilenceDetectionThreshold
import org.vpilo.babymonitor.settings.model.PrimitiveSetting
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.presentation.composables.BooleanMenuItem
import org.vpilo.babymonitor.settings.presentation.composables.IntRangeMenuItem

@Composable
fun SilenceDetectionThresholdMenuItem(
    modifier: Modifier = Modifier,
    viewModel: SilenceDetectionThresholdMenuItemViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsState()
    if (!state.isAvailable) return

    val setting = Setting.SilenceDetectionThreshold as PrimitiveSetting<Int>
    IntRangeMenuItem(
        modifier = modifier,
        imageVector = Icons.Default.NoiseAware,
        title = stringResource(checkNotNull(Setting.SilenceDetectionThreshold.name)),
        description = stringResource(checkNotNull(Setting.SilenceDetectionThreshold.description)),
        range = checkNotNull(setting.limits),
        value = state.value,
        showValue = false,
        onValueChanged = { viewModel.onRequestValueChange(it) },
    )
}
