package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.num
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.ToggleStrip
import java.util.Locale

private val zDistances = listOf(".01", ".05", ".1", ".5", "1", "5")

@Composable
fun ZCalibrateScreen(
    state: PrinterUiState,
    onScript: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current
    var distance by rememberSaveable { mutableStateOf(".1") }
    var confirmAbort by rememberSaveable { mutableStateOf(false) }
    val step = distance.toDoubleOrNull() ?: 0.1
    val hasProbe = state.config?.obj("probe") != null
    val savedOffset = state.config?.obj("probe")?.num("z_offset") ?: 0.0

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KsText(
                "Z: " + String.format(Locale.US, "%.3f", state.position.getOrNull(2) ?: 0.0),
                size = dimens.font * 1.8f,
                weight = FontWeight.Bold,
            )
            if (hasProbe) {
                Spacer(Modifier.height(dimens.font * 0.5f))
                KsText("Probe offset", size = dimens.font, color = KsColors.textDim)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        KsText("Saved", size = dimens.font * 0.85f, color = KsColors.textDim)
                        KsText(
                            String.format(Locale.US, "%.3f", savedOffset),
                            size = dimens.font * 1.2f,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        KsText("New", size = dimens.font * 0.85f, color = KsColors.textDim)
                        KsText(
                            String.format(Locale.US, "%.3f", state.zOffset),
                            size = dimens.font * 1.2f,
                            color = KsColors.active,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = dimens.font * 0.6f),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                KsButton(
                    onClick = {
                        onScript("G91\nG0 Z$step F600\nG90")
                    },
                    icon = "z-farther",
                    label = "Raise Nozzle",
                    colorIndex = 4,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = {
                        onScript("G91\nG0 Z-${step} F600\nG90")
                    },
                    icon = "z-closer",
                    label = "Lower Nozzle",
                    colorIndex = 1,
                    modifier = Modifier.weight(1f),
                )
            }
            KsText(
                "Move Distance (mm)",
                size = dimens.font,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimens.font * 0.4f),
            )
            ToggleStrip(
                values = zDistances,
                selected = distance,
                onSelect = { distance = it },
                modifier = Modifier.height(dimens.font * 2.9f),
            )
        }
        Column(
            modifier = Modifier
                .weight(0.75f)
                .fillMaxSize()
                .padding(start = dimens.font * 0.6f),
            verticalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = {
                    onScript(if (hasProbe) "PROBE_CALIBRATE" else "Z_ENDSTOP_CALIBRATE")
                },
                icon = "resume",
                label = "Start",
                colorIndex = 3,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = { onScript("ACCEPT") },
                icon = "complete",
                label = "Accept",
                colorIndex = 3,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = { confirmAbort = true },
                icon = "cancel",
                label = "Abort",
                colorIndex = 2,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsText(
                "Start runs ${if (hasProbe) "PROBE_CALIBRATE" else "Z_ENDSTOP_CALIBRATE"}. " +
                    "Adjust the nozzle with Raise/Lower, then press Accept and save the config.",
                size = dimens.font * 0.78f,
                color = KsColors.textDim,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimens.font * 0.2f),
            )
        }
    }

    if (confirmAbort) {
        ConfirmDialog(
            message = "Abort the Z calibration?",
            confirmLabel = "Abort",
            onConfirm = { onScript("ABORT") },
            onDismiss = { confirmAbort = false },
            danger = true,
        )
    }
}
