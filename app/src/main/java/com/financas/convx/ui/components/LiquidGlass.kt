package com.financas.convx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.financas.convx.ui.theme.ConvxColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Backdrop compartilhado que captura o fundo ambiente do app para
 * que botões internos possam refratar luz em tempo real sem recursão.
 */
val LocalBgBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * Seta vetorial pixel-centralizada (< ou >).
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
                        tintColor.copy(alpha = (tintColor.alpha * 1.15f).coerceAtMost(1f)),
                        tintColor.copy(alpha = tintColor.alpha * 0.85f),
                        tintColor.copy(alpha = tintColor.alpha.coerceAtMost(1f))
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        borderColor.copy(alpha = (borderColor.alpha * 1.3f).coerceAtMost(0.45f)),
                        borderColor.copy(alpha = borderColor.alpha * 0.35f)
                    )
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Botão REAL Liquid Glass usando Kyant0/backdrop (mesma engine do Convx).
 * Refrata, desfoca e ilumina o que está atrás em tempo real via AGSL shader,
 * sem preenchimento opaco escuro artificial.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBgBackdrop.current,
    shape: Shape = Capsule(),
    isActive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = ConvxColors.IsDark
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }

    val accentColor = ConvxColors.Accent
    val surfaceTint = when {
        isActive && isDark -> accentColor
        isActive && !isDark -> Color(0xFF14161E)
        else -> Color.Unspecified
    }
    val glassWash = when {
        isActive -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.06f)
        else -> Color.White.copy(alpha = 0.36f)
    }

    val baseModifier = if (backdrop != null) {
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(6f.dp.toPx())
                lens(
                    refractionHeight = 12f.dp.toPx(),
                    refractionAmount = 22f.dp.toPx(),
                    depthEffect = true,
                    chromaticAberration = true
                )
            },
            highlight = {
                Highlight.Default.copy(
                    alpha = if (isDark) 0.95f else 1.0f
                )
            },
            shadow = {
                Shadow(
                    radius = if (isDark) 14f.dp else 10f.dp,
                    alpha = if (isDark) 0.32f else 0.14f
                )
            },
            innerShadow = {
                InnerShadow(
                    radius = 6f.dp,
                    alpha = if (isDark) 0.25f else 0.14f
                )
            },
            layerBlock = {
                val progress = interactiveHighlight.pressProgress
                val offset = interactiveHighlight.offset
                if (progress != 0f || offset != Offset.Zero) {
                    val width = size.width
                    val height = size.height
                    val scale = lerp(1f, 1f + 4f.dp.toPx() / height.coerceAtLeast(1f), progress)

                    val maxOffset = size.minDimension.coerceAtLeast(1f)
                    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)

                    val maxDragScale = 4f.dp.toPx() / height.coerceAtLeast(1f)
                    val offsetAngle = atan2(offset.y, offset.x)
                    scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (width / height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                    scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (height / width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                }
            },
            onDrawSurface = {
                if (surfaceTint != Color.Unspecified) {
                    drawRect(surfaceTint, blendMode = BlendMode.Hue)
                    drawRect(surfaceTint.copy(alpha = if (isDark) 0.68f else 0.84f))
                } else {
                    drawRect(glassWash)
                }
            }
        )
    } else {
        modifier
            .clip(shape)
            .background(
                if (surfaceTint != Color.Unspecified) surfaceTint
                else if (isDark) Color.White.copy(alpha = 0.10f)
                else Color.White.copy(alpha = 0.72f)
            )
            .border(
                width = 0.75.dp,
                color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f),
                shape = shape
            )
    }

    Box(
        modifier = baseModifier
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .then(interactiveHighlight.modifier)
            .then(interactiveHighlight.gestureModifier)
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
