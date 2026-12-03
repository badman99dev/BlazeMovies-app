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

/** Brand tint used by the premium press feedback (glow + border + overlay). */
val PressGlowRed = Color(0xFFE50914)
val PressGlowBorder = Color(0xFFFF787C)

/**
 * Distance-based "G · Premium" press feedback: the surface springs down to 0.94 scale
 * and casts a soft red glow while held. Pair it with an animated red tint overlay and
 * a border colour flash at the call site (using [PremiumPress.pressed]).
 */
class PremiumPress(val pressed: Boolean, val modifier: Modifier)

@Composable
fun rememberPremiumPress(
    interactionSource: InteractionSource,
    shape: Shape,
    glowColor: Color = PressGlowRed,
    pressedScale: Float = 0.94f,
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
    val modifier = Modifier
        .scale(scale)
        .shadow(
            elevation = if (pressed) glowElevation else 0.dp,
            shape = shape,
            clip = false,
            ambientColor = glowColor,
            spotColor = glowColor
        )
    return PremiumPress(pressed, modifier)
}