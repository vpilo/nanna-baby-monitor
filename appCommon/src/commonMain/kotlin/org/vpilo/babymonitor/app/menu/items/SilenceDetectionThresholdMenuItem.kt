package org.vpilo.babymonitor.app.menu.items

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.vpilo.babymonitor.camera.model.settings.LowLightBoost
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.presentation.composables.BooleanMenuItem


@Composable
fun SilenceDetectionThresholdMenuItem(
    modifier: Modifier = Modifier,
    imageVector: ImageVector?,
    viewModel: SilenceDetectionThresholdMenuItemViewModel,
) =
    BooleanMenuItem(
        modifier = modifier,
        imageVector = imageVector,
        title = stringResource(checkNotNull(Setting.LowLightBoost.name)),
        description = stringResource(checkNotNull(Setting.LowLightBoost.description)),
        viewModel = viewModel
    )
