package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.ScenarioResult

@Composable
fun ScenarioGraph(
    scenarios: List<ScenarioResult>,
    currentRate: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (scenarios.isEmpty()) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val textOnSurface = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Annual Interest Rate vs. Total Monthly Cost",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textOnSurface
            )
            Text(
                text = "$currencySymbol/mo",
                style = MaterialTheme.typography.labelMedium,
                color = primaryColor
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val paddingLeft = 60f
                val paddingRight = 30f
                val paddingTop = 20f
                val paddingBottom = 40f

                val graphWidth = size.width - paddingLeft - paddingRight
                val graphHeight = size.height - paddingTop - paddingBottom

                val minRate = scenarios.minOf { it.interestRate }
                val maxRate = scenarios.maxOf { it.interestRate }
                val minPay = scenarios.minOf { it.monthlyPayment }
                val maxPay = scenarios.maxOf { it.monthlyPayment }

                val rateRange = (maxRate - minRate).coerceAtLeast(1.0)
                val payRange = (maxPay - minPay).coerceAtLeast(1.0)

                // Draw Y-axis grid lines (3 steps)
                val ySteps = 3
                for (i in 0..ySteps) {
                    val ratio = i.toFloat() / ySteps
                    val valY = minPay + (payRange * ratio)
                    val canvasY = paddingTop + graphHeight - (ratio * graphHeight)

                    // Draw dashed horizontal line
                    drawLine(
                        color = outlineColor,
                        start = Offset(paddingLeft, canvasY),
                        end = Offset(size.width - paddingRight, canvasY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Y Label
                    drawContext.canvas.nativeCanvas.drawText(
                        "$currencySymbol${String.format("%,.0f", valY)}",
                        5f,
                        canvasY + 4f,
                        android.graphics.Paint().apply {
                            color = textOnSurface.toArgb()
                            textSize = 24f
                            typeface = android.graphics.Typeface.DEFAULT
                        }
                    )
                }

                // Calculate control coordinates for points
                val points = scenarios.map { scenario ->
                    val rX = if (rateRange > 0) (scenario.interestRate - minRate) / rateRange else 0.5
                    val pY = if (payRange > 0) (scenario.monthlyPayment - minPay) / payRange else 0.5

                    val canvasX = paddingLeft + (rX * graphWidth).toFloat()
                    val canvasY = paddingTop + graphHeight - (pY * graphHeight).toFloat()

                    Offset(canvasX, canvasY) to scenario
                }

                // Draw main curve Path
                val curvePath = Path()
                points.forEachIndexed { index, (offset, _) ->
                    if (index == 0) {
                        curvePath.moveTo(offset.x, offset.y)
                    } else {
                        val prevPoint = points[index - 1].first
                        // Cubic curve for smoothness
                        curvePath.cubicTo(
                            (prevPoint.x + offset.x) / 2f, prevPoint.y,
                            (prevPoint.x + offset.x) / 2f, offset.y,
                            offset.x, offset.y
                        )
                    }
                }

                // Draw curve outline
                drawPath(
                    path = curvePath,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Fill gradient area below the curve
                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(points.last().first.x, paddingTop + graphHeight)
                    lineTo(points.first().first.x, paddingTop + graphHeight)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.25f),
                            primaryColor.copy(alpha = 0.0f)
                        ),
                        startY = paddingTop,
                        endY = paddingTop + graphHeight
                    )
                )

                // Draw markers and X labels
                points.forEach { (offset, scenario) ->
                    val isCurrent = Math.abs(scenario.interestRate - currentRate) < 0.05

                    // Draw point marker
                    drawCircle(
                        color = if (isCurrent) primaryColor else textOnSurface.copy(alpha = 0.7f),
                        radius = if (isCurrent) 6.dp.toPx() else 4.dp.toPx(),
                        center = offset
                    )

                    if (isCurrent) {
                        // Extra outer glowing loop for active rate scenario
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.3f),
                            radius = 12.dp.toPx(),
                            center = offset
                        )
                    }

                    // Draw vertical label for X rate
                    drawContext.canvas.nativeCanvas.drawText(
                        "${String.format("%.1f", scenario.interestRate)}%",
                        offset.x - 22f,
                        paddingTop + graphHeight + 30f,
                        android.graphics.Paint().apply {
                            color = (if (isCurrent) primaryColor else textOnSurface).toArgb()
                            textSize = 24f
                            typeface = if (isCurrent) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
                        }
                    )
                }
            }
        }
    }
}
}
