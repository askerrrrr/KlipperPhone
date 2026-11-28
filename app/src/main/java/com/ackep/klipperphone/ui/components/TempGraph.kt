package com.ackep.klipperphone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

@Composable
fun HeaterGraph(
    heaters: List<Heater>,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalKsDimens.current

    // KlipperScreen's scale: max visible temperature/target * 1.1, rounded up
    // to 10, capped by the configured maximum. The coarse scale step provides
    // hysteresis so the graph does not jump between 200/300 when the target is
    // reached and the temperature slightly overshoots.
    val configuredMax = heaters.maxOfOrNull { it.maxTemp }?.toDouble()
        ?.coerceAtMost(999.0) ?: 300.0
    val rawMax = heaters.maxOfOrNull { heater ->
        val historyMax = heater.history.maxOrNull()?.toDouble() ?: heater.temperature
        val targetMax = heater.targetHistory.maxOrNull()?.toDouble() ?: 0.0
        maxOf(historyMax, targetMax, heater.target)
    } ?: 0.0
    val maxNum = min(
        ceil(rawMax * 1.1 / 10.0) * 10.0,
        configuredMax,
    ).coerceAtLeast(10.0)

    var scaleStep = 10.0
    while (maxNum / scaleStep > 5.0) scaleStep += 10.0
    val lineCount = (maxNum / scaleStep).toInt() + 1
    val topValue = lineCount * scaleStep
    val labelWidth = dimens.font * 1.9f

    Column(modifier = modifier.fillMaxSize()) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .width(labelWidth)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // The graph leaves one scale step of headroom above the last label,
                // like KlipperScreen's heatergraph.
                Spacer(Modifier.height(0.dp))
                for (i in (lineCount - 1) downTo 0) {
                    KsText(
                        text = (scaleStep * i).toInt().toString(),
                        size = dimens.font * 0.8f,
                        color = KsColors.textDim,
                        modifier = Modifier.padding(end = dimens.font * 0.2f),
                    )
                }
            }
            Spacer(Modifier.width(dimens.font * 0.2f))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val w = size.width
                val h = size.height
                val hscale = h / topValue.toFloat()

                for (i in 0 until lineCount) {
                    val y = h - (scaleStep * i).toFloat() * hscale
                    drawLine(
                        color = KsColors.lines.copy(alpha = 0.28f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                    )
                }
                drawLine(
                    color = KsColors.lines.copy(alpha = 0.28f),
                    start = Offset(w / 2, 0f),
                    end = Offset(w / 2, h),
                    strokeWidth = 1f,
                )

                // The target temperature is shown as a translucent filled area
                // under its step curve (KlipperScreen fills the "targets" series).
                for (heater in heaters) {
                    val targets = heater.targetHistory
                    if (!heater.canTarget || targets.size < 2) continue
                    val fillPath = Path()
                    fillPath.moveTo(0f, h)
                    var prevY = h
                    for ((index, value) in targets.withIndex()) {
                        val x = w * index / (targets.size - 1).toFloat()
                        val y = h - (value.coerceIn(0f, topValue.toFloat()) /
                            topValue.toFloat()) * h
                        if (index == 0) {
                            fillPath.lineTo(x, y)
                        } else {
                            fillPath.lineTo(x, prevY)
                            fillPath.lineTo(x, y)
                        }
                        prevY = y
                    }
                    fillPath.lineTo(w, prevY)
                    fillPath.lineTo(w, h)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        color = Color(heater.color).copy(alpha = 0.22f),
                    )
                }

                // Current temperatures are drawn only as lines.
                for (heater in heaters) {
                    val points = heater.history.ifEmpty { listOf(heater.temperature.toFloat()) }
                    if (points.size < 2) continue
                    val path = Path()
                    for ((index, value) in points.withIndex()) {
                        val x = w * index / (points.size - 1).toFloat()
                        val y = h - (value.coerceIn(0f, topValue.toFloat()) / topValue.toFloat()) * h
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = Color(heater.color),
                        style = Stroke(width = dimens.font.toPx() * 0.14f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 1.1f)
                .padding(top = dimens.font * 0.1f),
        ) {
            Spacer(Modifier.width(labelWidth + dimens.font * 0.2f))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("-10m", "-6m", "-3m", "now").forEach {
                    KsText(it, size = dimens.font * 0.75f, color = KsColors.textDim)
                }
            }
        }
    }
}

/**
 * Compact sparkline used in small panels.
 */
@Composable
fun Sparkline(heater: Heater, modifier: Modifier = Modifier) {
    val color = Color(heater.color)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val points = heater.history.ifEmpty { listOf(heater.temperature.toFloat()) }
            if (points.size < 2) return@Canvas
            val maxValue = max(30f, points.max())
            val path = Path()
            points.forEachIndexed { index, value ->
                val x = size.width * index / (points.size - 1).toFloat()
                val y = size.height - (value / maxValue) * size.height
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = 2.dp.toPx()))
        }
    }
}
