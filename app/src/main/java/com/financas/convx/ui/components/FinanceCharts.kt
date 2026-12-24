package com.financas.convx.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.ui.theme.ConvxColors
import kotlin.math.roundToInt

data class DonutSlice(
    val key: String,
    val label: String,
    val amount: Double,
    val color: Color
)

data class MonthlyBarPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

@Composable
fun CategoryDonutChart(
    slices: List<DonutSlice>,
    formatValue: (Double) -> String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.amount }.coerceAtLeast(0.01)
    var selectedKey by remember(slices) { mutableStateOf<String?>(null) }
    val selected = slices.firstOrNull { it.key == selectedKey }

    val progress = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeBase = 24.dp.toPx()
                val strokeSelected = 29.dp.toPx()
                val pad = strokeSelected / 2f
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                // Trilho de fundo sutil
                drawArc(
                    color = Color.Gray.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeBase, cap = StrokeCap.Butt)
                )

                var startAngle = -90f
                val gap = if (slices.size > 1) 3.5f else 0f
                slices.forEach { slice ->
                    val fraction = (slice.amount / total).toFloat()
                    val fullSweep = (fraction * 360f - gap).coerceAtLeast(1.5f)
                    val animatedSweep = fullSweep * progress.value
                    val isSel = selectedKey == null || selectedKey == slice.key
                    drawArc(
                        color = if (isSel) slice.color else slice.color.copy(alpha = 0.25f),
                        startAngle = startAngle,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (selectedKey == slice.key) strokeSelected else strokeBase,
                            cap = StrokeCap.Round
                        )
                    )
                    startAngle += fraction * 360f
                }
            }

            // Texto central
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = selected?.label ?: "Total",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ConvxColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatValue(selected?.amount ?: total),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = selected?.color ?: ConvxColors.TextPrimary,
                    maxLines = 1
                )
                if (selected != null) {
                    val pct = ((selected.amount / total) * 100.0).roundToInt()
                    Text(
                        text = "$pct% do total",
                        fontSize = 10.5.sp,
                        color = ConvxColors.TextMuted
                    )
                }
            }
        }

        // Legenda interativa (toque para destacar fatia)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { slice ->
                val pct = ((slice.amount / total) * 100.0).roundToInt()
                val isSelected = selectedKey == slice.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) slice.color.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) slice.color.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            selectedKey = if (selectedKey == slice.key) null else slice.key
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.size(9.dp).background(slice.color, CircleShape))
                        Text(
                            text = slice.label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = ConvxColors.TextPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$pct%",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ConvxColors.TextMuted
                        )
                        Text(
                            text = formatValue(slice.amount),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ConvxColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyComparisonChart(
    points: List<MonthlyBarPoint>,
    modifier: Modifier = Modifier
) {
    val maxVal = points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
    }

    val emerald = ConvxColors.AccentEmerald
    val coral = ConvxColors.AccentCoral
    val gridColor = ConvxColors.GlassBorderSubtle

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Evolução (6 meses)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).background(emerald, CircleShape))
                    Text("Entra", fontSize = 11.sp, color = ConvxColors.TextMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).background(coral, CircleShape))
                    Text("Sai", fontSize = 11.sp, color = ConvxColors.TextMuted)
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            val w = size.width
            val h = size.height
            // Linhas horizontais sutis
            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
            if (points.isEmpty()) return@Canvas
            val groupW = w / points.size
            val barW = (groupW * 0.28f).coerceAtMost(14.dp.toPx())
            val gap = 4.dp.toPx()

            points.forEachIndexed { idx, pt ->
                val centerX = groupW * idx + groupW / 2f
                val incH = ((pt.income / maxVal).toFloat() * h * 0.92f * progress.value).coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
                val expH = ((pt.expense / maxVal).toFloat() * h * 0.92f * progress.value).coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)

                if (incH > 0f) {
                    drawRoundRect(
                        color = emerald,
                        topLeft = Offset(centerX - barW - gap / 2f, h - incH),
                        size = Size(barW, incH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        color = coral,
                        topLeft = Offset(centerX + gap / 2f, h - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = ConvxColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
