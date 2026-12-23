package com.financas.convx.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.model.FinanceTab
import com.financas.convx.ui.theme.ConvxColors

/**
 * Barra inferior flutuante com lente Liquid Glass deslizável (estilo Convx / iOS 26).
 * Inclui animação elástica (spring), borda prismática de aberração cromática
 * e ícones vetoriais desenhados em Canvas para total nitidez.
 */
@Composable
fun FloatingGlassNavBar(
    activeTab: FinanceTab,
    onSelectTab: (FinanceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = ConvxColors.IsDark
    val tabs = FinanceTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    val barBgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xD61A1D26),
                Color(0xE00F1117)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xE8FFFFFF),
                Color(0xDCF0F2F7)
            )
        )
    }

    val barBorderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.20f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color.Black.copy(alpha = 0.08f),
                Color.Black.copy(alpha = 0.14f)
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .shadow(
                elevation = if (isDark) 20.dp else 14.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.7f else 0.2f)
            )
            .clip(CircleShape)
            .background(barBgBrush)
            .border(width = 1.dp, brush = barBorderBrush, shape = CircleShape)
            .padding(5.dp)
    ) {
        val tabWidth = maxWidth / tabs.size

        // Indicador Liquid Glass deslizável com física spring
        val lensOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.62f,
                stiffness = 380f
            ),
            label = "lens_offset"
        )

        // Sutil pulso de lente ao mover
        val lensScale by animateFloatAsState(
            targetValue = 1.0f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
            label = "lens_scale"
        )

        // Cápsula da Lente (estilo neutro e limpo do Convx)
        val lensBorderBrush = if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.20f),
                    Color.Black.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.90f)
                )
            )
        }

        val lensFillBrush = if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFD5DAE3).copy(alpha = 0.65f),
                    Color(0xFFE8EBF0).copy(alpha = 0.55f),
                    Color(0xFFFFFFFF).copy(alpha = 0.85f)
                )
            )
        }

        Box(
            modifier = Modifier
                .offset(x = lensOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = lensScale
                    scaleY = lensScale
                }
                .shadow(
                    elevation = if (isDark) 6.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(lensFillBrush)
                .border(width = 1.dp, brush = lensBorderBrush, shape = CircleShape)
        )

        // Ícones e labels das abas
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == activeTab
                val contentColor by animateColorAsState(
                    targetValue = when {
                        isSelected && isDark -> Color.White
                        isSelected && !isDark -> Color(0xFF0A84FF)
                        isDark -> Color.White.copy(alpha = 0.62f)
                        else -> Color(0xFF565C6E)
                    },
                    label = "tab_color"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 480f),
                    label = "icon_scale"
                )

                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TabVectorIcon(
                        tab = tab,
                        color = contentColor,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = tab.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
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
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            FinanceTab.ORCAMENTO -> {
                // Carteira minimalista
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                drawCircle(
                    color = color,
                    radius = w * 0.08f,
                    center = Offset(w * 0.70f, h * 0.51f)
                )
            }
            FinanceTab.DIARIOS -> {
                // Calendário / dia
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
                // Cartão de crédito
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
                // Gráfico subindo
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
