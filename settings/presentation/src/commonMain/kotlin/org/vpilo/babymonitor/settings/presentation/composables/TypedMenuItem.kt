package org.vpilo.babymonitor.settings.presentation.composables

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import babymonitor.settings.presentation.generated.resources.Res
import babymonitor.settings.presentation.generated.resources.setting_int_current_value
import org.jetbrains.compose.resources.stringResource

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
fun IntRangeMenuItem(
    modifier: Modifier = Modifier,
    imageVector: ImageVector? = null,
    title: String,
    description: String? = null,
    range: IntRange,
    value: Int,
    onValueChanged: (Int) -> Unit,
    showValue: Boolean,
) {
    BaseMenuItem(
        modifier = modifier,
        imageVector = imageVector,
        title = title,
        description = description,
        bottomContent = {
            val floatRange = range.first.toFloat()..range.last.toFloat()
            val sliderState =
                remember(floatRange) {
                    SliderState(
                        value = value.toFloat(),
                        steps = (floatRange.endInclusive - floatRange.start - 1).toInt(),
                        trackRange = floatRange,
                    )
                }
            sliderState.value = value.toFloat()
            Slider(
                state = sliderState,
                modifier = Modifier.fillMaxWidth(.95f),
                onValueChange = { onValueChanged(it.toInt()) },
            )
            if (showValue) {
                Text(text = stringResource(Res.string.setting_int_current_value, value))
            }
        },
    )
}
