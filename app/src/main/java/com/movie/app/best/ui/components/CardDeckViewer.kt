package com.movie.app.best.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private const val DECK_WINDOW = 6
private const val FAN_STEP_DP = 30f
private const val FAN_SCALE_STEP = 0.055f

/**
 * Centered, left-fanned card deck.
 *
 * - one finger drag / throw (any direction) advances to the next card
 * - two fingers pinch-zoom / pan the whole card
 * - double-tap toggles zoom
 * - tapping the dimmed area outside the cards dismisses
 * - the deck stops at the last card (no looping)
 */
@Composable
fun CardDeckViewer(
    title: String,
    items: List<String>,
    shouldBlur: Boolean = false,
    onDismiss: () -> Unit
) {
    if (items.isEmpty()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        DeckOverlay(title = title, items = items, shouldBlur = shouldBlur, onDismiss = onDismiss)
    }
}

@Composable
private fun DeckOverlay(
    title: String,
    items: List<String>,
    shouldBlur: Boolean,
    onDismiss: () -> Unit
) {
    val total = items.size
    var start by remember { mutableIntStateOf(0) }
    val stepPx = with(LocalDensity.current) { FAN_STEP_DP.dp.toPx() }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${(start + 1).coerceAtMost(total)} / $total",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val cardW: Dp = (maxWidth - 46.dp).coerceAtMost(258.dp)
                val shotH: Dp = cardW * (9f / 16f)
                val cardH: Dp = shotH + 50.dp
                val end = (start + DECK_WINDOW).coerceAtMost(total)
                for (i in (end - 1) downTo start) {
                    key(i) {
                        DeckCardSlot(
                            url = items[i],
                            displayIndex = i + 1,
                            total = total,
                            isFront = i == start,
                            startIndex = start,
                            cardW = cardW,
                            cardH = cardH,
                            shotH = shotH,
                            stepPx = stepPx,
                            shouldBlur = shouldBlur,
                            canThrow = start < total - 1,
                            onThrown = { start += 1 }
                        )
                    }
                }
            }

            Text(
                text = "Throw any direction · pinch with 2 fingers to zoom · double-tap to zoom",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun DeckCardSlot(
    url: String,
    displayIndex: Int,
    total: Int,
    isFront: Boolean,
    startIndex: Int,
    cardW: Dp,
    cardH: Dp,
    shotH: Dp,
    stepPx: Float,
    shouldBlur: Boolean,
    canThrow: Boolean,
    onThrown: () -> Unit
) {
    val p = (displayIndex - 1 - startIndex).toFloat()
    val animatedP by animateFloatAsState(targetValue = p, animationSpec = tween(340), label = "deckP")
    val baseScale = (1f - animatedP * FAN_SCALE_STEP).coerceAtLeast(0.6f)

    val scope = rememberCoroutineScope()
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var zoomTx by remember { mutableFloatStateOf(0f) }
    var zoomTy by remember { mutableFloatStateOf(0f) }
    var lastTap by remember { mutableLongStateOf(0L) }
    var busy by remember { mutableStateOf(false) }

    // Animations must be launched on the composition scope: the gesture scope
    // (AwaitPointerEventScope) is a restricted suspend scope and cannot call
    // Animatable/animate suspend functions directly.
    fun animateOffsets(toX: Float, toY: Float, spec: AnimationSpec<Float>, onEnd: () -> Unit = {}) {
        val fromX = offsetX
        val fromY = offsetY
        scope.launch {
            animate(0f, 1f, animationSpec = spec) { v, _ ->
                offsetX = fromX + (toX - fromX) * v
                offsetY = fromY + (toY - fromY) * v
            }
            onEnd()
        }
    }

    val frontGesture = if (isFront) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (busy) {
                    var ev = awaitPointerEvent()
                    while (ev.changes.any { it.pressed }) {
                        ev.changes.forEach { it.consume() }
                        ev = awaitPointerEvent()
                    }
                    return@awaitEachGesture
                }

                var multi = false
                var moved = false
                var totalDx = 0f
                var totalDy = 0f
                var last = down.position
                val slop = viewConfiguration.touchSlop

                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.count { it.pressed }
                    if (pressed >= 2) {
                        multi = true
                        val z = event.calculateZoom()
                        val pan = event.calculatePan()
                        val ns = (zoomScale * z).coerceIn(1f, 5f)
                        zoomScale = ns
                        if (ns > 1f) {
                            zoomTx += pan.x
                            zoomTy += pan.y
                        } else {
                            zoomTx = 0f
                            zoomTy = 0f
                        }
                        event.changes.forEach { if (it.pressed) it.consume() }
                    } else if (!multi) {
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.position != last) {
                            val dx = change.position.x - last.x
                            val dy = change.position.y - last.y
                            last = change.position
                            totalDx += dx
                            totalDy += dy
                            if (abs(totalDx) > slop || abs(totalDy) > slop) moved = true
                            if (zoomScale > 1.02f) {
                                zoomTx += dx
                                zoomTy += dy
                            } else {
                                offsetX += dx
                                offsetY += dy
                            }
                            change.consume()
                        }
                    }
                    if (event.changes.none { it.pressed }) break
                }

                if (!multi && !moved) {
                    val now = System.currentTimeMillis()
                    if (now - lastTap < 320L) {
                        lastTap = 0L
                        val to = if (zoomScale > 1.02f) 1f else 2.2f
                        val fromScale = zoomScale
                        val fromTx = zoomTx
                        val fromTy = zoomTy
                        scope.launch {
                            animate(0f, 1f, animationSpec = tween(220)) { v, _ ->
                                zoomScale = fromScale + (to - fromScale) * v
                                zoomTx = fromTx * (1f - v)
                                zoomTy = fromTy * (1f - v)
                            }
                        }
                    } else {
                        lastTap = now
                    }
                } else if (!multi && zoomScale <= 1.02f) {
                    val adx = abs(totalDx)
                    val ady = abs(totalDy)
                    if (moved && (adx > 80f || ady > 80f) && canThrow) {
                        busy = true
                        val dirX = if (adx >= ady) (if (totalDx < 0f) -1f else 1f) else 0f
                        val dirY = if (adx < ady) (if (totalDy < 0f) -1f else 1f) else 0f
                        animateOffsets(dirX * 2600f, dirY * 2600f, tween(230), onEnd = onThrown)
                    } else {
                        animateOffsets(0f, 0f, spring())
                    }
                } else if (multi && zoomScale <= 1.02f) {
                    zoomScale = 1f
                    zoomTx = 0f
                    zoomTy = 0f
                    animateOffsets(0f, 0f, spring())
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        Modifier
            .width(cardW)
            .height(cardH)
            .graphicsLayer {
                if (isFront && zoomScale > 1.02f) {
                    translationX = zoomTx
                    translationY = zoomTy
                    scaleX = zoomScale
                    scaleY = zoomScale
                } else {
                    translationX = -animatedP * stepPx + (if (isFront) offsetX else 0f)
                    translationY = if (isFront) offsetY else 0f
                    rotationZ = if (isFront) (offsetX * 0.05f).coerceIn(-12f, 12f) else 0f
                    scaleX = baseScale
                    scaleY = baseScale
                    alpha = if (isFront) {
                        val d = hypot(offsetX, offsetY)
                        1f - (d / 500f).coerceAtMost(0.6f)
                    } else {
                        (1f - animatedP * 0.11f).coerceAtLeast(0.4f)
                    }
                }
            }
            .then(frontGesture)
    ) {
        MediaCardContent(
            url = url,
            displayIndex = displayIndex,
            total = total,
            shouldBlur = shouldBlur,
            shotH = shotH,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun MediaCardContent(
    url: String,
    displayIndex: Int,
    total: Int,
    shouldBlur: Boolean,
    shotH: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF15151A))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(shotH)
        ) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
            AsyncImage(
                model = url,
                contentDescription = "Screenshot",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (shouldBlur) Modifier.blur(18.dp) else Modifier)
            )
            if (shouldBlur) {
                BlurOverlay(shouldBlur = true, modifier = Modifier.fillMaxSize())
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Still $displayIndex",
                color = Color(0xFFF2F2F5),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.09f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$displayIndex / $total",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}