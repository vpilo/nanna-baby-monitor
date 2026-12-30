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
