package com.movie.app.best.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tactile press feedback: the surface springs down to [pressedScale] while held.
 * An optional coloured [glowColor] adds a soft cast shadow; leave it null for a
 * plain scale-only reaction (the default).
 */
class PremiumPress(val pressed: Boolean, val modifier: Modifier)

@Composable
fun rememberPremiumPress(
    interactionSource: InteractionSource,
    shape: Shape,
    pressedScale: Float = 0.94f,
    glowColor: Color? = null,
    glowElevation: Dp = 18.dp,
): PremiumPress {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "premium_press_scale"
    )
    var modifier: Modifier = Modifier.scale(scale)
    if (glowColor != null) {
        modifier = modifier.shadow(
            elevation = if (pressed) glowElevation else 0.dp,
            shape = shape,
            clip = false,
            ambientColor = glowColor,
            spotColor = glowColor
        )
    }
    return PremiumPress(pressed, modifier)
}