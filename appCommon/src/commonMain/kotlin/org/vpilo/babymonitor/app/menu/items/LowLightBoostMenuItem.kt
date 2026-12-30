package org.vpilo.babymonitor.app.menu.items

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.vpilo.babymonitor.camera.model.settings.LowLightBoost
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.presentation.composables.BooleanMenuItem

@Composable
fun LowLightBoostMenuItem(
    modifier: Modifier = Modifier,
    viewModel: LowLightBoostMenuItemViewModel = koinViewModel(),
) {
    val state by viewModel.stateFlow.collectAsState()
    if (!state.isAvailable) return

    BooleanMenuItem(
        modifier = modifier,
        imageVector = Icons.Default.BrightnessMedium,
        title = stringResource(checkNotNull(Setting.LowLightBoost.name)),
        description = stringResource(checkNotNull(Setting.LowLightBoost.description)),
        value = state.value,
        onValueChanged = { viewModel.onRequestValueChange(it) },
    )
}
