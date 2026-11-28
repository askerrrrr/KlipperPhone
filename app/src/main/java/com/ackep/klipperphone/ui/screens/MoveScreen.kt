package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.ToggleStrip
import java.util.Locale

private val moveDistances = listOf(".1", ".5", "1", "5", "10", "25", "50")

@Composable
fun MoveScreen(
    state: PrinterUiState,
    onMove: (String, String, Double) -> Unit,
    onNavigate: (String) -> Unit,
    onDisableMotors: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    var distance by rememberSaveable { mutableStateOf("25") }
    var showDisableConfirm by rememberSaveable { mutableStateOf(false) }

    val d = distance.toDoubleOrNull() ?: 1.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                KsButton(
                    onClick = { onNavigate("homing") },
                    icon = "home",
                    label = "Home",
                    colorIndex = 4,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                KsButton(
                    onClick = { onMove("Y", "+", d) },
                    icon = "arrow-up",
                    label = "Y+",
                    colorIndex = 2,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                KsButton(
                    onClick = { showDisableConfirm = true },
                    icon = "motor-off",
                    label = "Disable Motors",
                    colorIndex = 4,
                    iconSize = dimens.img * 1.1f,
                    fontSize = dimens.font * 0.9f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                KsButton(
                    onClick = { onMove("Z", "+", d) },
                    icon = "z-farther",
                    label = "Z+",
                    colorIndex = 3,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                KsButton(
                    onClick = { onMove("X", "-", d) },
                    icon = "arrow-left",
                    label = "X-",
                    colorIndex = 1,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                KsButton(
                    onClick = { onMove("Y", "-", d) },
                    icon = "arrow-down",
                    label = "Y-",
                    colorIndex = 2,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                KsButton(
                    onClick = { onMove("X", "+", d) },
                    icon = "arrow-right",
                    label = "X+",
                    colorIndex = 1,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                KsButton(
                    onClick = { onMove("Z", "-", d) },
                    icon = "z-closer",
                    label = "Z-",
                    colorIndex = 3,
                    iconSize = dimens.img * 1.2f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 2.5f)
                .padding(top = dimens.font * 0.2f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PositionLabel("X", state.position.getOrNull(0) ?: 0.0, Modifier.weight(1f))
            PositionLabel("Y", state.position.getOrNull(1) ?: 0.0, Modifier.weight(1f))
            PositionLabel("Z", state.position.getOrNull(2) ?: 0.0, Modifier.weight(1f))
        }
        KsText(
            text = "Move Distance (mm)",
            size = dimens.font,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = dimens.font * 0.15f),
        )
        ToggleStrip(
            values = moveDistances,
            selected = distance,
            onSelect = { distance = it },
            modifier = Modifier.height(dimens.font * 2.9f),
        )
    }

    if (showDisableConfirm) {
        ConfirmDialog(
            message = "Are you sure you wish to disable motors?",
            confirmLabel = "Disable",
            onConfirm = onDisableMotors,
            onDismiss = { showDisableConfirm = false },
            danger = true,
        )
    }
}

@Composable
private fun PositionLabel(
    axis: String,
    value: Double,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalKsDimens.current
    KsText(
        text = "$axis: " + String.format(Locale.US, "%.2f", value),
        size = dimens.font,
        weight = FontWeight.Medium,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier,
    )
}
