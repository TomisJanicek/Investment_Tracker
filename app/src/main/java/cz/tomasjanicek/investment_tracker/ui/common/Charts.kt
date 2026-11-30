package cz.tomasjanicek.investment_tracker.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class ChartSlice(val label: String, val value: Float, val color: Color)

/**
 * Prstencový graf alokace – vlastní Canvas, bez externích knihoven.
 * Mezi dílky je mezera, aby se sousední barvy nemusely spoléhat jen na kontrast.
 */
@Composable
fun DonutChart(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
    thickness: Dp = 22.dp,
    centerTitle: String? = null,
    centerSubtitle: String? = null
) {
    val progress = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val total = slices.sumOf { it.value.toDouble() }.toFloat()

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = thickness.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2, strokePx / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokePx))
            if (total <= 0f) return@Canvas

            val gap = if (slices.size > 1) 2.5f else 0f
            var start = -90f
            slices.forEach { slice ->
                val sweep = 360f * (slice.value / total) * progress.value
                if (sweep > gap) {
                    drawArc(
                        color = slice.color,
                        startAngle = start + gap / 2,
                        sweepAngle = sweep - gap,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokePx, cap = StrokeCap.Butt)
                    )
                }
                start += sweep
            }
        }
        if (centerTitle != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerTitle, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                if (centerSubtitle != null) {
                    Text(
                        centerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Liniový graf vývoje ceny s gradientní výplní a volitelnou referenční
 * přerušovanou čarou (průměrná nákupní cena).
 */
@Composable
fun PriceLineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.secondary,
    referenceValue: Float? = null,
    referenceColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val pointHole = MaterialTheme.colorScheme.surfaceContainerLowest

    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        val all = values + listOfNotNull(referenceValue)
        val min = all.min()
        val max = all.max()
        val range = (max - min).takeIf { it > 0f } ?: (max.coerceAtLeast(1f) * 0.1f)
        val padTop = 12.dp.toPx()
        val padBottom = 12.dp.toPx()
        val chartHeight = size.height - padTop - padBottom
        val lower = min - if (max == min) range / 2 else 0f

        fun y(v: Float) = padTop + chartHeight * (1f - (v - lower) / range)
        fun x(i: Int) = if (values.size == 1) size.width / 2 else size.width * i / (values.size - 1)

        referenceValue?.let { ref ->
            drawLine(
                color = referenceColor.copy(alpha = 0.6f),
                start = Offset(0f, y(ref)),
                end = Offset(size.width, y(ref)),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )
        }

        if (values.size == 1) {
            drawCircle(lineColor, 6.dp.toPx(), Offset(x(0), y(values[0])))
            return@Canvas
        }

        val visibleWidth = size.width * progress.value
        val line = Path()
        values.forEachIndexed { i, v ->
            val px = x(i)
            val py = y(v)
            if (i == 0) line.moveTo(px, py) else {
                // Hladká křivka – kontrolní body v polovině mezi sousedními vzorky.
                val prevX = x(i - 1)
                val prevY = y(values[i - 1])
                val midX = (prevX + px) / 2
                line.cubicTo(midX, prevY, midX, py, px, py)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }

        clipRect(right = visibleWidth) {
            drawPath(
                fill,
                Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f)))
            )
            drawPath(line, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        if (progress.value >= 1f) {
            val last = Offset(x(values.lastIndex), y(values.last()))
            drawCircle(lineColor, 6.dp.toPx(), last)
            drawCircle(pointHole, 3.dp.toPx(), last)
        }
    }
}
