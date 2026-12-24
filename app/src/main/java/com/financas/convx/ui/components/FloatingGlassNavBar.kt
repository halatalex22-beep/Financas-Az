package com.financas.convx.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.financas.convx.model.FinanceTab
import com.financas.convx.ui.theme.ConvxColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh

private val LocalTabScale = staticCompositionLocalOf { { 1f } }

/**
 * Dock inferior flutuante Liquid Glass estilo iOS 26 / Convx:
 * - Esquerda: cápsula principal com as 4 abas e lente arrastável com aberração cromática
 * - Direita (separado): botão circular flutuante Liquid Glass do Perfil / Minha Conta
 */
@Composable
fun FloatingGlassNavBar(
    activeTab: FinanceTab,
    onSelectTab: (FinanceTab) -> Unit,
    onOpenProfile: () -> Unit,
    backdrop: Backdrop,
    hapticsEnabled: Boolean = true,
    avatarBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val isLightTheme = !ConvxColors.IsDark
    val haptic = LocalHapticFeedback.current
    val tabs = FinanceTab.entries
    val tabsCount = tabs.size
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    val accentColor = ConvxColors.Accent
    val containerColor = if (isLightTheme) {
        Color(0xFFFFFFFF).copy(alpha = 0.54f)
    } else {
        Color(0xFF14161D).copy(alpha = 0.42f)
    }
    val baseIconColor = if (isLightTheme) Color(0xFF1C202B) else Color.White.copy(alpha = 0.80f)

    val tabsBackdrop = rememberLayerBackdrop()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cápsula principal de navegação (esquerda)
        BoxWithConstraints(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            val density = LocalDensity.current
            val tabWidth = with(density) {
                (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
            }

            val offsetAnimation = remember { Animatable(0f) }
            val panelOffset by remember(density) {
                derivedStateOf {
                    val fraction = (offsetAnimation.value / constraints.maxWidth.coerceAtLeast(1)).fastCoerceIn(-1f, 1f)
                    with(density) {
                        5f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                    }
                }
            }

            val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
            val animationScope = rememberCoroutineScope()
            var currentIndex by remember { mutableIntStateOf(selectedIndex) }
            var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }

            val dampedDragAnimation = remember(animationScope) {
                DampedDragAnimation(
                    animationScope = animationScope,
                    initialValue = selectedIndex.toFloat(),
                    valueRange = 0f..(tabsCount - 1).toFloat(),
                    visibilityThreshold = 0.001f,
                    initialScale = 1f,
                    pressedScale = 78f / 56f,
                    onDragStarted = {},
                    onDragStopped = {
                        val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                        if (hapticsEnabled && targetIndex != currentIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        currentIndex = targetIndex
                        animateToValue(targetIndex.toFloat())
                        onSelectTab(tabs[targetIndex])
                        animationScope.launch {
                            offsetAnimation.animateTo(0f, spring(1f, 320f, 0.5f))
                        }
                    },
                    onDrag = { _, dragAmount ->
                        val nextVal = (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                        val hovered = nextVal.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                        if (hapticsEnabled && hovered != lastHapticIndex) {
                            lastHapticIndex = hovered
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        updateValue(nextVal)
                        animationScope.launch {
                            offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                        }
                    }
                )
            }

            LaunchedEffect(selectedIndex) {
                if (currentIndex != selectedIndex) {
                    currentIndex = selectedIndex
                    lastHapticIndex = selectedIndex
                    dampedDragAnimation.animateToValue(selectedIndex.toFloat())
                }
            }
            LaunchedEffect(dampedDragAnimation) {
                snapshotFlow { currentIndex }
                    .drop(1)
                    .collectLatest { index ->
                        dampedDragAnimation.animateToValue(index.toFloat())
                        onSelectTab(tabs[index])
                    }
            }

            val interactiveHighlight = remember(animationScope) {
                InteractiveHighlight(
                    animationScope = animationScope,
                    position = { size, _ ->
                        Offset(
                            if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                            else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                            size.height / 2f
                        )
                    }
                )
            }

            val tabsRowContent: @Composable RowScope.() -> Unit = {
                tabs.forEachIndexed { idx, tab ->
                    LiquidTabCell(
                        tab = tab,
                        color = baseIconColor,
                        onClick = {
                            if (hapticsEnabled && currentIndex != idx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            currentIndex = idx
                            lastHapticIndex = idx
                            onSelectTab(tab)
                        }
                    )
                }
            }

            // 1. Cápsula base translúcida que refrata o conteúdo atrás
            Row(
                Modifier
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(12f.dp.toPx())
                            lens(
                                refractionHeight = 24f.dp.toPx(),
                                refractionAmount = 24f.dp.toPx(),
                                depthEffect = true
                            )
                        },
                        highlight = { Highlight.Default.copy(alpha = if (isLightTheme) 0.95f else 0.85f) },
                        shadow = { Shadow(radius = 22f.dp, alpha = if (isLightTheme) 0.16f else 0.45f) },
                        innerShadow = { InnerShadow(radius = 8f.dp, alpha = if (isLightTheme) 0.08f else 0.20f) },
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 12f.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .height(64f.dp)
                    .fillMaxWidth()
                    .padding(4f.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = tabsRowContent
            )

            // 2. Camada oculta com ícones na cor de destaque (amostrada pela lente)
            CompositionLocalProvider(
                LocalTabScale provides { lerp(1f, 1.20f, dampedDragAnimation.pressProgress) }
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer { translationX = panelOffset }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(12f.dp.toPx())
                                lens(22f.dp.toPx() * progress, 22f.dp.toPx() * progress)
                            },
                            highlight = {
                                val progress = dampedDragAnimation.pressProgress
                                Highlight.Default.copy(alpha = progress)
                            },
                            onDrawSurface = { drawRect(containerColor) }
                        )
                        .then(interactiveHighlight.modifier)
                        .height(56f.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4f.dp)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically,
                    content = tabsRowContent
                )
            }

            // 3. Lente Liquid Glass deslizável (efeito óptico Convx)
            Box(
                Modifier
                    .padding(horizontal = 4f.dp)
                    .graphicsLayer {
                        translationX =
                            if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                            else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                    }
                    .then(interactiveHighlight.gestureModifier)
                    .then(dampedDragAnimation.modifier)
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                        shape = { Capsule() },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            val factor = lerp(0.58f, 1.08f, progress)
                            lens(
                                refractionHeight = 11f.dp.toPx() * factor,
                                refractionAmount = 16f.dp.toPx() * factor,
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = lerp(0.75f, 1f, progress))
                        },
                        shadow = {
                            val progress = dampedDragAnimation.pressProgress
                            Shadow(radius = 16f.dp, alpha = lerp(0.24f, 0.9f, progress))
                        },
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            InnerShadow(
                                radius = 9f.dp * lerp(0.55f, 1f, progress),
                                alpha = lerp(0.28f, 1f, progress)
                            )
                        },
                        layerBlock = {
                            scaleX = dampedDragAnimation.scaleX
                            scaleY = dampedDragAnimation.scaleY
                            val velocity = dampedDragAnimation.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.22f, 0.22f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.22f, 0.22f)
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(
                                if (isLightTheme) Color.Black.copy(alpha = 0.06f)
                                else Color.White.copy(alpha = 0.12f),
                                alpha = 1f - progress * 0.72f
                            )
                            drawRect(accentColor.copy(alpha = 0.07f * (1f - progress)))
                        }
                    )
                    .height(56f.dp)
                    .fillMaxWidth(1f / tabsCount)
            )
        }

        // Botão circular flutuante de PERFIL separado à direita (estilo iOS 26 / Convx)
        DetachedProfileGlassButton(
            onClick = {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onOpenProfile()
            },
            backdrop = backdrop,
            isLightTheme = isLightTheme,
            iconColor = baseIconColor,
            avatarBitmap = avatarBitmap
        )
    }
}

