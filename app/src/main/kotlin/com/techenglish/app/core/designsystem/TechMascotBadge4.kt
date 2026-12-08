package com.techenglish.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class MascotMood { Neutral, Happy, Thinking, StreakFire }

/**
 * Minimalist vector terminal mascot-bot drawn purely with Canvas (zero raster images)
 * in 4 flat tactile states: [MascotMood.Neutral], [MascotMood.Happy],
 * [MascotMood.Thinking], and [MascotMood.StreakFire].
 */
@Composable
fun TechMascotBadge(
    mood: MascotMood = MascotMood.Neutral,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "TechEnglish mascot (${mood.name})"
) {
    val palette = TactileTheme.palette
    val accentColor = when (mood) {
        MascotMood.Neutral -> palette.accentBlue
        MascotMood.Happy -> palette.primaryGreen
        MascotMood.Thinking -> palette.accentPurple
        MascotMood.StreakFire -> palette.accentGold
    }
    val lipColor = when (mood) {
        MascotMood.Neutral -> palette.accentBlueLip
        MascotMood.Happy -> palette.primaryGreenLip
        MascotMood.Thinking -> palette.accentPurpleLip
        MascotMood.StreakFire -> palette.accentGoldLip
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = (w * 0.055f).coerceAtLeast(2f)
        val lipOffset = h * 0.07f
        val bodyTop = h * 0.22f
        val bodyHeight = h * 0.68f
        val bodyRadius = CornerRadius(w * 0.22f, w * 0.22f)

        if (mood == MascotMood.StreakFire) {
            val flame = Path().apply {
                moveTo(w * 0.50f, h * 0.02f)
                lineTo(w * 0.63f, h * 0.22f)
                lineTo(w * 0.37f, h * 0.22f)
                close()
            }
            drawPath(flame, color = palette.accentGold)
            val innerFlame = Path().apply {
                moveTo(w * 0.50f, h * 0.09f)
                lineTo(w * 0.56f, h * 0.22f)
                lineTo(w * 0.44f, h * 0.22f)
                close()
            }
            drawPath(innerFlame, color = palette.dangerRed)
        } else {
            drawLine(
                color = accentColor,
                start = Offset(w * 0.50f, h * 0.10f),
                end = Offset(w * 0.50f, bodyTop),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = accentColor,
                radius = w * 0.065f,
                center = Offset(w * 0.50f, h * 0.09f)
            )
        }

        drawRoundRect(
            color = lipColor,
            topLeft = Offset(w * 0.08f, bodyTop + lipOffset),
            size = Size(w * 0.84f, bodyHeight),
            cornerRadius = bodyRadius
        )
        drawRoundRect(
            color = palette.surfaceCard,
            topLeft = Offset(w * 0.08f, bodyTop),
            size = Size(w * 0.84f, bodyHeight),
            cornerRadius = bodyRadius
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w * 0.08f, bodyTop),
            size = Size(w * 0.84f, bodyHeight),
            cornerRadius = bodyRadius,
            style = Stroke(width = strokeW)
        )

        val screenRadius = CornerRadius(w * 0.12f, w * 0.12f)
        drawRoundRect(
            color = palette.codeSurface,
            topLeft = Offset(w * 0.18f, bodyTop + bodyHeight * 0.16f),
            size = Size(w * 0.64f, bodyHeight * 0.66f),
            cornerRadius = screenRadius
        )

        val eyeY = bodyTop + bodyHeight * 0.42f
        val leftEyeX = w * 0.36f
        val rightEyeX = w * 0.64f

        when (mood) {
            MascotMood.Neutral -> {
                drawCircle(accentColor, radius = w * 0.055f, center = Offset(leftEyeX, eyeY))
                drawCircle(accentColor, radius = w * 0.055f, center = Offset(rightEyeX, eyeY))
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.40f, bodyTop + bodyHeight * 0.64f),
                    end = Offset(w * 0.60f, bodyTop + bodyHeight * 0.64f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            MascotMood.Happy -> {
                val leftArc = Path().apply {
                    moveTo(leftEyeX - w * 0.06f, eyeY + h * 0.02f)
                    lineTo(leftEyeX, eyeY - h * 0.04f)
                    lineTo(leftEyeX + w * 0.06f, eyeY + h * 0.02f)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - w * 0.06f, eyeY + h * 0.02f)
                    lineTo(rightEyeX, eyeY - h * 0.04f)
                    lineTo(rightEyeX + w * 0.06f, eyeY + h * 0.02f)
                }
                drawPath(leftArc, accentColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(rightArc, accentColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawArc(
                    color = accentColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.36f, bodyTop + bodyHeight * 0.48f),
                    size = Size(w * 0.28f, bodyHeight * 0.22f),
                    style = Stroke(strokeW, cap = StrokeCap.Round)
                )
            }
            MascotMood.Thinking -> {
                drawCircle(accentColor, radius = w * 0.05f, center = Offset(leftEyeX, eyeY))
                drawLine(
                    color = accentColor,
                    start = Offset(rightEyeX - w * 0.06f, eyeY),
                    end = Offset(rightEyeX + w * 0.06f, eyeY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                val dotY = bodyTop + bodyHeight * 0.65f
                drawCircle(accentColor, radius = w * 0.028f, center = Offset(w * 0.40f, dotY))
                drawCircle(accentColor, radius = w * 0.028f, center = Offset(w * 0.50f, dotY))
                drawCircle(accentColor, radius = w * 0.028f, center = Offset(w * 0.60f, dotY))
            }
            MascotMood.StreakFire -> {
                drawCircle(palette.accentGold, radius = w * 0.06f, center = Offset(leftEyeX, eyeY))
                drawCircle(palette.accentGold, radius = w * 0.06f, center = Offset(rightEyeX, eyeY))
                val prompt = Path().apply {
                    moveTo(w * 0.36f, bodyTop + bodyHeight * 0.56f)
                    lineTo(w * 0.44f, bodyTop + bodyHeight * 0.63f)
                    lineTo(w * 0.36f, bodyTop + bodyHeight * 0.70f)
                }
                drawPath(prompt, palette.accentGold, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(
                    color = palette.accentGold,
                    start = Offset(w * 0.48f, bodyTop + bodyHeight * 0.69f),
                    end = Offset(w * 0.64f, bodyTop + bodyHeight * 0.69f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
