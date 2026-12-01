package com.sohamdev.mobhealth.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

data class ChartPoint(
    val timestampMs: Long,
    val value: Float
)

@Composable
fun MetricLineChart(
    points: List<ChartPoint>,
    lineColor: Color,
    unitSuffix: String,
    fixedMin: Float? = null,
    fixedMax: Float? = null,
    emptyMessage: String = "Collecting readings… At least 2 samples are needed to plot trends.",
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Text(
            text = emptyMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val rawMin = points.minOf { it.value }
    val rawMax = points.maxOf { it.value }
    val minVal = fixedMin ?: (rawMin - 1f)
    val maxVal = fixedMax ?: (rawMax + 1f).coerceAtLeast(minVal + 1f)
    val range = (maxVal - minVal).coerceAtLeast(1f)

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Max: ${"%.1f".format(rawMax)}$unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Min: ${"%.1f".format(rawMin)}$unitSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 8.dp.toPx()
            val padBottom = 8.dp.toPx()
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

            // Horizontal guide lines
            for (i in 0..2) {
                val y = padTop + (usableH * i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val minT = points.first().timestampMs
            val maxT = points.last().timestampMs
            val spanT = (maxT - minT).coerceAtLeast(1L).toFloat()

            val coords = points.mapIndexed { idx, p ->
                val x = if (spanT > 0f && maxT > minT) {
                    ((p.timestampMs - minT) / spanT) * w
                } else {
                    (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
                }
                val normY = ((p.value - minVal) / range).coerceIn(0f, 1f)
                val y = padTop + usableH * (1f - normY)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    lineTo(coords[i].x, coords[i].y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Latest sample dot
            val last = coords.last()
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = last
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTimestamp(points.first().timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatTimestamp(points.last().timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

