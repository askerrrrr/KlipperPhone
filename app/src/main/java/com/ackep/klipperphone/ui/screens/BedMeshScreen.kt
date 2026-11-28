package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.BedMesh
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun BedMeshScreen(
    state: PrinterUiState,
    onScript: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val mesh = state.bedMesh
    var confirmCalibrate by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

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
                onClick = { confirmClear = true },
                icon = "delete",
                label = "Clear",
                colorIndex = 2,
                enabled = mesh != null,
                horizontal = true,
                iconSize = dimens.font * 1.4f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = { confirmCalibrate = true },
                icon = "bed-mesh",
                label = "Calibrate",
                colorIndex = 1,
                horizontal = true,
                iconSize = dimens.font * 1.4f,
                modifier = Modifier.weight(1f),
            )
            if (mesh != null) {
                KsText(
                    text = "${mesh.values.first().size} × ${mesh.values.size}",
                    size = dimens.font,
                    color = KsColors.textDim,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(horizontal = dimens.font * 0.5f),
                )
            }
        }
        if (mesh == null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KsText(
                    "No bed mesh data",
                    size = dimens.font * 1.2f,
                    color = KsColors.textDim,
                )
                KsText(
                    "Run BED_MESH_CALIBRATE to create a mesh.",
                    size = dimens.font * 0.85f,
                    color = KsColors.textDim,
                )
            }
            return@Column
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = dimens.spacing)
        ) {
            MeshGrid(
                mesh = mesh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .width(dimens.font * 9f)
                    .fillMaxHeight()
                    .padding(start = dimens.font * 0.6f)
            ) {
                KsText(
                    "Profiles",
                    size = dimens.font,
                    weight = FontWeight.Medium,
                )
                Spacer(Modifier.height(dimens.font * 0.4f))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(dimens.font * 0.25f)) {
                    items(mesh.profiles) { profile ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KsButton(
                                onClick = {
                                    onScript("BED_MESH_PROFILE LOAD=\"$profile\"")
                                },
                                label = profile,
                                colorIndex = if (profile == mesh.profile) 1 else null,
                                backgroundColor = if (profile == mesh.profile) null else KsColors.activeDark,
                                fontSize = dimens.font * 0.9f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(dimens.font * 2.2f),
                            )
                            KsButton(
                                onClick = {
                                    onScript("BED_MESH_PROFILE REMOVE=\"$profile\"")
                                },
                                icon = "delete",
                                iconSize = dimens.font * 1.1f,
                                fill = false,
                                modifier = Modifier.size(dimens.font * 2.2f),
                                backgroundColor = KsColors.activeDark,
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                val flat = mesh.values.flatten()
                KsText(
                    "min ${format(flat.minOrNull() ?: 0.0)}",
                    size = dimens.font * 0.8f,
                    color = KsColors.textDim,
                )
                KsText(
                    "max ${format(flat.maxOrNull() ?: 0.0)}",
                    size = dimens.font * 0.8f,
                    color = KsColors.textDim,
                )
                KsText(
                    "X ${mesh.minX.toInt()}–${mesh.maxX.toInt()}",
                    size = dimens.font * 0.8f,
                    color = KsColors.textDim,
                )
                KsText(
                    "Y ${mesh.minY.toInt()}–${mesh.maxY.toInt()}",
                    size = dimens.font * 0.8f,
                    color = KsColors.textDim,
                )
            }
        }
    }

    if (confirmCalibrate) {
        ConfirmDialog(
            message = "Start bed mesh calibration?",
            confirmLabel = "Calibrate",
            onConfirm = { onScript("BED_MESH_CALIBRATE") },
            onDismiss = { confirmCalibrate = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            message = "Clear the current bed mesh?",
            confirmLabel = "Clear",
            onConfirm = { onScript("BED_MESH_CLEAR") },
            onDismiss = { confirmClear = false },
            danger = true,
        )
    }
}

@Composable
private fun MeshGrid(mesh: BedMesh, modifier: Modifier = Modifier) {
    val dimens = LocalKsDimens.current
    val flat = mesh.values.flatten()
    val range = max(abs(flat.minOrNull() ?: 0.0), abs(flat.maxOrNull() ?: 0.0))
        .coerceAtLeast(0.01)
    BoxWithConstraints(modifier = modifier) {
        val cols = mesh.values.maxOfOrNull { it.size } ?: return@BoxWithConstraints
        val rows = mesh.values.size
        val cell = min(
            maxWidth.value / cols,
            maxHeight.value / rows,
        ).dp
        Column(
            modifier = Modifier.align(Alignment.Center),
        ) {
            for (row in mesh.values) {
                Row {
                    for (index in 0 until cols) {
                        val value = row.getOrNull(index) ?: 0.0
                        Box(
                            modifier = Modifier
                                .size(cell)
                                .background(meshColor(value, range))
                                .border(0.5.dp, KsColors.bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            KsText(
                                text = format(value),
                                size = (cell.value * 0.28f).dp.coerceAtMost(dimens.font * 0.85f),
                                color = Color(0xFF121212),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun meshColor(value: Double, range: Double): Color {
    val t = (abs(value) / range).coerceIn(0.0, 1.0).toFloat()
    val tint = if (value < 0) Color(0xFF90CAF9) else Color(0xFFFF8A80)
    return lerp(Color.White, tint, t * 0.9f)
}

private fun format(value: Double): String =
    String.format(Locale.US, "%.2f", value)
