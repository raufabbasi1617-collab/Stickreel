package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.CameraMove
import com.example.data.model.EnvironmentType
import com.example.data.model.PropType
import com.example.data.model.SceneProp
import com.example.data.model.StickAccessory
import com.example.data.model.StickAction
import com.example.data.model.StickCharacter
import com.example.data.model.StickExpression
import com.example.data.model.StickScene
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.TimeOfDay
import com.example.data.model.TransitionType
import com.example.data.model.WeatherType
import kotlin.math.sin

class StickmanRenderer {
    private val envDrawer = StickmanEnvironmentDrawer()
    private val figureDrawer = StickmanFigureDrawer()
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    private val pillRect = RectF()

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        video: StickmanVideo,
        timeSeconds: Float,
        showSubtitles: Boolean = true,
        showWatermark: Boolean = true,
    ) {
        if (width <= 0 || height <= 0 || video.scenes.isEmpty()) return
        val w = width.toFloat()
        val h = height.toFloat()
        val (scene, localProgress) = video.sceneAtTime(timeSeconds)
        val localTimeSec = localProgress * scene.durationSeconds
        val groundY = h * 0.78f

        // Compute dynamic camera transform
        val (camScale, camTx, camTy) = computeCamera(scene.cameraMove, localProgress, localTimeSec, w, h)

        canvas.save()
        canvas.clipRect(0f, 0f, w, h)
        canvas.save()
        canvas.translate(w / 2f + camTx, h / 2f + camTy)
        canvas.scale(camScale, camScale)
        canvas.translate(-w / 2f, -h / 2f)

        // 1. Backdrop + parallax environment
        envDrawer.drawBackdrop(
            canvas = canvas,
            width = w,
            height = h,
            groundY = groundY,
            style = video.style,
            environment = scene.environment,
            timeOfDay = scene.timeOfDay,
            localTimeSec = localTimeSec,
            cameraPanX = camTx,
        )

        // 2. Scene props
        scene.props.forEach { prop ->
            envDrawer.drawProp(canvas, prop, w, h, groundY, video.style, localTimeSec)
        }

        // 3. Articulated Stickman cast
        scene.characters.forEachIndexed { idx, character ->
            figureDrawer.drawCharacter(
                canvas = canvas,
                character = character,
                canvasWidth = w,
                canvasHeight = h,
                groundY = groundY,
                style = video.style,
                sceneProgress = localProgress,
                localTimeSec = localTimeSec,
                indexOffset = idx,
            )
        }

        // 4. Deterministic Weather & Particles
        envDrawer.drawWeather(canvas, w, h, scene.weather, video.style.accent(), timeSeconds)

        canvas.restore()

        // 5. Scene transition effect
        drawTransitionOverlay(canvas, w, h, scene.transition, localProgress, scene.durationSeconds, video.style)

        // 6. Opening title badge on first 2.6 seconds of video
        if (timeSeconds < 2.6f) {
            val alpha = when {
                timeSeconds < 0.4f -> timeSeconds / 0.4f
                timeSeconds > 2.0f -> (2.6f - timeSeconds) / 0.6f
                else -> 1f
            }.coerceIn(0f, 1f)
            drawTitleCard(canvas, w, h, video.title, video.style, alpha)
        }

        // 7. Crisp narration subtitles
        if (showSubtitles && scene.narration.isNotBlank()) {
            drawSubtitle(canvas, w, h, scene.narration)
        }

        // 8. Tasteful corner watermark
        if (showWatermark) {
            drawWatermark(canvas, w, h, video.style)
        }

        canvas.restore()
    }

    /** Draws a compact animated preview for style cards or thumbnails. */
    fun renderStylePreview(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: StickmanStyle,
        timeSeconds: Float,
        action: StickAction = StickAction.RUN,
        environment: EnvironmentType = EnvironmentType.CITY,
    ) {
        if (width <= 0 || height <= 0) return
        val w = width.toFloat()
        val h = height.toFloat()
        val groundY = h * 0.78f
        canvas.save()
        canvas.clipRect(0f, 0f, w, h)
        envDrawer.drawBackdrop(
            canvas = canvas,
            width = w,
            height = h,
            groundY = groundY,
            style = style,
            environment = environment,
            timeOfDay = if (style.isDark) TimeOfDay.NIGHT else TimeOfDay.DAY,
            localTimeSec = timeSeconds,
            cameraPanX = sin(timeSeconds * 0.8f) * w * 0.04f,
        )
        envDrawer.drawProp(
            canvas = canvas,
            prop = SceneProp(PropType.STAR_BURST, 0.78f, 0.30f, 0.65f, style.accentHex),
            width = w,
            height = h,
            groundY = groundY,
            style = style,
            timeSec = timeSeconds,
        )
        val previewChar = StickCharacter(
            name = "Hero",
            colorHex = style.linePrimaryHex,
            accessory = StickAccessory.CAPE,
            startX = 0.45f,
            endX = 0.45f,
            facingRight = true,
            scale = 1.05f,
            action = action,
            expression = StickExpression.HAPPY,
            speed = 1.1f,
        )
        figureDrawer.drawCharacter(canvas, previewChar, w, h, groundY, style, 0.5f, timeSeconds, 0)
        canvas.restore()
    }

    private fun computeCamera(
        move: CameraMove,
        localProgress: Float,
        localTimeSec: Float,
        width: Float,
        height: Float,
    ): Triple<Float, Float, Float> {
        val p = localProgress.coerceIn(0f, 1f)
        val eased = p * p * (3f - 2f * p)
        return when (move) {
            CameraMove.STATIC -> Triple(1.0f, 0f, 0f)
            CameraMove.PAN_LEFT -> Triple(1.08f, (0.5f - eased) * width * 0.08f, 0f)
            CameraMove.PAN_RIGHT -> Triple(1.08f, (eased - 0.5f) * width * 0.08f, 0f)
            CameraMove.ZOOM_IN -> Triple(1.0f + eased * 0.14f, 0f, -eased * height * 0.02f)
            CameraMove.ZOOM_OUT -> Triple(1.14f - eased * 0.14f, 0f, 0f)
            CameraMove.SHAKE -> Triple(
                1.04f,
                sin(localTimeSec * 42f) * width * 0.009f,
                sin(localTimeSec * 37f + 1f) * height * 0.009f,
            )
            CameraMove.TRACKING -> Triple(1.06f, sin(p * Math.PI.toFloat()) * width * 0.05f, 0f)
        }
    }

    private fun drawTransitionOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        transition: TransitionType,
        localProgress: Float,
        durationSec: Float,
        style: StickmanStyle,
    ) {
        val elapsedInScene = localProgress * durationSec
        val remaining = (1f - localProgress) * durationSec
        val edge = 0.35f
        val alpha = when {
            elapsedInScene < edge -> 1f - (elapsedInScene / edge)
            remaining < edge -> 1f - (remaining / edge)
            else -> 0f
        }.coerceIn(0f, 1f)

        if (alpha <= 0.01f) return
        when (transition) {
            TransitionType.CUT -> Unit
            TransitionType.FADE -> {
                overlayPaint.style = Paint.Style.FILL
                overlayPaint.color = Color.argb((alpha * 220).toInt(), 10, 12, 18)
                canvas.drawRect(0f, 0f, w, h, overlayPaint)
            }
            TransitionType.FLASH -> {
                overlayPaint.style = Paint.Style.FILL
                overlayPaint.color = Color.argb((alpha * 210).toInt(), 255, 250, 240)
                canvas.drawRect(0f, 0f, w, h, overlayPaint)
            }
            TransitionType.WIPE -> {
                overlayPaint.style = Paint.Style.FILL
                overlayPaint.color = style.accent()
                val wipeW = w * alpha
                canvas.drawRect(0f, 0f, wipeW, h, overlayPaint)
            }
        }
    }

    private fun drawTitleCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        title: String,
        style: StickmanStyle,
        alpha: Float,
    ) {
        titlePaint.textSize = (w.coerceAtMost(h) * 0.058f).coerceIn(18f, 52f)
        titlePaint.color = if (style.isDark) Color.WHITE else Color.parseColor("#14151A")
        titlePaint.alpha = (alpha * 255).toInt()
        val textW = titlePaint.measureText(title).coerceAtLeast(w * 0.25f)
        val padX = w * 0.036f
        val padY = h * 0.018f
        val cx = w / 2f
        val cy = h * 0.17f
        pillRect.set(
            cx - textW / 2f - padX,
            cy - titlePaint.textSize * 0.9f - padY,
            cx + textW / 2f + padX,
            cy + titlePaint.textSize * 0.35f + padY,
        )
        overlayPaint.style = Paint.Style.FILL
        overlayPaint.color = if (style.isDark) {
            Color.argb((alpha * 185).toInt(), 12, 14, 20)
        } else {
            Color.argb((alpha * 215).toInt(), 250, 246, 239)
        }
        canvas.drawRoundRect(pillRect, h * 0.028f, h * 0.028f, overlayPaint)
        canvas.drawText(title, cx, cy, titlePaint)
    }

    @Suppress("DEPRECATION")
    private fun drawSubtitle(canvas: Canvas, w: Float, h: Float, narration: String) {
        val textSize = (w.coerceAtMost(h) * 0.038f).coerceIn(12f, 34f)
        subtitlePaint.textSize = textSize
        val maxTextW = (w * 0.84f).toInt().coerceAtLeast(80)
        val layout = StaticLayout.Builder
            .obtain(narration, 0, narration.length, subtitlePaint, maxTextW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(2f, 1.12f)
            .setMaxLines(2)
            .build()

        val padX = w * 0.028f
        val padY = h * 0.015f
        val boxW = maxTextW.toFloat() + padX * 2f
        val boxH = layout.height.toFloat() + padY * 2f
        val left = (w - boxW) / 2f
        val bottom = h * 0.95f
        val top = bottom - boxH

        overlayPaint.style = Paint.Style.FILL
        overlayPaint.color = Color.argb(182, 11, 13, 18)
        pillRect.set(left, top, left + boxW, bottom)
        canvas.drawRoundRect(pillRect, h * 0.022f, h * 0.022f, overlayPaint)

        canvas.save()
        canvas.translate((w - maxTextW) / 2f, top + padY)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawWatermark(canvas: Canvas, w: Float, h: Float, style: StickmanStyle) {
        val textSize = (w.coerceAtMost(h) * 0.024f).coerceIn(9f, 22f)
        badgePaint.textSize = textSize
        badgePaint.color = if (style.isDark) Color.argb(165, 250, 246, 239) else Color.argb(175, 20, 21, 26)
        val label = "STICKREEL"
        val tw = badgePaint.measureText(label)
        val x = w - tw - w * 0.03f
        val y = h * 0.065f
        canvas.drawText(label, x, y, badgePaint)
    }
}
