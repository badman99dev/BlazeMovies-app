package com.movie.app.best.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.data.settings.UnblurState

/**
 * Wraps [content] and, when [enabled], shows a black pill on a long press. When the
 * [unblurKey] is still blurred the pill reads "Unblur" and reveals it; when it is
 * already unblurred the pill reads "Blur" and re-blurs it. The long-press gesture
 * never consumes normal taps or scrolls, so existing click / swipe behaviour on the
 * wrapped content is preserved.
 */
@Composable
fun InlineUnblurWrap(
    unblurKey: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    unblurLabel: String = "Unblur",
    blurLabel: String = "Blur",
    content: @Composable () -> Unit
) {
    var showPill by remember { mutableStateOf(false) }
    val revealed = UnblurState.isRevealed(unblurKey)

    Box(
        modifier = modifier.pointerInput(unblurKey, enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val isLongPress = try {
                    withTimeout(viewConfiguration.longPressTimeoutMillis) {
                        waitForUpOrCancellation()
                        false
                    }
                } catch (_: PointerEventTimeoutCancellationException) {
                    true
                }
                if (isLongPress) {
                    down.consume()
                    showPill = true
                }
            }
        }
    ) {
        content()
        if (enabled && showPill) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                UnblurPill(
                    icon = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    label = if (revealed) blurLabel else unblurLabel,
                    onClick = {
                        showPill = false
                        if (revealed) UnblurState.hide(unblurKey) else UnblurState.reveal(unblurKey)
                    }
                )
            }
        }
    }
}

@Composable
fun UnblurPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Unblur",
    icon: ImageVector = Icons.Default.Visibility
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.92f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
