package org.vpilo.babymonitor.settings.presentation.composables

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle


@Composable
fun BooleanMenuItem(
    modifier: Modifier = Modifier,
    imageVector: ImageVector? = null,
    title: String,
    description: String? = null,
    viewModel: BooleanMenuItemViewModel,
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()

    if (!state.isAvailable)
        return

    BaseMenuItem(
        modifier = modifier,
        imageVector = imageVector,
        title = title,
        description = description,
        endContent = {
            ThemedSwitch(
                checked = state.value,
                onCheckedChange = {
                    viewModel.send(BooleanMenuItemAction.SetValue(it))
                },
            )
        },
    )
}

@Composable
fun MultipleChoiceMenuItem(
    modifier: Modifier = Modifier,
    imageVector: ImageVector? = null,
    title: String,
    description: String? = null,
    viewModel: MultipleChoiceMenuItemViewModel,
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()

    if (!state.isAvailable || state.values.isEmpty())
        return

    BaseMenuItem(
        modifier = modifier,
        imageVector = imageVector,
        title = title,
        description = description,
        bottomContent = {
            ThemedDropDownMenu(
                currentValue =state.value,
                values = state.values.mapIndexed { index, string -> index.toString() to string }.toMap(),
                onValueChanged = { newValue -> viewModel.send(MultipleChoiceMenuItemAction.SetValue(newValue)) },
            )
        },
    )
}
