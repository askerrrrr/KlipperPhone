package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.BedLevel
import com.ackep.klipperphone.data.BedScrew
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.ScrewAdjust
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private data class BedSlot(
    val key: String,
    val icon: String,
    val fx: Double,
    val fy: Double,
)

private val bedSlots = listOf(
    BedSlot("bl", "bed-level-t-l", 0.0, 1.0),
    BedSlot("bm", "bed-level-t-m", 0.5, 1.0),
    BedSlot("br", "bed-level-t-r", 1.0, 1.0),
    BedSlot("lm", "bed-level-l-m", 0.0, 0.5),
    BedSlot("center", "bed-level-center", 0.5, 0.5),
    BedSlot("rm", "bed-level-r-m", 1.0, 0.5),
    BedSlot("fl", "bed-level-b-l", 0.0, 0.0),
    BedSlot("fm", "bed-level-b-m", 0.5, 0.0),
    BedSlot("fr", "bed-level-b-r", 1.0, 0.0),
)

private data class PlacedScrew(
    val screw: BedScrew,
    val x: Double,
    val y: Double,
    val result: ScrewAdjust?,
)

@Composable
fun BedLevelScreen(
    state: PrinterUiState,
    onScript: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val bed = state.bedLevel
    var confirmMotors by rememberSaveable { mutableStateOf(false) }

    if (bed == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(dimens.font * 3f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KsText(
                "Bed level is not configured",
                size = dimens.font * 1.3f,
            )
            Spacer(Modifier.height(dimens.font * 0.5f))
            KsText(
                "Add [bed_screws] or [screws_tilt_adjust] to printer.cfg to enable this panel.",
                size = dimens.font * 0.9f,
                color = KsColors.textDim,
                maxLines = 3,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val placed = remember(bed) { placeScrews(bed) }
    val unmatched = bed.screws.size - placed.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 3f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = { confirmMotors = true },
                icon = "motor-off",
                label = "Disable Motors",
                colorIndex = 3,
                horizontal = true,
                iconSize = dimens.font * 1.4f,
                modifier = Modifier.weight(1f),
            )
            if (bed.mode == "screws_tilt_adjust") {
                KsButton(
                    onClick = {
                        val hasZTilt = state.config?.obj("z_tilt") != null
                        val script = buildString {
                            if (state.homedAxes != "xyz") append("G28\n")
                            if (hasZTilt) append("Z_TILT_ADJUST\n")
                            append("SCREWS_TILT_CALCULATE")
                        }
                        onScript(script)
                    },
                    icon = "refresh",
                    label = "Screws Adjust",
                    colorIndex = 4,
                    horizontal = true,
                    iconSize = dimens.font * 1.4f,
                    modifier = Modifier.weight(1f),
                )
            } else {
                KsButton(
                    onClick = {
                        onScript(if (state.homedAxes == "xyz") "G28" else "G28")
                    },
                    icon = "home",
                    label = "Home",
                    colorIndex = 1,
                    horizontal = true,
                    iconSize = dimens.font * 1.4f,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = dimens.font * 0.4f)
        ) {
            val side = min(maxWidth.value, maxHeight.value).dp
            Column(
                modifier = Modifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(side)
                        .clip(RoundedCornerShape(dimens.font * 0.5f))
                        .background(KsColors.bg)
                        .border(
                            1.dp,
                            KsColors.lines.copy(alpha = 0.25f),
                            RoundedCornerShape(dimens.font * 0.5f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BedGrid(
                        bed = bed,
                        placed = placed,
                        size = side,
                        onMove = { screw, x, y ->
                            val script = buildString {
                                if (state.homedAxes != "xyz") append("G28\n")
                                append("G90\n")
                                append("G1 Z${bed.horizontalMoveZ} F${(bed.liftSpeed * 60).toInt()}\n")
                                append("G1 X$x Y$y F${(bed.horizontalSpeed * 60).toInt()}\n")
                                append("G1 Z${bed.probeHeight} F${(bed.liftSpeed * 60).toInt()}")
                            }
                            onScript(script)
                        },
                    )
                }
            }
        }

        KsText(
            text = if (bed.mode == "screws_tilt_adjust") {
                "Tap a screw position to put the nozzle above it. Press Screws Adjust to measure the bed."
            } else {
                "Tap a screw position to put the nozzle above it. Adjust the bed screws using the paper test."
            },
            size = dimens.font * 0.8f,
            color = KsColors.textDim,
            maxLines = 2,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = dimens.font * 0.2f),
        )
        if (unmatched > 0) {
            KsText(
                text = "$unmatched screw(s) outside the 3×3 layout are not shown",
                size = dimens.font * 0.8f,
                color = KsColors.warning,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmMotors) {
        ConfirmDialog(
            message = "Disable all stepper motors? The bed may drop.",
            confirmLabel = "Disable",
            onConfirm = { onScript("M18") },
            onDismiss = { confirmMotors = false },
            danger = true,
        )
    }
}

@Composable
private fun BedGrid(
    bed: BedLevel,
    placed: Map<String, PlacedScrew>,
    size: androidx.compose.ui.unit.Dp,
    onMove: (BedScrew, Double, Double) -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .size(size),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        for (row in 0..2) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                for (col in 0..2) {
                    val index = row * 3 + col
                    val slot = bedSlots[index]
                    val entry = placed[slot.key]
                    if (entry == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        BedScrewButton(
                            icon = slot.icon,
                            name = entry.screw.displayName,
                            result = entry.result?.let {
                                if (it.isBase) "Reference" else "${it.sign} ${it.adjust}".trim()
                            },
                            isBase = entry.result?.isBase == true,
                            smallAdjust = entry.result?.adjust?.let { adjustmentIsSmall(it) } == true,
                            onClick = { onMove(entry.screw, entry.x, entry.y) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BedScrewButton(
    icon: String,
    name: String,
    result: String?,
    isBase: Boolean,
    smallAdjust: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalKsDimens.current
    val shape = if (KsColors.squareButtons) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(dimens.font * 0.4f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isBase) KsColors.activeDark else KsColors.listBg)
            .then(if (isBase) Modifier.border(1.dp, KsColors.active, shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            KsIcon(icon, dimens.font * 3.4f)
            Spacer(Modifier.height(dimens.font * 0.15f))
            KsText(
                text = name,
                size = dimens.font * 0.68f,
                maxLines = 1,
            )
            if (!result.isNullOrBlank()) {
                Spacer(Modifier.height(dimens.font * 0.08f))
                KsText(
                    text = result,
                    size = dimens.font * 0.68f,
                    color = if (smallAdjust) KsColors.echo else KsColors.text,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun adjustmentIsSmall(adjust: String): Boolean {
    val parts = adjust.split(':')
    if (parts.size != 2) return false
    val minutes = parts[0].toIntOrNull() ?: return false
    val seconds = parts[1].toIntOrNull() ?: return false
    return minutes == 0 && seconds < 6
}


/**
 * Mirrors KlipperScreen's 3x3 slot detection. Coordinates of
 * [screws_tilt_adjust] are probe positions, so the probe offset is added to
 * place the nozzle over the actual screw for the paper test.
 */
private fun placeScrews(bed: BedLevel): Map<String, PlacedScrew> {
    val useOffset = bed.mode == "screws_tilt_adjust"
    val points = bed.screws.map { screw ->
        val x = screw.x + if (useOffset) bed.probeXOffset else 0.0
        val y = screw.y + if (useOffset) bed.probeYOffset else 0.0
        Triple(screw, x, y)
    }
    if (points.isEmpty()) return emptyMap()

    val xs = points.map { it.second }
    val ys = points.map { it.third }
    val minX = xs.min()
    val maxX = xs.max()
    val midX = (minX + maxX) / 2.0
    val minY = ys.min()
    val maxY = ys.max()
    val midY = (minY + maxY) / 2.0
    val maxDistance = max(1.0, floor(min(maxX - minX, maxY - minY) / 3.0))

    val remaining = points.toMutableList()
    val result = mutableMapOf<String, PlacedScrew>()

    fun find(fx: Double, fy: Double): Triple<BedScrew, Double, Double>? {
        if (remaining.isEmpty()) return null
        val targetX = minX + (maxX - minX) * fx
        val targetY = minY + (maxY - minY) * fy
        val closest = remaining.minByOrNull { (_, x, y) -> hypot(x - targetX, y - targetY) }
            ?: return null
        val (_, x, y) = closest
        if (hypot(x - targetX, y - targetY) > maxDistance) return null
        remaining.remove(closest)
        return closest
    }

    for (slot in bedSlots) {
        if (slot.key == "center") continue
        val found = find(slot.fx, slot.fy) ?: continue
        result[slot.key] = PlacedScrew(
            screw = found.first,
            x = found.second,
            y = found.third,
            result = bed.results[found.first.name],
        )
    }
    // The center screw is checked last, like KlipperScreen.
    val center = find(0.5, 0.5)
    if (center != null) {
        result["center"] = PlacedScrew(
            screw = center.first,
            x = center.second,
            y = center.third,
            result = bed.results[center.first.name],
        )
    }

    // Keep unused points out of the result; they are reported by the caller.
    return result
}
