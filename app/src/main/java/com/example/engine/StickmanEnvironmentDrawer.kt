package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.EnvironmentType
import com.example.data.model.PropType
import com.example.data.model.SceneProp
import com.example.data.model.StickmanStyle
import com.example.data.model.TimeOfDay
import com.example.data.model.WeatherType
import com.example.data.model.parseHexColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal class StickmanEnvironmentDrawer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rectF = RectF()

    fun drawBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        groundY: Float,
        style: StickmanStyle,
        environment: EnvironmentType,
        timeOfDay: TimeOfDay,
        localTimeSec: Float,
        cameraPanX: Float,
    ) {
        val (topColor, bottomColor) = resolveSkyColors(style, timeOfDay)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, 0f, groundY, topColor, bottomColor, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // Blueprint / Neon drafting grid
        val gridHex = style.gridColor()
        if (gridHex != null) {
            strokePaint.color = adjustAlpha(gridHex, 0.35f)
            strokePaint.strokeWidth = (width / 640f).coerceAtLeast(1f)
            val step = (width.coerceAtMost(height) / 14f).coerceAtLeast(24f)
            val offsetX = (cameraPanX * 0.25f) % step
            var x = offsetX
            while (x < width) {
                canvas.drawLine(x, 0f, x, height, strokePaint)
                x += step
            }
            var y = 0f
            while (y < height) {
                canvas.drawLine(0f, y, width, y, strokePaint)
                y += step
            }
        }

        // Celestial body
        drawSkyBody(canvas, width, height, style, timeOfDay, localTimeSec)

        // Parallax skyline / environment silhouettes
        val lineSec = style.lineSecondary()
        val accent = style.accent()
        val envFill = blendColors(bottomColor, style.ground(), 0.55f)
        val envAlpha = if (style.isDark) 0.65f else 0.32f
        val parallax = cameraPanX * 0.35f

        when (environment) {
            EnvironmentType.CITY, EnvironmentType.STREET -> drawCitySilhouette(canvas, width, groundY, envFill, lineSec, accent, parallax, style.isDark, localTimeSec)
            EnvironmentType.MOUNTAIN -> drawMountainSilhouette(canvas, width, groundY, envFill, lineSec, parallax)
            EnvironmentType.FOREST -> drawForestSilhouette(canvas, width, groundY, envFill, lineSec, parallax)
            EnvironmentType.DOJO -> drawDojoSilhouette(canvas, width, groundY, envFill, lineSec, accent)
            EnvironmentType.SPACE -> drawSpaceBackdrop(canvas, width, groundY, accent, localTimeSec)
            EnvironmentType.STAGE, EnvironmentType.ARENA -> drawStageSpotlights(canvas, width, groundY, accent, lineSec, localTimeSec)
            EnvironmentType.CLASSROOM, EnvironmentType.OFFICE, EnvironmentType.LAB -> drawInteriorBackdrop(canvas, width, groundY, environment, lineSec, accent, style.isDark)
            EnvironmentType.VOID -> drawVoidRings(canvas, width, groundY, accent, lineSec, localTimeSec, envAlpha)
        }

        // Ground plane
        paint.style = Paint.Style.FILL
        paint.color = style.ground()
        canvas.drawRect(0f, groundY, width, height, paint)

        // Crisp ground horizon line
        strokePaint.color = style.linePrimary()
        strokePaint.strokeWidth = (height * 0.006f).coerceIn(2f, 5f)
        canvas.drawLine(-width * 0.2f, groundY, width * 1.2f, groundY, strokePaint)

        // Subtle ground texture lines (road dashes / dojo planks / studio horizon ticks)
        strokePaint.color = adjustAlpha(style.lineSecondary(), 0.32f)
        strokePaint.strokeWidth = (height * 0.003f).coerceAtLeast(1.5f)
        if (environment == EnvironmentType.STREET) {
            val dashW = width * 0.07f
            val dashGap = width * 0.06f
            val dashY = groundY + (height - groundY) * 0.28f
            var dx = ((cameraPanX * 0.8f) % (dashW + dashGap)) - dashW
            while (dx < width + dashW) {
                canvas.drawLine(dx, dashY, dx + dashW, dashY, strokePaint)
                dx += dashW + dashGap
            }
        } else {
            val floorLineY = groundY + (height - groundY) * 0.34f
            canvas.drawLine(0f, floorLineY, width, floorLineY, strokePaint)
            val cols = 8
            for (i in 0..cols) {
                val tx = width * (i / cols.toFloat())
                val spread = (tx - width / 2f) * 1.38f + width / 2f
                canvas.drawLine(tx, groundY, spread, height, strokePaint)
            }
        }
    }

    private fun resolveSkyColors(style: StickmanStyle, timeOfDay: TimeOfDay): Pair<Int, Int> {
        return when (style) {
            StickmanStyle.BLUEPRINT, StickmanStyle.NEON_CYBER -> style.skyTop() to style.skyBottom()
            StickmanStyle.CINEMA_NOIR -> {
                val tint = when (timeOfDay) {
                    TimeOfDay.DAWN -> Color.parseColor("#2A2229")
                    TimeOfDay.SUNSET -> Color.parseColor("#322024")
                    TimeOfDay.NIGHT -> Color.parseColor("#11131A")
                    TimeOfDay.DAY -> style.skyTop()
                }
                tint to style.skyBottom()
            }
            StickmanStyle.SUNSET_WARM -> when (timeOfDay) {
                TimeOfDay.NIGHT -> Color.parseColor("#1B1733") to Color.parseColor("#472C4F")
                TimeOfDay.DAY -> Color.parseColor("#543252") to Color.parseColor("#F19B58")
                else -> style.skyTop() to style.skyBottom()
            }
            StickmanStyle.PAPER_INK, StickmanStyle.COMIC_POP -> when (timeOfDay) {
                TimeOfDay.NIGHT -> blendColors(style.skyTop(), Color.parseColor("#1B243B"), 0.55f) to
                    blendColors(style.skyBottom(), Color.parseColor("#2A3552"), 0.45f)
                TimeOfDay.SUNSET -> blendColors(style.skyTop(), Color.parseColor("#FF9E70"), 0.35f) to
                    blendColors(style.skyBottom(), Color.parseColor("#FFD2A0"), 0.4f)
                TimeOfDay.DAWN -> blendColors(style.skyTop(), Color.parseColor("#FFE4E8"), 0.3f) to style.skyBottom()
                TimeOfDay.DAY -> style.skyTop() to style.skyBottom()
            }
        }
    }

    private fun drawSkyBody(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: StickmanStyle,
        timeOfDay: TimeOfDay,
        timeSec: Float,
    ) {
        val radius = width.coerceAtMost(height) * 0.068f
        val cx = width * 0.80f
        val cy = if (timeOfDay == TimeOfDay.SUNSET || timeOfDay == TimeOfDay.DAWN) height * 0.34f else height * 0.19f
        val glowColor = when (timeOfDay) {
            TimeOfDay.NIGHT -> Color.parseColor("#DCEBFF")
            TimeOfDay.SUNSET -> Color.parseColor("#FF8E4D")
            TimeOfDay.DAWN -> Color.parseColor("#FFB4A2")
            TimeOfDay.DAY -> style.accent()
        }

        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, radius * 2.8f,
            intArrayOf(adjustAlpha(glowColor, 0.38f), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * 2.8f, paint)
        paint.shader = null

        paint.color = if (timeOfDay == TimeOfDay.NIGHT) Color.parseColor("#F5F8FF") else adjustAlpha(glowColor, 0.9f)
        canvas.drawCircle(cx, cy, radius, paint)

        if (timeOfDay == TimeOfDay.NIGHT) {
            paint.color = resolveSkyColors(style, timeOfDay).first
            canvas.drawCircle(cx + radius * 0.36f, cy - radius * 0.12f, radius * 0.78f, paint)
            // Twinkling stars
            for (i in 0 until 22) {
                val sx = pseudoRand(i * 17 + 3) * width
                val sy = pseudoRand(i * 29 + 7) * height * 0.56f
                val twinkle = 0.45f + 0.55f * sin(timeSec * 2.6f + i * 1.3f)
                paint.color = adjustAlpha(Color.WHITE, twinkle * 0.75f)
                canvas.drawCircle(sx, sy, (width / 420f) * (1f + pseudoRand(i) * 1.2f), paint)
            }
        }
    }

    private fun drawCitySilhouette(
        canvas: Canvas,
        width: Float,
        groundY: Float,
        fill: Int,
        line: Int,
        accent: Int,
        parallax: Float,
        isDark: Boolean,
        timeSec: Float,
    ) {
        val count = 11
        val bW = width / count * 1.05f
        for (i in -1..count) {
            val hFactor = 0.16f + pseudoRand(i * 31 + 11) * 0.34f
            val bH = groundY * hFactor
            val left = i * bW + (parallax % bW)
            val top = groundY - bH
            paint.style = Paint.Style.FILL
            paint.color = adjustAlpha(fill, 0.8f)
            canvas.drawRect(left, top, left + bW - 6f, groundY, paint)
            strokePaint.color = adjustAlpha(line, 0.45f)
            strokePaint.strokeWidth = 2f
            canvas.drawRect(left, top, left + bW - 6f, groundY, strokePaint)

            // Lit windows
            if (isDark) {
                val rows = (bH / 26f).toInt().coerceIn(2, 6)
                for (r in 0 until rows) {
                    for (c in 0 until 2) {
                        val hash = pseudoRand(i * 19 + r * 7 + c * 3)
                        if (hash > 0.35f) {
                            val flicker = if (hash > 0.88f) 0.5f + 0.5f * sin(timeSec * 3f + i) else 0.72f
                            paint.color = adjustAlpha(accent, flicker * 0.42f)
                            val wx = left + 10f + c * (bW * 0.36f)
                            val wy = top + 12f + r * 24f
                            if (wy + 10f < groundY) {
                                canvas.drawRect(wx, wy, wx + bW * 0.2f, wy + 10f, paint)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun drawMountainSilhouette(canvas: Canvas, width: Float, groundY: Float, fill: Int, line: Int, parallax: Float) {
        path.reset()
        path.moveTo(-width * 0.2f, groundY)
        val peaks = 6
        for (i in 0..peaks) {
            val px = (i.toFloat() / peaks) * width * 1.4f - width * 0.2f + parallax * 0.4f
            val py = groundY - groundY * (0.28f + pseudoRand(i * 13 + 5) * 0.32f)
            path.lineTo(px, py)
        }
        path.lineTo(width * 1.3f, groundY)
        path.close()
        paint.style = Paint.Style.FILL
        paint.color = adjustAlpha(fill, 0.75f)
        canvas.drawPath(path, paint)
        strokePaint.color = adjustAlpha(line, 0.45f)
        strokePaint.strokeWidth = 2.5f
        canvas.drawPath(path, strokePaint)
    }

    private fun drawForestSilhouette(canvas: Canvas, width: Float, groundY: Float, fill: Int, line: Int, parallax: Float) {
        val count = 12
        for (i in 0 until count) {
            val x = (i / count.toFloat()) * width + (parallax % (width / 6f))
            val h = groundY * (0.20f + pseudoRand(i * 23 + 2) * 0.24f)
            val w = width * 0.055f
            path.reset()
            path.moveTo(x, groundY - h)
            path.lineTo(x - w, groundY)
            path.lineTo(x + w, groundY)
            path.close()
            paint.style = Paint.Style.FILL
            paint.color = adjustAlpha(fill, 0.78f)
            canvas.drawPath(path, paint)
            strokePaint.color = adjustAlpha(line, 0.4f)
            strokePaint.strokeWidth = 2f
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawDojoSilhouette(canvas: Canvas, width: Float, groundY: Float, fill: Int, line: Int, accent: Int) {
        val cx = width * 0.5f
        val baseW = width * 0.56f
        val wallH = groundY * 0.42f
        paint.style = Paint.Style.FILL
        paint.color = adjustAlpha(fill, 0.65f)
        canvas.drawRect(cx - baseW / 2f, groundY - wallH, cx + baseW / 2f, groundY, paint)
        strokePaint.color = adjustAlpha(line, 0.55f)
        strokePaint.strokeWidth = 3f
        canvas.drawRect(cx - baseW / 2f, groundY - wallH, cx + baseW / 2f, groundY, strokePaint)
        // Shoji lattice lines
        for (i in 1..5) {
            val lx = cx - baseW / 2f + baseW * (i / 6f)
            canvas.drawLine(lx, groundY - wallH, lx, groundY, strokePaint)
        }
        // Pagoda curved roof
        path.reset()
        path.moveTo(cx - baseW * 0.68f, groundY - wallH + 4f)
        path.quadTo(cx, groundY - wallH - wallH * 0.55f, cx + baseW * 0.68f, groundY - wallH + 4f)
        path.close()
        paint.color = adjustAlpha(accent, 0.35f)
        canvas.drawPath(path, paint)
        strokePaint.color = accent
        canvas.drawPath(path, strokePaint)
    }

    private fun drawSpaceBackdrop(canvas: Canvas, width: Float, groundY: Float, accent: Int, timeSec: Float) {
        for (i in 0 until 32) {
            val sx = pseudoRand(i * 41 + 5) * width
            val sy = pseudoRand(i * 19 + 9) * groundY * 0.95f
            val twinkle = 0.35f + 0.65f * sin(timeSec * 2.2f + i * 0.9f)
            paint.style = Paint.Style.FILL
            paint.color = adjustAlpha(if (i % 5 == 0) accent else Color.WHITE, twinkle * 0.85f)
            canvas.drawCircle(sx, sy, (width / 480f) * (1.2f + pseudoRand(i) * 2.2f), paint)
        }
        // Distant ringed planet
        val px = width * 0.22f
        val py = groundY * 0.32f
        val pr = width.coerceAtMost(groundY) * 0.09f
        paint.color = adjustAlpha(accent, 0.38f)
        canvas.drawCircle(px, py, pr, paint)
        strokePaint.color = adjustAlpha(Color.WHITE, 0.5f)
        strokePaint.strokeWidth = 2.5f
        rectF.set(px - pr * 1.6f, py - pr * 0.35f, px + pr * 1.6f, py + pr * 0.35f)
        canvas.drawOval(rectF, strokePaint)
    }

    private fun drawStageSpotlights(canvas: Canvas, width: Float, groundY: Float, accent: Int, line: Int, timeSec: Float) {
        val sway = sin(timeSec * 1.4f) * width * 0.08f
        listOf(width * 0.22f, width * 0.78f).forEachIndexed { idx, sx ->
            path.reset()
            path.moveTo(sx, 0f)
            val target = width * (if (idx == 0) 0.42f else 0.58f) + if (idx == 0) sway else -sway
            path.lineTo(target - width * 0.14f, groundY)
            path.lineTo(target + width * 0.14f, groundY)
            path.close()
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(
                sx, 0f, target, groundY,
                adjustAlpha(if (idx == 0) accent else line, 0.26f),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(path, paint)
            paint.shader = null
        }
    }

    private fun drawInteriorBackdrop(
        canvas: Canvas,
        width: Float,
        groundY: Float,
        env: EnvironmentType,
        line: Int,
        accent: Int,
        isDark: Boolean,
    ) {
        strokePaint.color = adjustAlpha(line, 0.36f)
        strokePaint.strokeWidth = 2.5f
        if (env == EnvironmentType.CLASSROOM) {
            rectF.set(width * 0.18f, groundY * 0.20f, width * 0.66f, groundY * 0.64f)
            paint.color = if (isDark) Color.parseColor("#1D3229") else Color.parseColor("#2A4C3C")
            canvas.drawRoundRect(rectF, 12f, 12f, paint)
            canvas.drawRoundRect(rectF, 12f, 12f, strokePaint)
            // Chalk scribbles
            strokePaint.color = adjustAlpha(Color.WHITE, 0.5f)
            canvas.drawLine(width * 0.24f, groundY * 0.34f, width * 0.52f, groundY * 0.34f, strokePaint)
            canvas.drawLine(width * 0.24f, groundY * 0.45f, width * 0.46f, groundY * 0.45f, strokePaint)
        } else {
            // Tall studio / lab / office windows
            for (i in 0..2) {
                val wx = width * (0.14f + i * 0.28f)
                rectF.set(wx, groundY * 0.18f, wx + width * 0.18f, groundY * 0.72f)
                paint.color = adjustAlpha(if (env == EnvironmentType.LAB) accent else line, 0.10f)
                canvas.drawRoundRect(rectF, 10f, 10f, paint)
                canvas.drawRoundRect(rectF, 10f, 10f, strokePaint)
                canvas.drawLine(wx, groundY * 0.45f, wx + width * 0.18f, groundY * 0.45f, strokePaint)
            }
        }
    }

    private fun drawVoidRings(canvas: Canvas, width: Float, groundY: Float, accent: Int, line: Int, timeSec: Float, alpha: Float) {
        val cx = width * 0.5f
        val cy = groundY * 0.56f
        val baseR = width.coerceAtMost(groundY) * 0.22f
        for (i in 0..3) {
            val r = baseR * (0.7f + i * 0.55f) + sin(timeSec * 1.5f + i) * 8f
            strokePaint.color = adjustAlpha(if (i % 2 == 0) accent else line, alpha * (0.65f - i * 0.12f))
            strokePaint.strokeWidth = 2.5f
            canvas.drawCircle(cx, cy, r, strokePaint)
        }
    }

    fun drawProp(
        canvas: Canvas,
        prop: SceneProp,
        width: Float,
        height: Float,
        groundY: Float,
        style: StickmanStyle,
        timeSec: Float,
    ) {
        val cx = prop.x * width
        val baseSize = (width.coerceAtMost(height) * 0.11f) * prop.scale
        val groundAnchored = prop.type in setOf(
            PropType.TREE, PropType.CAR, PropType.ROCK, PropType.DESK, PropType.DOOR,
            PropType.BUILDING, PropType.LAMP, PropType.FLAG, PropType.FIRE, PropType.TABLE,
            PropType.TROPHY, PropType.SIGNPOST, PropType.PORTAL,
        )
        val cy = if (groundAnchored) groundY else prop.y * height
        val propColor = parseHexColor(prop.colorHex, style.accent())
        val lineColor = style.linePrimary()
        val s = baseSize

        strokePaint.color = lineColor
        strokePaint.strokeWidth = (s * 0.065f).coerceIn(2f, 6f)
        paint.style = Paint.Style.FILL

        when (prop.type) {
            PropType.TREE -> {
                strokePaint.strokeWidth = (s * 0.10f).coerceAtLeast(3f)
                canvas.drawLine(cx, cy, cx, cy - s * 1.15f, strokePaint)
                paint.color = adjustAlpha(propColor, 0.85f)
                canvas.drawCircle(cx, cy - s * 1.35f, s * 0.52f, paint)
                canvas.drawCircle(cx - s * 0.34f, cy - s * 1.15f, s * 0.34f, paint)
                canvas.drawCircle(cx + s * 0.34f, cy - s * 1.15f, s * 0.34f, paint)
                strokePaint.strokeWidth = (s * 0.05f).coerceAtLeast(2f)
                canvas.drawCircle(cx, cy - s * 1.35f, s * 0.52f, strokePaint)
            }
            PropType.CAR -> {
                val bob = sin(timeSec * 14f) * (s * 0.015f)
                paint.color = propColor
                rectF.set(cx - s * 0.95f, cy - s * 0.56f + bob, cx + s * 0.95f, cy - s * 0.18f + bob)
                canvas.drawRoundRect(rectF, s * 0.1f, s * 0.1f, paint)
                canvas.drawRoundRect(rectF, s * 0.1f, s * 0.1f, strokePaint)
                path.reset()
                path.moveTo(cx - s * 0.55f, cy - s * 0.56f + bob)
                path.lineTo(cx - s * 0.30f, cy - s * 0.94f + bob)
                path.lineTo(cx + s * 0.36f, cy - s * 0.94f + bob)
                path.lineTo(cx + s * 0.58f, cy - s * 0.56f + bob)
                path.close()
                canvas.drawPath(path, paint)
                canvas.drawPath(path, strokePaint)
                paint.color = Color.parseColor("#181A20")
                canvas.drawCircle(cx - s * 0.52f, cy - s * 0.16f, s * 0.19f, paint)
                canvas.drawCircle(cx + s * 0.52f, cy - s * 0.16f, s * 0.19f, paint)
                paint.color = style.skyTop()
                canvas.drawCircle(cx - s * 0.52f, cy - s * 0.16f, s * 0.08f, paint)
                canvas.drawCircle(cx + s * 0.52f, cy - s * 0.16f, s * 0.08f, paint)
            }
            PropType.ROCK -> {
                path.reset()
                path.moveTo(cx - s * 0.58f, cy)
                path.lineTo(cx - s * 0.35f, cy - s * 0.45f)
                path.lineTo(cx + s * 0.18f, cy - s * 0.52f)
                path.lineTo(cx + s * 0.6f, cy)
                path.close()
                paint.color = adjustAlpha(style.lineSecondary(), 0.5f)
                canvas.drawPath(path, paint)
                canvas.drawPath(path, strokePaint)
            }
            PropType.DESK, PropType.TABLE -> {
                val topY = cy - s * 0.62f
                paint.color = adjustAlpha(propColor, 0.8f)
                canvas.drawRect(cx - s * 0.72f, topY, cx + s * 0.72f, topY + s * 0.12f, paint)
                canvas.drawRect(cx - s * 0.72f, topY, cx + s * 0.72f, topY + s * 0.12f, strokePaint)
                canvas.drawLine(cx - s * 0.58f, topY + s * 0.12f, cx - s * 0.58f, cy, strokePaint)
                canvas.drawLine(cx + s * 0.58f, topY + s * 0.12f, cx + s * 0.58f, cy, strokePaint)
            }
            PropType.LAPTOP -> {
                val ly = cy - s * 0.15f
                paint.color = adjustAlpha(style.lineSecondary(), 0.9f)
                canvas.drawLine(cx - s * 0.38f, ly, cx + s * 0.38f, ly, strokePaint)
                path.reset()
                path.moveTo(cx - s * 0.28f, ly)
                path.lineTo(cx - s * 0.36f, ly - s * 0.48f)
                path.lineTo(cx + s * 0.28f, ly - s * 0.48f)
                path.lineTo(cx + s * 0.22f, ly)
                path.close()
                paint.color = adjustAlpha(propColor, 0.65f)
                canvas.drawPath(path, paint)
                canvas.drawPath(path, strokePaint)
            }
            PropType.DOOR -> {
                rectF.set(cx - s * 0.42f, cy - s * 1.45f, cx + s * 0.42f, cy)
                paint.color = adjustAlpha(propColor, 0.55f)
                canvas.drawRoundRect(rectF, s * 0.08f, s * 0.08f, paint)
                canvas.drawRoundRect(rectF, s * 0.08f, s * 0.08f, strokePaint)
                paint.color = style.linePrimary()
                canvas.drawCircle(cx + s * 0.22f, cy - s * 0.7f, s * 0.06f, paint)
            }
            PropType.LAMP -> {
                canvas.drawLine(cx, cy, cx, cy - s * 1.75f, strokePaint)
                canvas.drawLine(cx, cy - s * 1.75f, cx + s * 0.36f, cy - s * 1.75f, strokePaint)
                paint.shader = RadialGradient(
                    cx + s * 0.36f, cy - s * 1.62f, s * 0.85f,
                    intArrayOf(adjustAlpha(Color.parseColor("#FFD166"), 0.55f), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(cx + s * 0.36f, cy - s * 1.62f, s * 0.85f, paint)
                paint.shader = null
                paint.color = Color.parseColor("#FFE484")
                canvas.drawCircle(cx + s * 0.36f, cy - s * 1.68f, s * 0.14f, paint)
            }
            PropType.FLAG -> {
                canvas.drawLine(cx, cy, cx, cy - s * 1.6f, strokePaint)
                val wave = sin(timeSec * 6f) * s * 0.12f
                path.reset()
                path.moveTo(cx, cy - s * 1.56f)
                path.quadTo(cx + s * 0.38f, cy - s * 1.62f + wave, cx + s * 0.78f, cy - s * 1.44f - wave)
                path.lineTo(cx + s * 0.78f, cy - s * 1.05f - wave)
                path.quadTo(cx + s * 0.38f, cy - s * 1.18f + wave, cx, cy - s * 1.10f)
                path.close()
                paint.color = propColor
                canvas.drawPath(path, paint)
                canvas.drawPath(path, strokePaint)
            }
            PropType.TROPHY -> {
                paint.color = Color.parseColor("#FFD166")
                rectF.set(cx - s * 0.32f, cy - s * 0.96f, cx + s * 0.32f, cy - s * 0.36f)
                canvas.drawRoundRect(rectF, s * 0.14f, s * 0.14f, paint)
                canvas.drawRoundRect(rectF, s * 0.14f, s * 0.14f, strokePaint)
                canvas.drawLine(cx, cy - s * 0.36f, cx, cy - s * 0.12f, strokePaint)
                canvas.drawRect(cx - s * 0.28f, cy - s * 0.16f, cx + s * 0.28f, cy, paint)
                canvas.drawRect(cx - s * 0.28f, cy - s * 0.16f, cx + s * 0.28f, cy, strokePaint)
            }
            PropType.PORTAL -> {
                val pulse = 1f + 0.08f * sin(timeSec * 5f)
                val rx = s * 0.45f * pulse
                val ry = s * 0.88f * pulse
                paint.shader = RadialGradient(
                    cx, cy - ry, ry * 1.25f,
                    intArrayOf(adjustAlpha(propColor, 0.85f), adjustAlpha(style.lineSecondary(), 0.25f), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
                )
                rectF.set(cx - rx * 1.3f, cy - ry * 2.15f, cx + rx * 1.3f, cy + ry * 0.15f)
                canvas.drawOval(rectF, paint)
                paint.shader = null
                strokePaint.color = propColor
                strokePaint.strokeWidth = (s * 0.09f).coerceAtLeast(3f)
                rectF.set(cx - rx, cy - ry * 2f, cx + rx, cy)
                canvas.drawOval(rectF, strokePaint)
            }
            PropType.FIRE -> {
                val flicker = sin(timeSec * 16f) * s * 0.12f
                path.reset()
                path.moveTo(cx - s * 0.34f, cy)
                path.quadTo(cx - s * 0.40f, cy - s * 0.6f, cx + flicker, cy - s * 1.05f)
                path.quadTo(cx + s * 0.40f, cy - s * 0.58f, cx + s * 0.34f, cy)
                path.close()
                paint.color = Color.parseColor("#FF5722")
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(cx - s * 0.18f, cy)
                path.quadTo(cx, cy - s * 0.72f + flicker, cx + s * 0.18f, cy)
                path.close()
                paint.color = Color.parseColor("#FFD166")
                canvas.drawPath(path, paint)
            }
            PropType.EXPLOSION, PropType.STAR_BURST -> {
                val pulse = 0.85f + 0.22f * sin(timeSec * 12f)
                val spikes = 10
                path.reset()
                for (i in 0 until spikes * 2) {
                    val angle = i * PI / spikes
                    val rad = (if (i % 2 == 0) s * 0.85f else s * 0.36f) * pulse
                    val px = cx + cos(angle).toFloat() * rad
                    val py = cy + sin(angle).toFloat() * rad
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                paint.color = adjustAlpha(propColor, 0.88f)
                canvas.drawPath(path, paint)
                canvas.drawPath(path, strokePaint)
            }
            PropType.LIGHTNING -> {
                val flash = 0.5f + 0.5f * sin(timeSec * 22f)
                if (flash > 0.25f) {
                    path.reset()
                    path.moveTo(cx + s * 0.12f, cy - s * 1.2f)
                    path.lineTo(cx - s * 0.24f, cy - s * 0.3f)
                    path.lineTo(cx + s * 0.08f, cy - s * 0.3f)
                    path.lineTo(cx - s * 0.16f, cy + s * 0.8f)
                    strokePaint.color = adjustAlpha(Color.parseColor("#FFE45E"), flash)
                    strokePaint.strokeWidth = (s * 0.11f).coerceAtLeast(3f)
                    canvas.drawPath(path, strokePaint)
                }
            }
            PropType.CLOUD -> {
                val drift = sin(timeSec * 0.5f + prop.x * 5f) * s * 0.15f
                paint.color = adjustAlpha(if (style.isDark) Color.parseColor("#DCE6F5") else Color.WHITE, 0.72f)
                canvas.drawCircle(cx + drift, cy, s * 0.34f, paint)
                canvas.drawCircle(cx - s * 0.32f + drift, cy + s * 0.08f, s * 0.26f, paint)
                canvas.drawCircle(cx + s * 0.34f + drift, cy + s * 0.08f, s * 0.24f, paint)
            }
            PropType.IDEA_BULB -> {
                val glow = 0.7f + 0.3f * sin(timeSec * 6f)
                paint.shader = RadialGradient(
                    cx, cy, s * 0.7f,
                    intArrayOf(adjustAlpha(Color.parseColor("#FFD166"), 0.55f * glow), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(cx, cy, s * 0.7f, paint)
                paint.shader = null
                paint.color = Color.parseColor("#FFE57F")
                canvas.drawCircle(cx, cy, s * 0.28f, paint)
                canvas.drawCircle(cx, cy, s * 0.28f, strokePaint)
                canvas.drawRect(cx - s * 0.12f, cy + s * 0.26f, cx + s * 0.12f, cy + s * 0.44f, strokePaint)
            }
            PropType.HEART -> {
                val beat = 1f + 0.12f * sin(timeSec * 7f)
                val hs = s * 0.42f * beat
                path.reset()
                path.moveTo(cx, cy + hs * 0.85f)
                path.cubicTo(cx - hs * 1.4f, cy - hs * 0.1f, cx - hs * 0.7f, cy - hs * 1.15f, cx, cy - hs * 0.3f)
                path.cubicTo(cx + hs * 0.7f, cy - hs * 1.15f, cx + hs * 1.4f, cy - hs * 0.1f, cx, cy + hs * 0.85f)
                paint.color = propColor
                canvas.drawPath(path, paint)
            }
            PropType.BALL -> {
                val bounce = kotlin.math.abs(sin(timeSec * 5f)) * s * 0.5f
                paint.color = propColor
                canvas.drawCircle(cx, cy - bounce, s * 0.28f, paint)
                canvas.drawCircle(cx, cy - bounce, s * 0.28f, strokePaint)
            }
            PropType.SPEECH_BUBBLE -> {
                rectF.set(cx - s * 0.52f, cy - s * 0.36f, cx + s * 0.52f, cy + s * 0.26f)
                paint.color = if (style.isDark) Color.parseColor("#242A3A") else Color.WHITE
                canvas.drawRoundRect(rectF, s * 0.18f, s * 0.18f, paint)
                canvas.drawRoundRect(rectF, s * 0.18f, s * 0.18f, strokePaint)
                paint.color = propColor
                for (d in -1..1) {
                    canvas.drawCircle(cx + d * s * 0.20f, cy - s * 0.05f, s * 0.06f, paint)
                }
            }
            PropType.ARROW -> {
                strokePaint.color = propColor
                strokePaint.strokeWidth = (s * 0.09f).coerceAtLeast(3f)
                canvas.drawLine(cx - s * 0.55f, cy, cx + s * 0.55f, cy, strokePaint)
                canvas.drawLine(cx + s * 0.24f, cy - s * 0.28f, cx + s * 0.55f, cy, strokePaint)
                canvas.drawLine(cx + s * 0.24f, cy + s * 0.28f, cx + s * 0.55f, cy, strokePaint)
            }
            PropType.SIGNPOST -> {
                canvas.drawLine(cx, cy, cx, cy - s * 1.1f, strokePaint)
                paint.color = propColor
                canvas.drawRect(cx - s * 0.42f, cy - s * 0.96f, cx + s * 0.48f, cy - s * 0.62f, paint)
                canvas.drawRect(cx - s * 0.42f, cy - s * 0.96f, cx + s * 0.48f, cy - s * 0.62f, strokePaint)
            }
            else -> {
                paint.color = adjustAlpha(propColor, 0.35f)
                canvas.drawCircle(cx, cy - s * 0.25f, s * 0.32f, paint)
            }
        }
    }

    fun drawWeather(
        canvas: Canvas,
        width: Float,
        height: Float,
        weather: WeatherType,
        accent: Int,
        timeSec: Float,
    ) {
        when (weather) {
            WeatherType.NONE -> Unit
            WeatherType.RAIN -> {
                strokePaint.color = adjustAlpha(Color.parseColor("#B6DCFF"), 0.52f)
                strokePaint.strokeWidth = (width / 460f).coerceAtLeast(1.4f)
                for (i in 0 until 38) {
                    val speed = 420f + pseudoRand(i * 11) * 180f
                    val px = ((pseudoRand(i * 31) * width) + timeSec * -90f).mod(width)
                    val py = ((pseudoRand(i * 17) * height) + timeSec * speed).mod(height)
                    canvas.drawLine(px, py, px - 10f, py + 24f, strokePaint)
                }
            }
            WeatherType.SNOW -> {
                paint.style = Paint.Style.FILL
                for (i in 0 until 32) {
                    val speed = 60f + pseudoRand(i * 13) * 65f
                    val px = (pseudoRand(i * 29) * width + sin(timeSec * 1.4f + i) * 26f).mod(width)
                    val py = (pseudoRand(i * 19) * height + timeSec * speed).mod(height)
                    paint.color = adjustAlpha(Color.WHITE, 0.72f)
                    canvas.drawCircle(px, py, (width / 260f) * (1.2f + pseudoRand(i) * 1.8f), paint)
                }
            }
            WeatherType.SPARKS -> {
                paint.style = Paint.Style.FILL
                for (i in 0 until 24) {
                    val px = (pseudoRand(i * 43) * width + sin(timeSec * 2.5f + i) * 30f).mod(width)
                    val py = height - ((pseudoRand(i * 23) * height + timeSec * (70f + pseudoRand(i) * 80f)).mod(height))
                    val alpha = 0.4f + 0.6f * sin(timeSec * 8f + i)
                    paint.color = adjustAlpha(if (i % 2 == 0) accent else Color.parseColor("#FFD166"), alpha)
                    canvas.drawCircle(px, py, (width / 280f) * 2.1f, paint)
                }
            }
            WeatherType.WIND -> {
                strokePaint.color = adjustAlpha(Color.WHITE, 0.30f)
                strokePaint.strokeWidth = 2f
                for (i in 0 until 10) {
                    val py = height * (0.14f + pseudoRand(i * 17) * 0.68f)
                    val len = width * (0.12f + pseudoRand(i * 9) * 0.16f)
                    val px = ((pseudoRand(i * 31) * width) + timeSec * width * 0.9f).mod(width + len) - len
                    canvas.drawLine(px, py, px + len, py, strokePaint)
                }
            }
            WeatherType.STARS -> {
                paint.style = Paint.Style.FILL
                for (i in 0 until 26) {
                    val px = pseudoRand(i * 37) * width
                    val py = pseudoRand(i * 13) * height * 0.72f
                    val a = 0.3f + 0.7f * sin(timeSec * 3.5f + i * 1.4f)
                    paint.color = adjustAlpha(Color.parseColor("#FFF4C2"), a)
                    canvas.drawCircle(px, py, (width / 380f) * 2.2f, paint)
                }
            }
            WeatherType.CONFETTI -> {
                val palette = intArrayOf(
                    Color.parseColor("#FF4F2B"),
                    Color.parseColor("#FFD166"),
                    Color.parseColor("#14C4E0"),
                    Color.parseColor("#2BD999"),
                    Color.parseColor("#FF5E99"),
                )
                paint.style = Paint.Style.FILL
                for (i in 0 until 34) {
                    val px = (pseudoRand(i * 23) * width + sin(timeSec * 3f + i) * 24f).mod(width)
                    val py = (pseudoRand(i * 11) * height + timeSec * (110f + pseudoRand(i) * 90f)).mod(height)
                    paint.color = palette[i % palette.size]
                    canvas.save()
                    canvas.translate(px, py)
                    canvas.rotate(timeSec * 160f + i * 35f)
                    canvas.drawRect(-5f, -3f, 5f, 3f, paint)
                    canvas.restore()
                }
            }
        }
    }

    private fun pseudoRand(seed: Int): Float {
        val x = sin(seed * 12.9898f + 78.233f) * 43758.5453f
        return x - kotlin.math.floor(x)
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor.coerceIn(0f, 1f)).toInt()
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        return Color.argb(
            (Color.alpha(c1) * inv + Color.alpha(c2) * r).toInt(),
            (Color.red(c1) * inv + Color.red(c2) * r).toInt(),
            (Color.green(c1) * inv + Color.green(c2) * r).toInt(),
            (Color.blue(c1) * inv + Color.blue(c2) * r).toInt(),
        )
    }
}
