package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.data.model.StickAccessory
import com.example.data.model.StickAction
import com.example.data.model.StickCharacter
import com.example.data.model.StickExpression
import com.example.data.model.StickmanStyle
import com.example.data.model.parseHexColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal class StickmanFigureDrawer {
    private val limbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    private data class Pose(
        val hipOffsetX: Float = 0f,
        val hipOffsetY: Float = 0f,
        val torsoTiltDeg: Float = 0f,
        val bodyRotationDeg: Float = 0f,
        val leftShoulderDeg: Float = 18f,
        val leftElbowDeg: Float = 15f,
        val rightShoulderDeg: Float = -18f,
        val rightElbowDeg: Float = -15f,
        val leftHipDeg: Float = 12f,
        val leftKneeDeg: Float = 4f,
        val rightHipDeg: Float = -12f,
        val rightKneeDeg: Float = 4f,
        val speedLines: Boolean = false,
    )

    fun drawCharacter(
        canvas: Canvas,
        character: StickCharacter,
        canvasWidth: Float,
        canvasHeight: Float,
        groundY: Float,
        style: StickmanStyle,
        sceneProgress: Float,
        localTimeSec: Float,
        indexOffset: Int,
    ) {
        val easedProgress = smoothStep(sceneProgress)
        val xNorm = character.startX + (character.endX - character.startX) * easedProgress
        val anchorX = xNorm * canvasWidth
        val direction = if (character.endX != character.startX) {
            if (character.endX > character.startX) 1f else -1f
        } else {
            if (character.facingRight) 1f else -1f
        }

        val baseHeight = canvasHeight.coerceAtMost(canvasWidth * 0.72f) * 0.34f * character.scale
        val strokeW = (baseHeight * 0.068f).coerceIn(3.5f, 14f)
        val headR = baseHeight * 0.145f
        val torsoLen = baseHeight * 0.33f
        val upperArm = baseHeight * 0.19f
        val lowerArm = baseHeight * 0.18f
        val upperLeg = baseHeight * 0.22f
        val lowerLeg = baseHeight * 0.22f

        val phase = localTimeSec * character.speed * 5.2f + indexOffset * 1.15f
        val pose = resolvePose(character.action, phase, sceneProgress)

        val charColor = resolveCharacterColor(character.colorHex, style)
        val shadowAlpha = (1f - (abs(pose.hipOffsetY) * 0.85f)).coerceIn(0.2f, 0.7f) * 0.36f

        // Ground shadow ellipse
        fillPaint.color = Color.argb((255 * shadowAlpha).toInt(), 0, 0, 0)
        val shadowW = baseHeight * (0.28f - abs(pose.hipOffsetY) * 0.06f).coerceAtLeast(0.14f)
        oval.set(anchorX - shadowW, groundY - strokeW * 0.8f, anchorX + shadowW, groundY + strokeW * 1.1f)
        canvas.drawOval(oval, fillPaint)

        // Compute hip world position
        val restHipY = groundY - (upperLeg + lowerLeg) * 0.96f
        val hipX = anchorX + pose.hipOffsetX * baseHeight * direction
        val hipY = restHipY + pose.hipOffsetY * baseHeight

        // Optional kinetic speed lines for high-energy motion
        if (pose.speedLines) {
            limbPaint.color = Color.argb(110, Color.red(charColor), Color.green(charColor), Color.blue(charColor))
            limbPaint.strokeWidth = (strokeW * 0.35f).coerceAtLeast(1.5f)
            for (l in 0..2) {
                val ly = hipY - torsoLen * (0.2f + l * 0.35f)
                val lx = hipX - direction * baseHeight * (0.26f + (l % 2) * 0.1f)
                val len = baseHeight * (0.18f + 0.12f * sin(phase * 2f + l))
                canvas.drawLine(lx, ly, lx - direction * len, ly, limbPaint)
            }
        }

        // Glow halo for Neon Cyber style
        val isNeon = style == StickmanStyle.NEON_CYBER

        canvas.save()
        canvas.translate(hipX, hipY)
        canvas.scale(direction, 1f)
        if (pose.bodyRotationDeg != 0f) {
            canvas.rotate(pose.bodyRotationDeg, 0f, -torsoLen * 0.4f)
        }

        val torsoRad = Math.toRadians(pose.torsoTiltDeg.toDouble())
        val shoulderX = (sin(torsoRad) * torsoLen).toFloat()
        val shoulderY = -(cos(torsoRad) * torsoLen).toFloat()
        val headX = shoulderX + (sin(torsoRad) * (headR * 1.25f)).toFloat()
        val headY = shoulderY - (cos(torsoRad) * (headR * 1.25f)).toFloat()

        // Cape behind body
        if (character.accessory == StickAccessory.CAPE) {
            drawCape(canvas, shoulderX, shoulderY, torsoLen, baseHeight, charColor, style.accent(), phase)
        }

        if (isNeon) {
            limbPaint.color = Color.argb(95, Color.red(charColor), Color.green(charColor), Color.blue(charColor))
            limbPaint.strokeWidth = strokeW * 2.1f
            drawSkeleton(
                canvas, 0f, 0f, shoulderX, shoulderY, headX, headY, headR,
                upperArm, lowerArm, upperLeg, lowerLeg, pose, charColor, isGlow = true
            )
        }

        // Back arm & leg slightly darker/thinner for crisp depth readability
        val backLimbColor = blendWithBg(charColor, style.skyBottom(), 0.22f)
        limbPaint.strokeWidth = strokeW * 0.92f
        limbPaint.color = backLimbColor
        val backHand = drawLimbChain(canvas, shoulderX, shoulderY, upperArm, lowerArm, pose.rightShoulderDeg, pose.rightElbowDeg)
        drawLimbChain(canvas, 0f, 0f, upperLeg, lowerLeg, pose.rightHipDeg, pose.rightKneeDeg)

        // Torso
        limbPaint.strokeWidth = strokeW * 1.05f
        limbPaint.color = charColor
        canvas.drawLine(0f, 0f, shoulderX, shoulderY, limbPaint)

        // Front leg & arm
        drawLimbChain(canvas, 0f, 0f, upperLeg, lowerLeg, pose.leftHipDeg, pose.leftKneeDeg)
        val frontHand = drawLimbChain(canvas, shoulderX, shoulderY, upperArm, lowerArm, pose.leftShoulderDeg, pose.leftElbowDeg)

        // Head circle (filled crisp contrast inside stroke for expressive comic polish)
        fillPaint.color = if (style.isDark) Color.parseColor("#181C28") else Color.parseColor("#FFFDF9")
        canvas.drawCircle(headX, headY, headR, fillPaint)
        limbPaint.strokeWidth = strokeW * 0.9f
        limbPaint.color = charColor
        canvas.drawCircle(headX, headY, headR, limbPaint)

        // Expressive eyes, brows, mouth + natural blink cycle
        val isBlinking = sin(localTimeSec * 0.95f + indexOffset * 2.3f) > 0.975f
        drawFace(canvas, headX, headY, headR, character.expression, charColor, isBlinking, phase)

        // Accessories on head / hands
        drawAccessories(
            canvas = canvas,
            accessory = character.accessory,
            headX = headX,
            headY = headY,
            headR = headR,
            frontHandX = frontHand.first,
            frontHandY = frontHand.second,
            backHandX = backHand.first,
            backHandY = backHand.second,
            baseHeight = baseHeight,
            strokeW = strokeW,
            accentColor = style.accent(),
            phase = phase,
        )

        canvas.restore()
    }

    private fun drawSkeleton(
        canvas: Canvas,
        hipX: Float,
        hipY: Float,
        shoulderX: Float,
        shoulderY: Float,
        headX: Float,
        headY: Float,
        headR: Float,
        upperArm: Float,
        lowerArm: Float,
        upperLeg: Float,
        lowerLeg: Float,
        pose: Pose,
        charColor: Int,
        isGlow: Boolean,
    ) {
        if (isGlow) {
            canvas.drawLine(hipX, hipY, shoulderX, shoulderY, limbPaint)
            drawLimbChain(canvas, shoulderX, shoulderY, upperArm, lowerArm, pose.rightShoulderDeg, pose.rightElbowDeg)
            drawLimbChain(canvas, shoulderX, shoulderY, upperArm, lowerArm, pose.leftShoulderDeg, pose.leftElbowDeg)
            drawLimbChain(canvas, hipX, hipY, upperLeg, lowerLeg, pose.rightHipDeg, pose.rightKneeDeg)
            drawLimbChain(canvas, hipX, hipY, upperLeg, lowerLeg, pose.leftHipDeg, pose.leftKneeDeg)
            canvas.drawCircle(headX, headY, headR, limbPaint)
        } else {
            limbPaint.color = charColor
            canvas.drawLine(hipX, hipY, shoulderX, shoulderY, limbPaint)
        }
    }

    private fun drawLimbChain(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        len1: Float,
        len2: Float,
        angle1Deg: Float,
        angle2RelDeg: Float,
    ): Pair<Float, Float> {
        val a1 = Math.toRadians(angle1Deg.toDouble())
        val midX = startX + (sin(a1) * len1).toFloat()
        val midY = startY + (cos(a1) * len1).toFloat()
        val a2 = Math.toRadians((angle1Deg + angle2RelDeg).toDouble())
        val endX = midX + (sin(a2) * len2).toFloat()
        val endY = midY + (cos(a2) * len2).toFloat()
        canvas.drawLine(startX, startY, midX, midY, limbPaint)
        canvas.drawLine(midX, midY, endX, endY, limbPaint)
        return endX to endY
    }

    private fun drawFace(
        canvas: Canvas,
        hx: Float,
        hy: Float,
        r: Float,
        expr: StickExpression,
        color: Int,
        blinking: Boolean,
        phase: Float,
    ) {
        facePaint.color = color
        facePaint.strokeWidth = (r * 0.13f).coerceAtLeast(1.8f)
        fillPaint.color = color
        val eyeOffsetX = r * 0.30f
        val eyeY = hy - r * 0.12f
        val eyeR = (r * 0.11f).coerceAtLeast(1.8f)

        if (blinking || expr == StickExpression.SLEEPY) {
            canvas.drawLine(hx - eyeOffsetX * 0.25f, eyeY, hx + eyeOffsetX * 0.45f, eyeY, facePaint)
            canvas.drawLine(hx + eyeOffsetX * 0.9f, eyeY, hx + eyeOffsetX * 1.45f, eyeY, facePaint)
        } else {
            canvas.drawCircle(hx + r * 0.18f, eyeY, eyeR, fillPaint)
            canvas.drawCircle(hx + r * 0.54f, eyeY, eyeR, fillPaint)
        }

        // Eyebrows for strong expressions
        when (expr) {
            StickExpression.ANGRY, StickExpression.DETERMINED -> {
                canvas.drawLine(hx + r * 0.04f, eyeY - r * 0.24f, hx + r * 0.30f, eyeY - r * 0.14f, facePaint)
                canvas.drawLine(hx + r * 0.44f, eyeY - r * 0.14f, hx + r * 0.68f, eyeY - r * 0.24f, facePaint)
            }
            StickExpression.SURPRISED -> {
                canvas.drawLine(hx + r * 0.05f, eyeY - r * 0.28f, hx + r * 0.30f, eyeY - r * 0.34f, facePaint)
                canvas.drawLine(hx + r * 0.42f, eyeY - r * 0.34f, hx + r * 0.68f, eyeY - r * 0.28f, facePaint)
            }
            else -> Unit
        }

        // Mouth
        val mouthY = hy + r * 0.30f
        val mouthCx = hx + r * 0.34f
        val mouthW = r * 0.28f
        when (expr) {
            StickExpression.HAPPY -> {
                oval.set(mouthCx - mouthW, mouthY - r * 0.20f, mouthCx + mouthW, mouthY + r * 0.16f)
                canvas.drawArc(oval, 15f, 150f, false, facePaint)
            }
            StickExpression.SAD -> {
                oval.set(mouthCx - mouthW, mouthY - r * 0.02f, mouthCx + mouthW, mouthY + r * 0.30f)
                canvas.drawArc(oval, 200f, 140f, false, facePaint)
            }
            StickExpression.SURPRISED -> {
                canvas.drawCircle(mouthCx, mouthY, r * 0.15f, facePaint)
            }
            StickExpression.ANGRY -> {
                canvas.drawLine(mouthCx - mouthW * 0.8f, mouthY + r * 0.06f, mouthCx + mouthW * 0.8f, mouthY - r * 0.04f, facePaint)
            }
            StickExpression.COOL -> {
                canvas.drawLine(mouthCx - mouthW * 0.7f, mouthY, mouthCx + mouthW * 0.7f, mouthY - r * 0.08f, facePaint)
            }
            StickExpression.NEUTRAL, StickExpression.DETERMINED, StickExpression.SLEEPY -> {
                val bob = if (expr == StickExpression.DETERMINED) -r * 0.03f else sin(phase) * r * 0.02f
                canvas.drawLine(mouthCx - mouthW * 0.6f, mouthY + bob, mouthCx + mouthW * 0.6f, mouthY, facePaint)
            }
        }
    }

    private fun drawCape(
        canvas: Canvas,
        sx: Float,
        sy: Float,
        torsoLen: Float,
        baseH: Float,
        charColor: Int,
        accent: Int,
        phase: Float,
    ) {
        val flutter = sin(phase * 1.5f) * baseH * 0.08f
        path.reset()
        path.moveTo(sx, sy + 2f)
        path.quadTo(sx - baseH * 0.24f, sy + torsoLen * 0.6f + flutter, sx - baseH * 0.36f, sy + torsoLen * 1.38f - flutter)
        path.lineTo(sx - baseH * 0.08f, sy + torsoLen * 1.25f + flutter * 0.5f)
        path.close()
        fillPaint.color = if (charColor == accent) Color.parseColor("#FFB52E") else accent
        canvas.drawPath(path, fillPaint)
    }

    private fun drawAccessories(
        canvas: Canvas,
        accessory: StickAccessory,
        headX: Float,
        headY: Float,
        headR: Float,
        frontHandX: Float,
        frontHandY: Float,
        backHandX: Float,
        backHandY: Float,
        baseHeight: Float,
        strokeW: Float,
        accentColor: Int,
        phase: Float,
    ) {
        when (accessory) {
            StickAccessory.NONE, StickAccessory.CAPE -> Unit
            StickAccessory.NINJA_HEADBAND -> {
                fillPaint.color = Color.parseColor("#FF3B30")
                canvas.drawRect(headX - headR * 1.05f, headY - headR * 0.45f, headX + headR * 1.05f, headY - headR * 0.16f, fillPaint)
                val wave = sin(phase * 2.2f) * headR * 0.35f
                facePaint.color = Color.parseColor("#FF3B30")
                facePaint.strokeWidth = strokeW * 0.65f
                path.reset()
                path.moveTo(headX - headR * 1.0f, headY - headR * 0.30f)
                path.quadTo(headX - headR * 1.8f, headY - headR * 0.1f + wave, headX - headR * 2.4f, headY + headR * 0.45f - wave)
                canvas.drawPath(path, facePaint)
            }
            StickAccessory.CROWN -> {
                path.reset()
                val cy = headY - headR * 0.92f
                path.moveTo(headX - headR * 0.65f, cy)
                path.lineTo(headX - headR * 0.72f, cy - headR * 0.65f)
                path.lineTo(headX - headR * 0.25f, cy - headR * 0.25f)
                path.lineTo(headX, cy - headR * 0.85f)
                path.lineTo(headX + headR * 0.25f, cy - headR * 0.25f)
                path.lineTo(headX + headR * 0.72f, cy - headR * 0.65f)
                path.lineTo(headX + headR * 0.65f, cy)
                path.close()
                fillPaint.color = Color.parseColor("#FFD166")
                canvas.drawPath(path, fillPaint)
            }
            StickAccessory.WIZARD_HAT -> {
                path.reset()
                val brimY = headY - headR * 0.78f
                path.moveTo(headX - headR * 1.25f, brimY)
                path.lineTo(headX + headR * 1.25f, brimY)
                path.lineTo(headX - headR * 0.1f, brimY - headR * 1.85f)
                path.close()
                fillPaint.color = accentColor
                canvas.drawPath(path, fillPaint)
            }
            StickAccessory.GLASSES -> {
                fillPaint.color = Color.parseColor("#0D0F14")
                canvas.drawRect(headX - headR * 0.05f, headY - headR * 0.26f, headX + headR * 0.36f, headY + headR * 0.02f, fillPaint)
                canvas.drawRect(headX + headR * 0.44f, headY - headR * 0.26f, headX + headR * 0.85f, headY + headR * 0.02f, fillPaint)
                facePaint.color = Color.parseColor("#0D0F14")
                facePaint.strokeWidth = strokeW * 0.4f
                canvas.drawLine(headX + headR * 0.34f, headY - headR * 0.14f, headX + headR * 0.46f, headY - headR * 0.14f, facePaint)
            }
            StickAccessory.SWORD -> {
                facePaint.color = Color.parseColor("#DCEBFF")
                facePaint.strokeWidth = strokeW * 0.7f
                canvas.drawLine(frontHandX, frontHandY, frontHandX + baseHeight * 0.32f, frontHandY - baseHeight * 0.22f, facePaint)
                facePaint.color = Color.parseColor("#FFD166")
                canvas.drawLine(frontHandX - baseHeight * 0.05f, frontHandY - baseHeight * 0.06f, frontHandX + baseHeight * 0.08f, frontHandY + baseHeight * 0.06f, facePaint)
            }
            StickAccessory.SHIELD -> {
                oval.set(backHandX - headR * 0.55f, backHandY - headR * 0.75f, backHandX + headR * 0.55f, backHandY + headR * 0.75f)
                fillPaint.color = accentColor
                canvas.drawOval(oval, fillPaint)
                facePaint.color = Color.WHITE
                facePaint.strokeWidth = strokeW * 0.35f
                canvas.drawOval(oval, facePaint)
            }
            StickAccessory.BRIEFCASE -> {
                fillPaint.color = Color.parseColor("#7A4D2B")
                canvas.drawRect(frontHandX - headR * 0.65f, frontHandY, frontHandX + headR * 0.65f, frontHandY + headR * 0.9f, fillPaint)
            }
            StickAccessory.MIC -> {
                facePaint.color = Color.parseColor("#8A92A6")
                facePaint.strokeWidth = strokeW * 0.55f
                canvas.drawLine(frontHandX, frontHandY, frontHandX + headR * 0.35f, frontHandY - headR * 0.45f, facePaint)
                fillPaint.color = Color.parseColor("#2A2F3D")
                canvas.drawCircle(frontHandX + headR * 0.40f, frontHandY - headR * 0.50f, headR * 0.22f, fillPaint)
            }
            StickAccessory.GUITAR -> {
                fillPaint.color = accentColor
                oval.set(frontHandX - headR * 0.85f, frontHandY - headR * 0.4f, frontHandX + headR * 0.35f, frontHandY + headR * 0.65f)
                canvas.drawOval(oval, fillPaint)
                facePaint.color = Color.parseColor("#FAF6EF")
                facePaint.strokeWidth = strokeW * 0.5f
                canvas.drawLine(frontHandX, frontHandY, frontHandX + baseHeight * 0.24f, frontHandY - baseHeight * 0.14f, facePaint)
            }
            StickAccessory.BALL -> {
                val b = abs(sin(phase * 1.4f)) * headR * 1.1f
                fillPaint.color = accentColor
                canvas.drawCircle(frontHandX + headR * 0.35f, frontHandY + b, headR * 0.48f, fillPaint)
            }
        }
    }

    private fun resolvePose(action: StickAction, phase: Float, sceneProgress: Float): Pose {
        val s = sin(phase)
        val c = cos(phase)
        return when (action) {
            StickAction.IDLE -> Pose(
                hipOffsetY = s * 0.015f,
                torsoTiltDeg = 2f + s * 2f,
                leftShoulderDeg = 18f + s * 6f,
                leftElbowDeg = 22f,
                rightShoulderDeg = -18f - s * 6f,
                rightElbowDeg = 18f,
                leftHipDeg = 10f,
                rightHipDeg = -10f,
            )
            StickAction.WALK -> Pose(
                hipOffsetY = -abs(s) * 0.045f,
                torsoTiltDeg = 8f,
                leftShoulderDeg = s * 36f,
                leftElbowDeg = 24f,
                rightShoulderDeg = -s * 36f,
                rightElbowDeg = 24f,
                leftHipDeg = -s * 32f,
                leftKneeDeg = if (s > 0) -abs(c) * 28f else -8f,
                rightHipDeg = s * 32f,
                rightKneeDeg = if (s < 0) -abs(c) * 28f else -8f,
            )
            StickAction.RUN -> Pose(
                hipOffsetY = -abs(s) * 0.10f,
                torsoTiltDeg = 22f,
                leftShoulderDeg = s * 62f + 10f,
                leftElbowDeg = 68f,
                rightShoulderDeg = -s * 62f + 10f,
                rightElbowDeg = 68f,
                leftHipDeg = -s * 54f,
                leftKneeDeg = -abs(c) * 58f - 10f,
                rightHipDeg = s * 54f,
                rightKneeDeg = -abs(c) * 58f - 10f,
                speedLines = true,
            )
            StickAction.JUMP -> {
                val jumpArc = sin(phase * 0.85f).coerceAtLeast(0f)
                Pose(
                    hipOffsetY = -jumpArc * 0.56f,
                    torsoTiltDeg = 12f * jumpArc,
                    leftShoulderDeg = 135f + s * 14f,
                    leftElbowDeg = 18f,
                    rightShoulderDeg = 120f - s * 14f,
                    rightElbowDeg = 22f,
                    leftHipDeg = 42f * jumpArc + 10f,
                    leftKneeDeg = -68f * jumpArc,
                    rightHipDeg = -32f * jumpArc - 10f,
                    rightKneeDeg = -55f * jumpArc,
                    speedLines = jumpArc > 0.45f,
                )
            }
            StickAction.BACKFLIP -> {
                val flip = sin(phase * 0.7f).coerceAtLeast(0f)
                Pose(
                    hipOffsetY = -flip * 0.65f,
                    bodyRotationDeg = (sceneProgress * 720f) % 360f,
                    leftShoulderDeg = 140f,
                    rightShoulderDeg = 110f,
                    leftHipDeg = 65f,
                    leftKneeDeg = -90f,
                    rightHipDeg = 55f,
                    rightKneeDeg = -85f,
                    speedLines = true,
                )
            }
            StickAction.WAVE -> Pose(
                hipOffsetY = s * 0.015f,
                torsoTiltDeg = -4f,
                leftShoulderDeg = 148f + sin(phase * 2.1f) * 28f,
                leftElbowDeg = 28f + cos(phase * 2.1f) * 20f,
                rightShoulderDeg = -18f,
                rightElbowDeg = 15f,
                leftHipDeg = 12f,
                rightHipDeg = -12f,
            )
            StickAction.DANCE -> Pose(
                hipOffsetX = s * 0.05f,
                hipOffsetY = -abs(c) * 0.08f,
                torsoTiltDeg = s * 18f,
                leftShoulderDeg = 125f + c * 48f,
                leftElbowDeg = 35f + s * 30f,
                rightShoulderDeg = -110f + s * 45f,
                rightElbowDeg = -45f,
                leftHipDeg = 28f * s + 10f,
                leftKneeDeg = -25f * abs(s),
                rightHipDeg = -28f * s - 10f,
                rightKneeDeg = -25f * abs(c),
            )
            StickAction.FIGHT_PUNCH -> {
                val punch = (sin(phase * 2.2f) * 0.5f + 0.5f)
                Pose(
                    torsoTiltDeg = 20f + punch * 14f,
                    hipOffsetY = 0.04f,
                    leftShoulderDeg = 88f + punch * 14f,
                    leftElbowDeg = (1f - punch) * 75f,
                    rightShoulderDeg = 55f - punch * 45f,
                    rightElbowDeg = 88f,
                    leftHipDeg = 34f,
                    leftKneeDeg = -24f,
                    rightHipDeg = -34f,
                    rightKneeDeg = -12f,
                    speedLines = punch > 0.7f,
                )
            }
            StickAction.FIGHT_KICK -> {
                val kick = sin(phase * 1.6f).coerceAtLeast(0f)
                Pose(
                    hipOffsetY = -kick * 0.14f,
                    torsoTiltDeg = -24f * kick,
                    leftShoulderDeg = -30f,
                    leftElbowDeg = 75f,
                    rightShoulderDeg = 75f,
                    rightElbowDeg = 40f,
                    leftHipDeg = kick * 98f + 10f,
                    leftKneeDeg = -8f,
                    rightHipDeg = -16f,
                    rightKneeDeg = -10f,
                    speedLines = kick > 0.55f,
                )
            }
            StickAction.CLIMB -> Pose(
                hipOffsetY = -0.14f - abs(s) * 0.25f,
                torsoTiltDeg = 16f,
                leftShoulderDeg = 140f + s * 32f,
                leftElbowDeg = 40f,
                rightShoulderDeg = 140f - s * 32f,
                rightElbowDeg = 40f,
                leftHipDeg = 48f - s * 32f,
                leftKneeDeg = -75f,
                rightHipDeg = 48f + s * 32f,
                rightKneeDeg = -75f,
            )
            StickAction.SIT, StickAction.TYPE -> Pose(
                hipOffsetY = 0.26f,
                torsoTiltDeg = if (action == StickAction.TYPE) 18f else 4f,
                leftShoulderDeg = if (action == StickAction.TYPE) 64f + sin(phase * 4f) * 8f else 45f,
                leftElbowDeg = if (action == StickAction.TYPE) 48f else 55f,
                rightShoulderDeg = if (action == StickAction.TYPE) 58f + cos(phase * 4f) * 8f else 35f,
                rightElbowDeg = if (action == StickAction.TYPE) 52f else 55f,
                leftHipDeg = 82f,
                leftKneeDeg = -84f,
                rightHipDeg = 76f,
                rightKneeDeg = -82f,
            )
            StickAction.THINK -> Pose(
                hipOffsetY = 0.01f,
                torsoTiltDeg = -6f,
                leftShoulderDeg = 122f,
                leftElbowDeg = 108f,
                rightShoulderDeg = -16f,
                rightElbowDeg = 18f,
                leftHipDeg = 14f,
                rightHipDeg = -14f,
            )
            StickAction.CELEBRATE, StickAction.LAUGH -> Pose(
                hipOffsetY = -abs(s) * 0.16f,
                torsoTiltDeg = sin(phase * 1.6f) * 8f,
                leftShoulderDeg = 152f + s * 18f,
                leftElbowDeg = 12f,
                rightShoulderDeg = -152f - s * 18f,
                rightElbowDeg = -12f,
                leftHipDeg = 22f,
                rightHipDeg = -22f,
            )
            StickAction.FALL -> Pose(
                hipOffsetY = 0.30f * sceneProgress,
                bodyRotationDeg = 78f * smoothStep(sceneProgress),
                leftShoulderDeg = 135f,
                rightShoulderDeg = -100f,
                leftHipDeg = 28f,
                leftKneeDeg = -45f,
                rightHipDeg = -18f,
                rightKneeDeg = -32f,
            )
            StickAction.PLAY_MUSIC -> Pose(
                hipOffsetY = -abs(s) * 0.04f,
                torsoTiltDeg = s * 10f,
                leftShoulderDeg = 68f + sin(phase * 2.5f) * 14f,
                leftElbowDeg = 55f,
                rightShoulderDeg = 42f,
                rightElbowDeg = 45f,
                leftHipDeg = 18f,
                rightHipDeg = -18f,
            )
            StickAction.FLY -> Pose(
                hipOffsetY = -0.52f + s * 0.09f,
                bodyRotationDeg = 52f,
                leftShoulderDeg = 155f,
                rightShoulderDeg = 135f,
                leftHipDeg = -14f,
                leftKneeDeg = -18f,
                rightHipDeg = -26f,
                rightKneeDeg = -14f,
                speedLines = true,
            )
            StickAction.PUSH -> Pose(
                torsoTiltDeg = 34f,
                hipOffsetY = 0.06f,
                leftShoulderDeg = 82f + s * 8f,
                leftElbowDeg = 15f,
                rightShoulderDeg = 76f - s * 8f,
                rightElbowDeg = 15f,
                leftHipDeg = -42f,
                leftKneeDeg = -12f,
                rightHipDeg = 26f,
                rightKneeDeg = -22f,
            )
            StickAction.MEDITATE -> Pose(
                hipOffsetY = 0.14f + sin(phase * 0.6f) * 0.08f,
                torsoTiltDeg = 0f,
                leftShoulderDeg = 38f,
                leftElbowDeg = 45f,
                rightShoulderDeg = -38f,
                rightElbowDeg = -45f,
                leftHipDeg = 82f,
                leftKneeDeg = -128f,
                rightHipDeg = -82f,
                rightKneeDeg = 128f,
            )
            StickAction.POINT, StickAction.SPEAK -> Pose(
                hipOffsetY = s * 0.02f,
                torsoTiltDeg = 6f,
                leftShoulderDeg = 92f + s * 10f,
                leftElbowDeg = 12f,
                rightShoulderDeg = -22f,
                rightElbowDeg = 25f,
                leftHipDeg = 14f,
                rightHipDeg = -12f,
            )
            StickAction.BOW -> Pose(
                torsoTiltDeg = 48f * (0.4f + 0.6f * abs(sin(phase * 0.5f))),
                leftShoulderDeg = 24f,
                rightShoulderDeg = -20f,
                leftHipDeg = 10f,
                rightHipDeg = -10f,
            )
            StickAction.CRY -> Pose(
                hipOffsetY = 0.08f,
                torsoTiltDeg = 18f + s * 4f,
                leftShoulderDeg = 126f,
                leftElbowDeg = 112f,
                rightShoulderDeg = 118f,
                rightElbowDeg = 118f,
                leftHipDeg = 14f,
                rightHipDeg = -14f,
            )
        }
    }

    private fun resolveCharacterColor(rawHex: String, style: StickmanStyle): Int {
        val candidate = parseHexColor(rawHex, style.linePrimary())
        val bg = style.skyBottom()
        val contrast = luminanceDiff(candidate, bg)
        return if (contrast < 0.24f) style.linePrimary() else candidate
    }

    private fun luminanceDiff(c1: Int, c2: Int): Float {
        val l1 = (0.299f * Color.red(c1) + 0.587f * Color.green(c1) + 0.114f * Color.blue(c1)) / 255f
        val l2 = (0.299f * Color.red(c2) + 0.587f * Color.green(c2) + 0.114f * Color.blue(c2)) / 255f
        return abs(l1 - l2)
    }

    private fun blendWithBg(c1: Int, bg: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        return Color.argb(
            255,
            (Color.red(c1) * inv + Color.red(bg) * r).toInt(),
            (Color.green(c1) * inv + Color.green(bg) * r).toInt(),
            (Color.blue(c1) * inv + Color.blue(bg) * r).toInt(),
        )
    }

    private fun smoothStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }
}
