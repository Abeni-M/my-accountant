package com.mobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.ui.theme.LocalEthiopianColors

/**
 * Custom vector logo for MY ACCOUNTANT:
 * Three rising fintech bars with a sweeping blue-to-mint growth arrow.
 */
@Composable
fun MyAccountantLogo(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val colors = LocalEthiopianColors.current
    val mint = colors.emeraldPrimary
    val blue = colors.goldAccent

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Three rising bars
        val barWidth = w * 0.17f
        val gap = w * 0.08f
        val startX = w * 0.16f
        val baseY = h * 0.84f

        val barHeights = listOf(h * 0.24f, h * 0.36f, h * 0.50f)
        val barColors = listOf(
            blue.copy(alpha = 0.85f),
            Color(0xFF42B2D5),
            mint
        )

        barHeights.forEachIndexed { index, bh ->
            val x = startX + index * (barWidth + gap)
            drawRoundRect(
                color = barColors[index],
                topLeft = Offset(x, baseY - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth * 0.3f, barWidth * 0.3f)
            )
        }

        // Sweeping growth arrow above the bars
        val arrowPath = Path().apply {
            moveTo(w * 0.14f, h * 0.48f)
            quadraticBezierTo(w * 0.48f, h * 0.38f, w * 0.80f, h * 0.16f)
        }
        drawPath(
            path = arrowPath,
            brush = Brush.linearGradient(
                colors = listOf(blue, mint),
                start = Offset(w * 0.14f, h * 0.48f),
                end = Offset(w * 0.84f, h * 0.16f)
            ),
            style = Stroke(
                width = w * 0.09f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Arrowhead
        val headPath = Path().apply {
            moveTo(w * 0.66f, h * 0.15f)
            lineTo(w * 0.83f, h * 0.14f)
            lineTo(w * 0.78f, h * 0.30f)
        }
        drawPath(
            path = headPath,
            color = mint,
            style = Stroke(
                width = w * 0.085f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun FintechCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalEthiopianColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun FintechPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null
) {
    val colors = LocalEthiopianColors.current
    val bg = containerColor ?: colors.emeraldPrimary
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = Color(0xFF061A14),
            disabledContainerColor = colors.border,
            disabledContentColor = colors.textMuted
        )
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FintechFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEthiopianColors.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.emeraldPrimary else colors.surfaceElevated)
            .border(
                width = 1.dp,
                color = if (selected) colors.emeraldPrimary else colors.border,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF061A14) else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Smooth dual-series area chart for Income (Mint #35D6A3) vs Expense (Rose #FF647C).
 */
@Composable
fun IncomeExpenseAreaChart(
    incomePoints: List<Float>,
    expensePoints: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp
) {
    val colors = LocalEthiopianColors.current
    val incomeColor = colors.income
    val expenseColor = colors.expense
    val gridColor = colors.border.copy(alpha = 0.6f)

    val safeIncome = if (incomePoints.size >= 2) incomePoints else listOf(0f, 0f)
    val safeExpense = if (expensePoints.size >= 2) expensePoints else listOf(0f, 0f)
    val maxVal = (safeIncome + safeExpense).maxOrNull()?.coerceAtLeast(1f) ?: 1f

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 10f
            val padBottom = 8f
            val chartH = h - padTop - padBottom

            // Subtle horizontal grid lines
            for (i in 0..3) {
                val y = padTop + chartH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            fun buildCurve(points: List<Float>): Pair<Path, Path> {
                val linePath = Path()
                val fillPath = Path()
                val stepX = w / (points.size - 1).coerceAtLeast(1)
                val coords = points.mapIndexed { idx, value ->
                    val x = idx * stepX
                    val y = padTop + chartH * (1f - (value / maxVal).coerceIn(0f, 1f))
                    Offset(x, y)
                }

                coords.forEachIndexed { idx, pt ->
                    if (idx == 0) {
                        linePath.moveTo(pt.x, pt.y)
                        fillPath.moveTo(pt.x, h - padBottom)
                        fillPath.lineTo(pt.x, pt.y)
                    } else {
                        val prev = coords[idx - 1]
                        val ctrlX = (prev.x + pt.x) / 2f
                        linePath.cubicTo(ctrlX, prev.y, ctrlX, pt.y, pt.x, pt.y)
                        fillPath.cubicTo(ctrlX, prev.y, ctrlX, pt.y, pt.x, pt.y)
                    }
                }
                fillPath.lineTo(coords.last().x, h - padBottom)
                fillPath.close()
                return linePath to fillPath
            }

            val (expLine, expFill) = buildCurve(safeExpense)
            drawPath(
                path = expFill,
                brush = Brush.verticalGradient(
                    colors = listOf(expenseColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = padTop,
                    endY = h
                )
            )
            drawPath(
                path = expLine,
                color = expenseColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val (incLine, incFill) = buildCurve(safeIncome)
            drawPath(
                path = incFill,
                brush = Brush.verticalGradient(
                    colors = listOf(incomeColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = padTop,
                    endY = h
                )
            )
            drawPath(
                path = incLine,
                color = incomeColor,
                style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        if (labels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Circular progress ring used in BudgetScreen.
 */
@Composable
fun BudgetProgressRing(
    progress: Float,
    spentText: String,
    subtitleText: String,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val colors = LocalEthiopianColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "budgetRing"
    )
    val ringColor = when {
        progress >= 1.0f -> colors.expense
        progress >= 0.8f -> colors.warning
        else -> colors.emeraldPrimary
    }
    val pct = (progress * 100).toInt().coerceAtLeast(0)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)

            drawArc(
                color = colors.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                color = colors.textPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Spent",
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = spentText,
                color = ringColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitleText,
                color = colors.textMuted,
                fontSize = 10.sp
            )
        }
    }
}

data class DonutSlice(
    val label: String,
    val value: Double,
    val color: Color
)

@Composable
fun CategoryDonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp
) {
    val colors = LocalEthiopianColors.current
    val total = slices.sumOf { it.value }.coerceAtLeast(1.0)

    Canvas(modifier = modifier.size(size)) {
        val stroke = 20.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)

        if (slices.isEmpty() || slices.sumOf { it.value } <= 0.0) {
            drawArc(
                color = colors.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            return@Canvas
        }

        var startAngle = -90f
        slices.forEach { slice ->
            val sweep = ((slice.value / total) * 360f).toFloat()
            if (sweep > 0.5f) {
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }
            startAngle += sweep
        }
    }
}
