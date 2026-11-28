package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.data.HeaterKind
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.formatDuration
import com.ackep.klipperphone.data.gcodeDisplayName
import com.ackep.klipperphone.data.roundInt
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.NetworkImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val INFO_STATUS = "status"
private const val INFO_MOVE = "move"
private const val INFO_EXTRUSION = "extrusion"
private const val INFO_TIME = "time"

@Composable
fun JobStatusScreen(
    state: PrinterUiState,
    onNavigate: (String) -> Unit,
    onOpenHeater: (String) -> Unit,
    onPauseResume: () -> Unit,
    onCancel: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit,
    use24h: Boolean = true,
) {
    val dimens = LocalKsDimens.current
    var showCancelConfirm by rememberSaveable { mutableStateOf(false) }
    var showRestartConfirm by rememberSaveable { mutableStateOf(false) }
    var infoMode by rememberSaveable { mutableStateOf(INFO_STATUS) }

    LaunchedEffect(state.printFilename) {
        infoMode = INFO_STATUS
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProgressRing(state.progress, Modifier.size(dimens.font * 7.5f))
                Spacer(Modifier.height(dimens.font * 0.7f))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = dimens.font * 0.7f)
                        .clip(RoundedCornerShape(dimens.font * 0.5f))
                        .background(KsColors.activeDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        KsIcon("printer", dimens.font * 4f, tint = KsColors.textDim)
                        KsText(
                            text = "Thumbnail",
                            size = dimens.font * 0.8f,
                            color = KsColors.textDim,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (state.thumbnailUrl != null) {
                        NetworkImage(
                            url = state.thumbnailUrl,
                            apiKey = state.apiKey,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .padding(start = dimens.font * 0.8f)
            ) {
                val filename = state.printFilename.gcodeDisplayName()
                    .ifBlank { "No active print" }
                KsText(
                    text = filename,
                    size = dimens.font * 1.45f,
                    weight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.printFilename.isNotBlank()) {
                    KsText(
                        text = state.printState.replaceFirstChar { it.uppercase() },
                        size = dimens.font,
                        color = KsColors.textDim,
                        weight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(dimens.font * 0.6f))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (infoMode) {
                        INFO_MOVE -> MoveInfoPanel(
                            state = state,
                            onBack = { infoMode = INFO_STATUS },
                        )
                        INFO_EXTRUSION -> ExtrusionInfoPanel(
                            state = state,
                            onBack = { infoMode = INFO_STATUS },
                        )
                        INFO_TIME -> TimeInfoPanel(
                            state = state,
                            use24h = use24h,
                            onBack = { infoMode = INFO_STATUS },
                        )
                        else -> StatusInfoPanel(
                            state = state,
                            use24h = use24h,
                            onOpenHeater = onOpenHeater,
                            onOpenMove = { infoMode = INFO_MOVE },
                            onOpenExtrusion = { infoMode = INFO_EXTRUSION },
                            onOpenTime = { infoMode = INFO_TIME },
                            onOpenFan = { onNavigate("fan") },
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 4.4f)
                .padding(top = dimens.spacing),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            if (state.printState in setOf("complete", "cancelled", "error")) {
                // After a job finishes or is cancelled only Restart and Main Menu
                // remain, in the same slots Fine Tuning and More occupy.
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
                KsButton(
                    onClick = { showRestartConfirm = true },
                    icon = "refresh",
                    label = "Restart",
                    colorIndex = 3,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = onMainMenu,
                    icon = "complete",
                    label = "Main Menu",
                    colorIndex = 4,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
            } else if (state.isPrinting) {
                KsButton(
                    onClick = onPauseResume,
                    icon = if (state.isPaused) "resume" else "pause",
                    label = if (state.isPaused) "Resume" else "Pause",
                    colorIndex = 1,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { showCancelConfirm = true },
                    icon = "cancel",
                    label = "Cancel",
                    colorIndex = 2,
                    enabled = true,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { onNavigate("fine_tune") },
                    icon = "fine-tune",
                    label = "Fine Tuning",
                    colorIndex = 3,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { onNavigate("more") },
                    icon = "settings",
                    label = "More",
                    colorIndex = 4,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
            } else {
                KsButton(
                    onClick = { onNavigate("files") },
                    icon = "printer",
                    label = "Print",
                    colorIndex = 1,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { onNavigate("fine_tune") },
                    icon = "fine-tune",
                    label = "Fine Tuning",
                    colorIndex = 3,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { onNavigate("more") },
                    icon = "settings",
                    label = "More",
                    colorIndex = 4,
                    iconSize = dimens.font * 1.8f,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showCancelConfirm) {
        ConfirmDialog(
            message = "Cancel the current print?",
            confirmLabel = "Cancel Print",
            onConfirm = onCancel,
            onDismiss = { showCancelConfirm = false },
            danger = true,
        )
    }

    if (showRestartConfirm) {
        ConfirmDialog(
            message = "Are you sure you wish to restart this print?",
            confirmLabel = "Restart Print",
            onConfirm = onRestart,
            onDismiss = { showRestartConfirm = false },
        )
    }
}

/* ------------------------------------------------------------------ */
/* Status grid (mirrors KlipperScreen's job_status create_status_grid) */
/* ------------------------------------------------------------------ */

@Composable
private fun StatusInfoPanel(
    state: PrinterUiState,
    use24h: Boolean,
    onOpenHeater: (String) -> Unit,
    onOpenMove: () -> Unit,
    onOpenExtrusion: () -> Unit,
    onOpenTime: () -> Unit,
    onOpenFan: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val extruder = state.heaters.firstOrNull { it.kind == HeaterKind.EXTRUDER }
    val bed = state.heaters.firstOrNull { it.kind == HeaterKind.BED }
    val fan = state.fans.firstOrNull()
    val hasLayer = state.currentLayer != null && state.totalLayers != null

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(dimens.font * 0.25f),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.35f)) {
            extruder?.let {
                StatusChip(
                    icon = it.icon,
                    text = tempText(it),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenHeater(it.id) },
                )
            }
            bed?.let {
                StatusChip(
                    icon = it.icon,
                    text = tempText(it),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenHeater(it.id) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.35f)) {
            Column(
                modifier = Modifier.weight(3f),
                verticalArrangement = Arrangement.spacedBy(dimens.font * 0.25f),
            ) {
                StatusChip(
                    icon = "speed+",
                    text = speedText(state),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenMove,
                )
                StatusChip(
                    icon = "extrude",
                    text = extrusionText(state),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenExtrusion,
                )
                StatusChip(
                    icon = "z-farther",
                    text = "Z offset: ${fmt(state.zOffset, 3)} mm",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenMove,
                )
            }
            Column(
                modifier = Modifier.weight(2f),
                verticalArrangement = Arrangement.spacedBy(dimens.font * 0.25f),
            ) {
                StatusChip(
                    icon = "home-z",
                    text = zText(state),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenMove,
                )
                if (hasLayer) {
                    StatusChip(
                        icon = "layers",
                        text = "Layer ${state.currentLayer}/${state.totalLayers}",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenMove,
                    )
                }
                if (fan != null) {
                    StatusChip(
                        icon = "fan",
                        text = "${(fan.speed * 100).roundInt()}%",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenFan,
                    )
                }
            }
        }
        StatusChip(
            icon = "clock",
            text = "Elapsed: ${formatDuration(state.totalDuration)}",
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenTime,
        )
        StatusChip(
            icon = "hourglass",
            text = "Left: ${leftWithEta(state, use24h)}",
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenTime,
        )
    }
}

/* ---------------------------------------------------------- */
/* Secondary information panels (move / extrusion / time)     */
/* ---------------------------------------------------------- */

@Composable
private fun MoveInfoPanel(state: PrinterUiState, onBack: () -> Unit) {
    InfoPanel(
        title = "Move",
        backColor = 2,
        onBack = onBack,
        rows = listOf(
            "Speed:" to speedText(state),
            "Acceleration:" to "${state.maxAccel.roundInt()} mm/s²",
            "Position:" to "X: ${fmt(state.position.getOrNull(0) ?: 0.0, 2)}  " +
                "Y: ${fmt(state.position.getOrNull(1) ?: 0.0, 2)}  " +
                "Z: ${fmt(state.position.getOrNull(2) ?: 0.0, 2)}",
            "Z offset:" to "${fmt(state.zOffset, 3)} mm",
            "Height:" to (state.objectHeight?.let { "${fmt(it, 2)} mm" } ?: "-"),
            "Layer:" to if (state.currentLayer != null && state.totalLayers != null) {
                "${state.currentLayer} / ${state.totalLayers}"
            } else "-",
        ),
    )
}

@Composable
private fun ExtrusionInfoPanel(state: PrinterUiState, onBack: () -> Unit) {
    InfoPanel(
        title = "Extrusion",
        backColor = 1,
        onBack = onBack,
        rows = listOf(
            "Flow:" to "${(state.extrudeFactor * 100).roundInt()}%",
            "Flowrate:" to "${fmt(state.flowrate, 1)} mm³/s",
            "Pressure Advance:" to fmt(state.pressureAdvance, 3),
            "Filament used:" to "${fmt(state.filamentUsed / 1000.0, 1)} m",
            "Filament total:" to (state.filamentTotal?.let { "${fmt(it / 1000.0, 1)} m" } ?: "-"),
        ),
    )
}

@Composable
private fun TimeInfoPanel(state: PrinterUiState, use24h: Boolean, onBack: () -> Unit) {
    val progress = state.progress.toDouble()
    val slicer = state.estimatedTime
    val left = leftTime(state)
    val fileTime = if (progress > 0.01 && state.printDuration > 0) {
        state.printDuration / progress
    } else null
    val filamentTime = state.filamentTotal
        ?.takeIf { it > 0 && state.filamentUsed > 0 }
        ?.let { state.printDuration / (state.filamentUsed / it) }
    val total = slicer?.takeIf { it > 0 } ?: (state.printDuration + left)

    InfoPanel(
        title = "Time",
        backColor = 3,
        onBack = onBack,
        rows = listOf(
            "Elapsed:" to formatDuration(state.totalDuration),
            "Left:" to leftWithEta(state, use24h),
            "Total:" to formatDuration(total),
            "Slicer:" to (slicer?.let { formatDuration(it) } ?: "-"),
            "File:" to (fileTime?.let { formatDuration(it) } ?: "-"),
            "Filament:" to (filamentTime?.let { formatDuration(it) } ?: "-"),
        ),
    )
}

@Composable
private fun InfoPanel(
    title: String,
    backColor: Int,
    onBack: () -> Unit,
    rows: List<Pair<String, String>>,
) {
    val dimens = LocalKsDimens.current
    Column(modifier = Modifier.fillMaxSize()) {
        KsText(
            title,
            size = dimens.font * 1.2f,
            weight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = dimens.font * 0.35f),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.5f),
        ) {
            KsButton(
                onClick = onBack,
                icon = "back",
                colorIndex = backColor,
                fill = false,
                iconSize = dimens.font * 1.2f,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(dimens.font * 2.8f),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(dimens.font * 0.3f),
            ) {
                for ((label, value) in rows) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KsText(
                            text = label,
                            size = dimens.font,
                            color = KsColors.textDim,
                            modifier = Modifier.weight(1f),
                        )
                        KsText(
                            text = value,
                            size = dimens.font,
                            weight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/* ---------------------------------------------------------- */
/* Chips and helpers                                           */
/* ---------------------------------------------------------- */

@Composable
private fun StatusChip(
    icon: String? = null,
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val dimens = LocalKsDimens.current
    Row(
        modifier = modifier
            .height(dimens.font * 2.2f)
            .clip(RoundedCornerShape(dimens.font * 0.4f))
            .background(KsColors.listBg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = dimens.font * 0.4f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            KsIcon(icon, dimens.font * 1.25f)
            Spacer(Modifier.width(dimens.font * 0.3f))
        }
        KsText(
            text = text,
            size = dimens.font * 0.95f,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun tempText(heater: Heater): String {
    val current = heater.temperature.roundInt()
    return if (heater.target > 0) {
        "$current/${heater.target.roundInt()}°"
    } else {
        "$current°"
    }
}

private fun speedText(state: PrinterUiState): String {
    val factor = (state.speedFactor * 100).roundInt()
    return "$factor% ${state.liveSpeed.roundInt()}/${state.requestedSpeed.roundInt()} mm/s"
}

private fun zText(state: PrinterUiState): String {
    val z = state.position.getOrNull(2) ?: 0.0
    val height = state.objectHeight
    return if (height != null && height > 0) {
        "Z: ${fmt(z, 2)}/${fmt(height, 2)} mm"
    } else {
        "Z: ${fmt(z, 2)} mm"
    }
}

private fun extrusionText(state: PrinterUiState): String {
    val factor = (state.extrudeFactor * 100).roundInt()
    return "$factor% ${fmt(state.flowrate, 1)} mm³/s"
}

private fun leftTime(state: PrinterUiState): Double =
    state.estimatedTime
        ?.takeIf { it > 0 }
        ?.let { it * (1.0 - state.progress) }
        ?: state.timeLeft

/**
 * KlipperScreen shows "time left | finish time" in the Left indicator and the
 * Time details panel.
 */
private fun leftWithEta(state: PrinterUiState, use24h: Boolean): String {
    val left = leftTime(state)
    if (left <= 0) return formatDuration(left)
    val finish = System.currentTimeMillis() + (left * 1000).toLong()
    val pattern = if (use24h) "HH:mm" else "h:mm a"
    val eta = SimpleDateFormat(pattern, Locale.US).format(Date(finish))
    return "${formatDuration(left)} | $eta"
}

private fun fmt(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)

@Composable
private fun ProgressRing(progress: Float, modifier: Modifier = Modifier) {
    val dimens = LocalKsDimens.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = dimens.font.toPx() * 0.55f
            val inset = stroke / 2
            // KlipperScreen draws this ring with fixed colours, independent of
            // the selected theme: dark track and red progress sector.
            drawArc(
                color = Color(0xFF212121),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke),
            )
            drawArc(
                color = Color(0xFFB71C1C),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
        }
        KsText(
            text = "${(progress * 100).toInt()}%",
            size = dimens.font * 1.5f,
            weight = FontWeight.Bold,
        )
    }
}
