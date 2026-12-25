package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.model.EnvironmentType
import com.example.data.model.StickAction
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.engine.StickmanRenderer

@Composable
fun StickmanVideoCanvas(
    video: StickmanVideo,
    timeSeconds: Float,
    showSubtitles: Boolean,
    showWatermark: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { StickmanRenderer() }
    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            renderer.renderFrame(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt(),
                height = size.height.toInt(),
                video = video,
                timeSeconds = timeSeconds,
                showSubtitles = showSubtitles,
                showWatermark = showWatermark,
            )
        }
    }
}

@Composable
fun StickmanStylePreviewCanvas(
    style: StickmanStyle,
    action: StickAction,
    environment: EnvironmentType,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { StickmanRenderer() }
    var animTime by remember { mutableFloatStateOf(1.2f) }

    LaunchedEffect(isSelected) {
        if (!isSelected) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTime += dt
                }
                lastNanos = nanos
            }
        }
    }

    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            renderer.renderStylePreview(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt(),
                height = size.height.toInt(),
                style = style,
                timeSeconds = animTime,
                action = action,
                environment = environment,
            )
        }
    }
}

@Composable
fun StickmanLoadingCanvas(
    style: StickmanStyle,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { StickmanRenderer() }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTime += dt
                }
                lastNanos = nanos
            }
        }
    }

    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            renderer.renderStylePreview(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt(),
                height = size.height.toInt(),
                style = style,
                timeSeconds = animTime,
                action = StickAction.RUN,
                environment = EnvironmentType.STAGE,
            )
        }
    }
}
