package com.financas.convx.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.financas.convx.ui.theme.ConvxColors

/**
 * Superfície Liquid Glass no estilo iOS 26 / Convx.
 * Usa borda especular diagonal (canto superior-esquerdo mais luminoso,
 * inferior-direito mais suave) e preenchimento translúcido sutil.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color = ConvxColors.GlassFill,
    borderColor: Color = ConvxColors.GlassBorder,
    blurRadius: Float = 24f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        tintColor.copy(alpha = (tintColor.alpha * 1.35f).coerceAtMost(1f)),
                        tintColor.copy(alpha = tintColor.alpha * 0.78f),
                        tintColor.copy(alpha = (tintColor.alpha * 1.1f).coerceAtMost(1f))
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        borderColor.copy(alpha = (borderColor.alpha * 1.6f).coerceAtMost(0.55f)),
                        borderColor.copy(alpha = borderColor.alpha * 0.35f),
                        borderColor.copy(alpha = borderColor.alpha * 0.9f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Botão Liquid Glass estilo Convx com borda refrativa diagonal e física elástica (spring).
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    isActive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 520f),
        label = "glass_press"
    )

    val bgBrush = if (isActive) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFE7ECF6).copy(alpha = 0.92f)
            ),
            start = Offset(0f, 0f),
            end = Offset(0f, 120f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.22f else 0.14f),
                Color.White.copy(alpha = if (isPressed) 0.10f else 0.05f),
                Color.White.copy(alpha = if (isPressed) 0.16f else 0.09f)
            ),
            start = Offset(0f, 0f),
            end = Offset(200f, 200f)
        )
    }

    val borderBrush = if (isActive) {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color.White.copy(alpha = 0.65f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.26f)
            ),
            start = Offset(0f, 0f),
            end = Offset(180f, 180f)
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(brush = bgBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun LiquidGlassChip(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        tintColor = Color.White.copy(alpha = 0.06f),
        borderColor = Color.White.copy(alpha = 0.14f),
        contentPadding = contentPadding,
        content = content
    )
}
