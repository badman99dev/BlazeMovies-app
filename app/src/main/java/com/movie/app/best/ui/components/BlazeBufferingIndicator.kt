package com.movie.app.best.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.movie.app.best.ui.theme.AppRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val SEGMENTS = 40
private const val HEAD_SWEEP = 255f
private const val RADIUS_FRAC = 0.34f
private const val MAX_W_FRAC = 0.062f
private const val MIN_W_FRAC = 0.006f
private const val GAMMA = 2.0f
private const val WIDTH_EXP = 1.5f

private class CometSegment(
    val startAngle: Float,
    val sweepAngle: Float,
    val widthFrac: Float,
    val glowWidthFrac: Float,
    val color: Color,
    val alpha: Float,
    val glowAlpha: Float,
)

/**
 * Premium "comet arc" buffering indicator — one tapered arc rotating smoothly.
 * Bright round head, tail fades through Blaze-red into transparency, with a
 * soft halo and a faint track ring behind it. Pure Compose canvas.
 */
@Composable
fun BlazeBufferingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    accent: Color = AppRed,
    headColor: Color = Color.White,
    trackColor: Color = Color.White,
) {
    val segments = remember(accent, headColor) {
        val step = HEAD_SWEEP / SEGMENTS
        List(SEGMENTS) { i ->
            val t = (i + 1).toFloat() / SEGMENTS
            val wFrac = MIN_W_FRAC + (MAX_W_FRAC - MIN_W_FRAC) * t.pow(WIDTH_EXP)
            val a = t.pow(GAMMA)
            CometSegment(
                startAngle = i * step,
                sweepAngle = step * 1.6f,
                widthFrac = wFrac,
                glowWidthFrac = wFrac * 2.6f,
                color = lerp(accent, headColor, t),
                alpha = a,
                glowAlpha = a * 0.16f,
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "blazeBuffer")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blazeBufferRotation",
    )

    Canvas(modifier = modifier.size(size)) {
        val n = this.size.minDimension
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = n * RADIUS_FRAC
        val arcSize = Size(radius * 2f, radius * 2f)
        val topLeft = Offset(c.x - radius, c.y - radius)

        drawArc(
            color = trackColor.copy(alpha = 0.10f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = n * MAX_W_FRAC * 0.55f, cap = StrokeCap.Round),
        )

        rotate(degrees = rotation, pivot = c) {
            for (s in segments) {
                drawArc(
                    color = s.color,
                    startAngle = s.startAngle,
                    sweepAngle = s.sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    alpha = s.glowAlpha,
                    style = Stroke(width = n * s.glowWidthFrac, cap = StrokeCap.Round),
                )
            }
            for (s in segments) {
                drawArc(
                    color = s.color,
                    startAngle = s.startAngle,
                    sweepAngle = s.sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    alpha = s.alpha,
                    style = Stroke(width = n * s.widthFrac, cap = StrokeCap.Round),
                )
            }

            val headRad = HEAD_SWEEP * PI / 180.0
            drawCircle(
                color = headColor,
                radius = n * MAX_W_FRAC * 0.60f,
                center = Offset(
                    c.x + radius * cos(headRad).toFloat(),
                    c.y + radius * sin(headRad).toFloat(),
                ),
            )
        }
    }
}