package com.example.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Lightweight Material 3 Expressive physics-based spring tokens & shape helpers.
 */
object ExpressiveMotion {
    val spatialDefault: FiniteAnimationSpec<IntSize> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )

    val spatialSlide: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )

    val effectsDefault: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val iconSpin: FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )

    val shapeSpring: FiniteAnimationSpec<Dp> = spring(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessMedium
    )
}

@Composable
fun rememberExpressiveButtonShape(
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    restRadius: Dp = 24.dp,
    pressedRadius: Dp = 12.dp
): Pair<Shape, MutableInteractionSource> {
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) pressedRadius else restRadius,
        animationSpec = ExpressiveMotion.shapeSpring,
        label = "expressive_button_radius"
    )
    return RoundedCornerShape(cornerRadius) to interactionSource
}
