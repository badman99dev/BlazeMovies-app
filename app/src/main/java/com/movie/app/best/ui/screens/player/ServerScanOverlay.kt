package com.movie.app.best.ui.screens.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.movie.app.best.data.model.ServerScanRow
import com.movie.app.best.ui.components.BlazeBufferingIndicator
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---- Aurora palette (saturated) ----
private val AuroraTeal = Color(0xFF1BF5D2)
private val AuroraTealDeep = Color(0xFF00806B)
private val AuroraRose = Color(0xFFFF5C9E)
private val AuroraRoseDeep = Color(0xFF96024A)
private val AuroraIndigo = Color(0xFF93A0FF)
private val AuroraIndigoDeep = Color(0xFF2A2C86)
private val AuroraCyan = Color(0xFF35DCFF)
private val AuroraCyanDeep = Color(0xFF046A93)
private val AuroraCyanLight = Color(0xFFC6F4FF)
private val CardBgTop = Color(0xFF08170F)
private val CardBgBottom = Color(0xFF020A05)

private fun statusColor(status: String): Color = when (status) {
    "found" -> AuroraTeal
    "fail" -> AuroraRose
    "na" -> AuroraIndigo
    else -> AuroraCyan
}

private fun statusDeep(status: String): Color = when (status) {
    "found" -> AuroraTealDeep
    "fail" -> AuroraRoseDeep
    "na" -> AuroraIndigoDeep
    else -> AuroraCyanDeep
}

/**
 * Live "scanning servers" animation shown over the (blurred) poster while the hub resolves.
 * Resolving → the app's own Blaze comet-arc buffering indicator (Aurora cyan);
 * found → teal gem ✓ with ripple + spark burst; fail → rose gem ✕ with a shake; na → indigo gem –.
 * Frosted-glass "gem" badges carry the status; subtitle flips to "Ready to play" once settled.
 */
