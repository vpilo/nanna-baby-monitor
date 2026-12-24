package org.vpilo.babymonitor.settings.presentation.composables

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector


@Composable
fun BooleanMenuItem(
    modifier: Modifier = Modifier,
    imageVector: ImageVector? = null,
    title: String,
    description: String? = null,
    value: Boolean,
    onValueChanged: (Boolean) -> Unit,
) {
    BaseMenuItem(
        modifier = modifier,
        imageVector = imageVector,
        title = title,
        description = description,
        endContent = {
            ThemedSwitch(
                checked = value,
                onCheckedChange = onValueChanged,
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
    choices: Map<String, String>,
    value: String,
    onValueChanged: (String) -> Unit,
) {
    if (choices.isEmpty())
        return

    BaseMenuItem(
        modifier = modifier,
        imageVector = imageVector,
        title = title,
        description = description,
        bottomContent = {
            ThemedDropDownMenu(
                currentValue = value,
                values = choices,
                onValueChanged = onValueChanged,
            )
        },
    )
}
