package com.financas.convx.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.financas.convx.ui.theme.ConvxColors

/**
 * Seta vetorial pixel-centralizada (< ou >) para evitar desalinhamento
 * de baseline que acontece com caracteres Unicode em botões circulares.
 */
@Composable
fun GlassChevronIcon(
    pointsRight: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Dp = 2.2.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (pointsRight) {
                moveTo(w * 0.36f, h * 0.22f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.36f, h * 0.78f)
            } else {
                moveTo(w * 0.64f, h * 0.22f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.64f, h * 0.78f)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color = ConvxColors.GlassFill,
    borderColor: Color = ConvxColors.GlassBorder,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        tintColor.copy(alpha = (tintColor.alpha * 1.18f).coerceAtMost(1f)),
                        tintColor.copy(alpha = tintColor.alpha * 0.86f),
                        tintColor.copy(alpha = tintColor.alpha.coerceAtMost(1f))
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        borderColor.copy(alpha = (borderColor.alpha * 1.45f).coerceAtMost(0.60f)),
                        borderColor.copy(alpha = borderColor.alpha * 0.32f),
                        borderColor.copy(alpha = borderColor.alpha * 0.92f)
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

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    isActive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = ConvxColors.IsDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 500f),
        label = "glass_press"
    )

    val elevation = if (isPressed) 2.dp else if (isDark) 6.dp else 8.dp
    val ambientShadow = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.12f)
    val spotShadow = if (isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1F2937).copy(alpha = 0.14f)

    val bgBrush = if (isActive) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color(0xFFE5EAF5).copy(alpha = 0.92f)
                ),
                start = Offset(0f, 0f),
                end = Offset(0f, 140f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF232734),
                    Color(0xFF0E1016)
                ),
                start = Offset(0f, 0f),
                end = Offset(0f, 140f)
            )
        }
    } else if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.24f else 0.16f),
                Color.White.copy(alpha = if (isPressed) 0.10f else 0.06f),
                Color.White.copy(alpha = if (isPressed) 0.18f else 0.11f)
            ),
            start = Offset(0f, 0f),
            end = Offset(220f, 220f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.98f else 0.94f),
                Color(0xFFF3F4F8).copy(alpha = if (isPressed) 0.88f else 0.78f),
                Color.White.copy(alpha = if (isPressed) 0.96f else 0.90f)
            ),
            start = Offset(0f, 0f),
            end = Offset(220f, 220f)
        )
    }

    val borderBrush = if (isActive) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0.55f)),
                start = Offset(0f, 0f),
                end = Offset(180f, 180f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.35f), Color(0xFF11131A)),
                start = Offset(0f, 0f),
                end = Offset(180f, 180f)
            )
        }
    } else if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.52f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.32f)
            ),
            start = Offset(0f, 0f),
            end = Offset(180f, 180f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color.Black.copy(alpha = 0.07f),
                Color.Black.copy(alpha = 0.14f)
            ),
            start = Offset(0f, 0f),
            end = Offset(180f, 180f)
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = ambientShadow,
                spotColor = spotShadow
            )
            .clip(shape)
            .background(brush = bgBrush)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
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
    val isDark = ConvxColors.IsDark
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        tintColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
        borderColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
        contentPadding = contentPadding,
        content = content
    )
}