@Composable
fun ServerScanOverlay(
    modifier: Modifier = Modifier,
    title: String,
    rows: List<ServerScanRow>,
    posterUrl: String? = null
) {
    val total = rows.size
    val settled = rows.count { it.status != "resolving" }
    val foundCount = rows.count { it.status == "found" }
    val allSettled = total > 0 && settled == total
    val progress by animateFloatAsState(
        targetValue = if (total == 0) 0f else settled.toFloat() / total.toFloat(),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "scanProgress"
    )
    val animatedSettled by animateIntAsState(
        targetValue = settled,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "scanCount"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Background: blurred poster (fallback to dark radial) + scrim
        if (!posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xCC000000), Color(0xE6000000), Color(0xCC000000))
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(Color(0xFF04141A), Color.Black), radius = 1400f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title.ifBlank { "Preparing stream" },
                color = Color(0xFFE8F5EC),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(4.dp))
            Crossfade(targetState = allSettled, label = "scanSubtitle") { ready ->
                Text(
                    text = if (ready) "Ready to play" else "Scanning high-speed servers...",
                    color = if (ready) AuroraTeal else Color(0xFF7F98C9),
                    fontSize = 13.sp,
                    fontWeight = if (ready) FontWeight.Bold else FontWeight.Normal
                )
            }
            Spacer(Modifier.height(12.dp))

            // Progress bar: Aurora gradient fill + comet head + segment ticks
            BoxWithConstraints(modifier = Modifier.fillMaxWidth(0.7f)) {
                val trackW = maxWidth
                val clamped = progress.coerceIn(0f, 1f)
                Box(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color(0xFF12160F))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AuroraCyanDeep, AuroraCyan, AuroraCyanLight)
                                )
                            )
                    )
                    // segment ticks (one per server)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        for (i in 1 until total) {
                            val x = size.width * i / total
                            drawLine(
                                color = Color.White.copy(alpha = if (i <= settled) 0.85f else 0.20f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                    }
                    // comet head
                    if (clamped > 0.02f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = trackW * clamped - 5.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.7f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("$animatedSettled ANALYZED", color = Color(0xFF8FA39A), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(
                    text = when {
                        total == 0 -> "\u25CF\u25CF\u25CF"
                        settled < total -> "${total - animatedSettled} REMAINING"
                        else -> "DONE \u00B7 $foundCount FOUND"
                    },
                    color = if (total == 0 || settled < total) AuroraCyan else AuroraTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                // ambient aurora glow behind the row
                val auraTransition = rememberInfiniteTransition(label = "aura")
                val auraAlpha by auraTransition.animateFloat(
                    initialValue = 0.05f,
                    targetValue = 0.13f,
                    animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                    label = "auraAlpha"
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                listOf(AuroraTeal.copy(alpha = auraAlpha), Color.Transparent)
                            )
                        )
                )

                if (rows.isEmpty()) {
                    InitialisingChip()
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        itemsIndexed(rows, key = { _, r -> r.name }) { index, row ->
                            ServerScanCard(row = row, index = index)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color.Black,
                                0.12f to Color.Transparent,
                                0.88f to Color.Transparent,
                                1f to Color.Black
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun InitialisingChip() {
    val t = rememberInfiniteTransition(label = "initPulse")
    val alpha by t.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "initAlpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF04141A).copy(alpha = 0.9f))
                .border(1.dp, AuroraCyan.copy(alpha = 0.35f * alpha), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BlazeBufferingIndicator(size = 16.dp, accent = AuroraCyan, headColor = Color.White)
            Spacer(Modifier.size(8.dp))
            Text(
                text = "Initialising...",
                color = AuroraCyanLight.copy(alpha = alpha),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
private fun ServerScanCard(row: ServerScanRow, index: Int) {
    val color = statusColor(row.status)
    val deep = statusDeep(row.status)
    val isResolving = row.status == "resolving"

    // Staggered entrance.
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 55L)
        appear.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }

    // Settle pop.
    val pop = remember { Animatable(1f) }
    // Found fx: ripple + spark burst.
    val burst = remember { Animatable(0f) }
    // Fail fx: shake.
    val shake = remember { Animatable(0f) }

    LaunchedEffect(row.status) {
        if (!isResolving) {
            pop.snapTo(0.72f)
            pop.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
            if (row.status == "found") {
                burst.snapTo(0f)
                burst.animateTo(1f, tween(620, easing = LinearEasing))
            }
            if (row.status == "fail") {
                shake.snapTo(0f)
                shake.animateTo(1f, tween(320, easing = LinearEasing))
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "pulse$index")
    val glow by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1100 + index * 90, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow$index"
    )
    val breathe by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe$index"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            alpha = appear.value
            translationY = (1f - appear.value) * 12.dp.toPx()
            val s = 0.9f + 0.1f * appear.value
            scaleX = s
            scaleY = s
            translationX = if (shake.value > 0f) {
                sin(shake.value * PI * 6f).toFloat() * (1f - shake.value) * 3.dp.toPx()
            } else 0f
        }
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer {
                    val sc = if (isResolving) breathe else pop.value
                    scaleX = sc
                    scaleY = sc
                }
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(CardBgTop, CardBgBottom)))
                .border(
                    1.dp,
                    color.copy(alpha = if (isResolving) 0.55f else 0.34f),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // top-edge sheen
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)))
            )

            if (isResolving) {
                FaceSweep()
                BlazeBufferingIndicator(size = 44.dp, accent = color, headColor = Color.White, trackColor = Color.White)
            } else {
                GemBadge(status = row.status, color = color, deep = deep, glow = glow)
            }

            if (row.status == "found") {
                FoundFx(progress = burst.value, color = color)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = row.name.replaceFirstChar { it.uppercase() },
            color = when (row.status) {
                "fail" -> Color(0xFFFFB3B3)
                "na" -> Color(0xFFAEB8C4)
                else -> Color(0xFFBFF0D0)
            },
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = when (row.status) {
                "found" -> if (row.elapsedMs > 0) "${row.elapsedMs / 1000.0}s" else "found"
                "fail" -> row.error?.take(12) ?: "failed"
                "na" -> "n/a"
                else -> "resolving"
            },
            color = color.copy(alpha = 0.78f),
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Frosted "gem" status badge: specular highlight + rim light + inner shadow + crisp icon. */
@Composable
private fun GemBadge(status: String, color: Color, deep: Color, glow: Float) {
    Canvas(modifier = Modifier.size(27.dp)) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        // gem body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color, deep),
                center = Offset(c.x, c.y + r * 0.7f),
                radius = r * 1.8f
            ),
            radius = r,
            center = c
        )
        // specular highlight (top-left)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.7f), Color.Transparent),
                center = Offset(c.x - r * 0.36f, c.y - r * 0.42f),
                radius = r * 0.95f
            ),
            radius = r,
            center = c
        )
        // inner bottom shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                center = Offset(c.x, c.y - r * 0.55f),
                radius = r * 1.9f
            ),
            radius = r,
            center = c
        )
        // rim light
        drawCircle(
            color = color.copy(alpha = (0.45f + 0.35f * glow).coerceIn(0f, 1f)),
            radius = r - 0.5.dp.toPx(),
            center = c,
            style = Stroke(width = 1.dp.toPx())
        )

        // icon
        val iconColor = if (status == "found") Color(0xFF03251A) else Color.White
        val stroke = 2.6.dp.toPx()
        val w = size.width
        val h = size.height
        val path = Path()
        when (status) {
            "found" -> {
                path.moveTo(w * 0.30f, h * 0.52f)
                path.lineTo(w * 0.44f, h * 0.66f)
                path.lineTo(w * 0.72f, h * 0.34f)
            }
            "fail" -> {
                path.moveTo(w * 0.34f, h * 0.34f)
                path.lineTo(w * 0.66f, h * 0.66f)
                path.moveTo(w * 0.66f, h * 0.34f)
                path.lineTo(w * 0.34f, h * 0.66f)
            }
            else -> {
                path.moveTo(w * 0.33f, h * 0.5f)
                path.lineTo(w * 0.67f, h * 0.5f)
            }
        }
        drawPath(
            path = path,
            color = iconColor,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/** Diagonal light sweep across the card face while resolving. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.FaceSweep() {
    val t = rememberInfiniteTransition(label = "faceSweep")
    val x by t.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "faceSweepX"
    )
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(26.dp)
            .graphicsLayer { translationX = x * 100.dp.toPx() }
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent)
                )
            )
    )
}

/** Found feedback: expanding ring + white star ring + radial spark burst. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.FoundFx(progress: Float, color: Color) {
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val base = size.minDimension * 0.19f
        // expanding ring
        drawCircle(
            color = color.copy(alpha = (1f - p) * 0.9f),
            radius = base * (0.6f + 2.3f * p),
            center = c,
            style = Stroke(width = 2.dp.toPx())
        )
        // star ring
        drawCircle(
            color = Color.White.copy(alpha = 1f - p),
            radius = base * (0.4f + 1.8f * p),
            center = c,
            style = Stroke(width = 2.dp.toPx())
        )
        // spark particles
        val dist = 27.dp.toPx() * p
        for (i in 0 until 7) {
            val ang = (2.0 * PI * i / 7.0).toFloat()
            drawCircle(
                color = color.copy(alpha = 1f - p),
                radius = 2.5.dp.toPx(),
                center = Offset(c.x + cos(ang) * dist, c.y + sin(ang) * dist)
            )
        }
    }
}
