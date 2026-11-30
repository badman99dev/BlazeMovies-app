package com.movie.app.best.ui.screens.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * YouTube / Material style morphing Play-to-Pause icon with rounded outer corners.
 * Performs dual-polygon SVG path morphing between Play (▶) and Pause (⏸). The play
 * triangle's left corners and the pause bars are rounded, while the play tip stays
 * sharp (YouTube-style) so there is no rounded→sharp pop on the first morph frame.
 *
 * - When isPlaying is false (paused): displays Play ▶
 * - When isPlaying is true (playing): displays Pause ⏸
 * - Transitions smoothly via 250ms FastOutSlowInEasing path interpolation.
 */
@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color = Color.White,
) {
    val progress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "PlayPauseMorphProgress",
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = if (isPlaying) "Pause" else "Play"
            }
    ) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val corner = 1.7f * min(sx, sy)

        fun lerp(start: Float, stop: Float, fraction: Float): Float =
            start + (stop - start) * fraction

        // Left Polygon (Left half of Play triangle -> Left Pause bar)
        val leftPolygon = listOf(
            Offset(lerp(8f, 6f, progress) * sx, 19f * sy),
            Offset(lerp(19f, 10f, progress) * sx, lerp(12f, 19f, progress) * sy),
            Offset(lerp(19f, 10f, progress) * sx, lerp(12f, 5f, progress) * sy),
            Offset(lerp(8f, 6f, progress) * sx, 5f * sy),
        )

        // Right Polygon (Right half of Play triangle -> Right Pause bar)
        val rightPolygon = listOf(
            Offset(lerp(8f, 14f, progress) * sx, 19f * sy),
            Offset(lerp(19f, 18f, progress) * sx, lerp(12f, 19f, progress) * sy),
            Offset(lerp(19f, 18f, progress) * sx, lerp(12f, 5f, progress) * sy),
            Offset(lerp(8f, 14f, progress) * sx, 5f * sy),
        )

        drawPath(path = roundedPolygonPath(leftPolygon, corner), color = tint)
        drawPath(path = roundedPolygonPath(rightPolygon, corner), color = tint)
    }
}

/**
 * Builds a closed path from [points] with every corner rounded by [radius] (clamped to
 * half of the shortest adjacent edge). Consecutive duplicate points are collapsed, so the
 * degenerate tip of the play triangle is merged into a single rounded vertex.
 */
private fun roundedPolygonPath(points: List<Offset>, radius: Float): Path {
    val path = Path()

    // NOTE: duplicate points are intentionally NOT collapsed. The play triangle's tip is
    // two coincident points, which keeps the tip sharp (YouTube-style) instead of rounding
    // it and then popping to sharp on the first morph frame.
    val n = points.size
    if (n < 3) {
        if (n == 2) {
            path.moveTo(points[0].x, points[0].y)
            path.lineTo(points[1].x, points[1].y)
        }
        return path
    }

    val inset = ArrayList<Offset>(n) // point where we stop, coming into the corner
    val outset = ArrayList<Offset>(n) // point where we leave the corner
    for (i in 0 until n) {
        val p = points[i]
        val prev = points[(i - 1 + n) % n]
        val next = points[(i + 1) % n]
        val dPrev = (prev - p).getDistance()
        val dNext = (next - p).getDistance()
        val r = min(radius, min(dPrev, dNext) / 2f)
        val dirIn = if (dPrev > 0f) (prev - p) / dPrev else Offset.Zero
        val dirOut = if (dNext > 0f) (next - p) / dNext else Offset.Zero
        inset.add(p + dirIn * r)
        outset.add(p + dirOut * r)
    }

    path.moveTo(outset[0].x, outset[0].y)
    for (i in 1..n) {
        val idx = i % n
        path.lineTo(inset[idx].x, inset[idx].y)
        path.quadraticTo(points[idx].x, points[idx].y, outset[idx].x, outset[idx].y)
    }
    path.close()
    return path
}