@Composable
private fun DetachedProfileGlassButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    isLightTheme: Boolean,
    iconColor: Color,
    avatarBitmap: androidx.compose.ui.graphics.ImageBitmap? = null
) {
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }
    val surfaceColor = if (isLightTheme) {
        Color(0xFFFFFFFF).copy(alpha = 0.54f)
    } else {
        Color(0xFF14161D).copy(alpha = 0.42f)
    }

    Box(
        modifier = Modifier
            .size(64.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(12f.dp.toPx())
                    lens(
                        refractionHeight = 20f.dp.toPx(),
                        refractionAmount = 26f.dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = true
                    )
                },
                highlight = { Highlight.Default.copy(alpha = if (isLightTheme) 0.95f else 0.88f) },
                shadow = { Shadow(radius = 22f.dp, alpha = if (isLightTheme) 0.16f else 0.45f) },
                innerShadow = { InnerShadow(radius = 8f.dp, alpha = if (isLightTheme) 0.08f else 0.22f) },
                layerBlock = {
                    val width = size.width
                    val height = size.height
                    val progress = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1.12f, progress)
                    val maxOffset = size.minDimension.coerceAtLeast(1f)
                    val offset = interactiveHighlight.offset
                    translationX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                    val maxDragScale = 5f.dp.toPx() / height.coerceAtLeast(1f)
                    val angle = atan2(offset.y, offset.x)
                    scaleX = scale + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (width / height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                    scaleY = scale + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (height / width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                },
                onDrawSurface = { drawRect(surfaceColor) }
            )
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .then(interactiveHighlight.modifier)
            .then(interactiveHighlight.gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        if (avatarBitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = avatarBitmap,
                contentDescription = "Foto de perfil",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
            )
        } else {
            ProfileVectorIcon(color = iconColor, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ProfileVectorIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Cabeça
        drawCircle(
            color = color,
            radius = w * 0.19f,
            center = Offset(w * 0.50f, h * 0.31f),
            style = stroke
        )
        // Ombros / corpo
        val shoulders = Path().apply {
            moveTo(w * 0.17f, h * 0.84f)
            cubicTo(
                w * 0.17f, h * 0.62f,
                w * 0.83f, h * 0.62f,
                w * 0.83f, h * 0.84f
            )
        }
        drawPath(shoulders, color = color, style = stroke)
    }
}

@Composable
private fun RowScope.LiquidTabCell(
    tab: FinanceTab,
    color: Color,
    onClick: () -> Unit
) {
    val scale = LocalTabScale.current
    Column(
        modifier = Modifier
            .clip(Capsule())
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val s = scale()
                scaleX = s
                scaleY = s
            },
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TabVectorIcon(tab = tab, color = color, modifier = Modifier.size(20.dp))
        Text(
            text = tab.label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun TabVectorIcon(
    tab: FinanceTab,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.95.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            FinanceTab.ORCAMENTO -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                drawCircle(color = color, radius = w * 0.08f, center = Offset(w * 0.70f, h * 0.51f))
            }
            FinanceTab.DIARIOS -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.12f, h * 0.20f),
                    size = Size(w * 0.76f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.12f, h * 0.40f), Offset(w * 0.88f, h * 0.40f), strokeWidth = stroke.width)
                drawLine(color, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.24f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.24f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            FinanceTab.PARCELAS -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.08f, h * 0.22f),
                    size = Size(w * 0.84f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.08f, h * 0.42f), Offset(w * 0.92f, h * 0.42f), strokeWidth = stroke.width)
                drawLine(color, Offset(w * 0.22f, h * 0.62f), Offset(w * 0.44f, h * 0.62f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            FinanceTab.INVESTIMENTOS -> {
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.74f)
                    lineTo(w * 0.38f, h * 0.48f)
                    lineTo(w * 0.58f, h * 0.62f)
                    lineTo(w * 0.88f, h * 0.26f)
                }
                drawPath(path, color = color, style = stroke)
                drawLine(color, Offset(w * 0.68f, h * 0.26f), Offset(w * 0.88f, h * 0.26f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.88f, h * 0.26f), Offset(w * 0.88f, h * 0.46f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
    }
}
