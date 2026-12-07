package org.vpilo.babymonitor.camera.presentation.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import org.vpilo.babymonitor.presentation.AppPreviewTheme
import org.vpilo.babymonitor.presentation.Theme

@Composable
internal fun PanningPositionDisplay(
    modifier: Modifier = Modifier,
    position: Offset,
    params: ViewfinderParams,
    display: Boolean,
    scale: Float = 0.1f,
) {
    if (params.frameSize == IntSize.Zero || params.containerSize == IntSize.Zero) return

    val containerSize = params.containerSize.toSize() * scale
    val canvasSize =
        Size(
            width = containerSize.width + 2f * params.maxPan.x * scale,
            height = containerSize.height + 2f * params.maxPan.y * scale,
        )
    val canvasSizeDp = with(LocalDensity.current) { canvasSize.toDpSize() }
    val offset = (params.maxPan - position) * scale

    val baseColor = MaterialTheme.colorScheme.outline.copy(alpha = .4f)
    val haloColor = MaterialTheme.colorScheme.surface.copy(alpha = .7f)
    val locatorColor = MaterialTheme.colorScheme.primary
    AnimatedVisibility(
        modifier = modifier.size(canvasSizeDp),
        visible = LocalInspectionMode.current || display,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                color = haloColor,
                size = canvasSize,
                style = Stroke(width = Theme.Borders.Thick.toPx()),
            )
            drawRect(
                color = baseColor,
                size = canvasSize,
                style = Stroke(width = Theme.Borders.Thin.toPx()),
            )

            drawRect(
                color = locatorColor,
                topLeft = offset,
                size = containerSize,
                style = Stroke(width = Theme.Borders.Thick.toPx()),
            )
        }
    }
}

@Composable
@Preview(widthDp = 1100, heightDp = 500)
private fun PanningPositionDisplayLandscapeRightPreview() =
    AppPreviewTheme {
        val frame = IntSize(1000, 400)
        val params =
            ViewfinderParams.compute(
                frameSize = frame,
                containerSize = IntSize(400, 400),
                rotation = 0,
            )
        PanningPositionDisplay(
            modifier = Modifier.fillMaxSize(),
            position = -params.maxPan,
            params = params,
            display = true,
            scale = 1f,
        )
    }

@Composable
@Preview(widthDp = 1100, heightDp = 500)
private fun PanningPositionDisplayLandscapeLeftPreview() =
    AppPreviewTheme(useDarkTheme = true) {
        val frame = IntSize(1000, 400)
        val params =
            ViewfinderParams.compute(
                frameSize = frame,
                containerSize = IntSize(400, 400),
                rotation = 0,
            )
        PanningPositionDisplay(
            modifier = Modifier.fillMaxSize(),
            position = params.maxPan,
            params = params,
            display = true,
            scale = 1f,
        )
    }

@Composable
@Preview(widthDp = 400, heightDp = 700)
private fun PanningPositionDisplayPortraitBottomPreview() =
    AppPreviewTheme {
        val frame = IntSize(300, 600)
        val params =
            ViewfinderParams.compute(
                frameSize = frame,
                containerSize = IntSize(300, 400),
                rotation = 0,
            )
        PanningPositionDisplay(
            position = -params.maxPan,
            params = params,
            display = true,
            scale = 1f,
        )
    }

@Composable
@Preview(widthDp = 400, heightDp = 700)
private fun PanningPositionDisplayPortraitCenterPreview() =
    AppPreviewTheme(useDarkTheme = true) {
        val frame = IntSize(300, 600)
        val params =
            ViewfinderParams.compute(
                frameSize = frame,
                containerSize = IntSize(300, 400),
                rotation = 0,
            )
        PanningPositionDisplay(
            position = Offset.Zero,
            params = params,
            display = true,
            scale = 1f,
        )
    }
