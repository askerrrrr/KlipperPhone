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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.data.HeaterKind
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.PreheatPreset
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KeypadPanel
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.ToggleStrip

val defaultPreheatPresets = listOf(
    PreheatPreset("PLA", 60, 195),
    PreheatPreset("ABS", 90, 220),
    PreheatPreset("PETG", 80, 240),
    PreheatPreset("FLEX", 0, 210),
)

private val tempDeltas = listOf("1", "5", "10", "25")

@Composable
fun TemperatureScreen(
    state: PrinterUiState,
    selectedHeaterId: String? = null,
    keypadHeaterId: String?,
    onOpenKeypad: (String) -> Unit,
    onCloseKeypad: () -> Unit,
    onSetTarget: (Heater, Int) -> Unit,
    onPidCalibrate: (Heater, Int) -> Unit,
    onCooldown: () -> Unit,
    onPreheat: (String, Int, Int) -> Unit,
    presets: List<PreheatPreset> = defaultPreheatPresets,
) {
    val dimens = LocalKsDimens.current
    // While printing KlipperScreen defaults to the delta-adjust controls.
    var showPreheat by rememberSaveable { mutableStateOf(!state.isPrinting) }
    var delta by rememberSaveable { mutableStateOf("10") }
    var activeHeaterId by rememberSaveable { mutableStateOf(selectedHeaterId) }

    val activeHeater = activeHeaterId?.let { state.heater(it) }
        ?: state.heaters.firstOrNull { it.kind == HeaterKind.EXTRUDER && it.canTarget }
        ?: state.heaters.firstOrNull { it.canTarget }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        HeaterListPanel(
            heaters = state.heaters,
            onHeaterClick = { heater ->
                if (heater.canTarget) activeHeaterId = heater.id
            },
            onTempClick = { heater ->
                if (heater.canTarget) {
                    activeHeaterId = heater.id
                    onOpenKeypad(heater.id)
                }
            },
            selectedId = keypadHeaterId ?: activeHeater?.id,
            modifier = Modifier.weight(1f),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(start = dimens.spacing)
        ) {
            val heater = keypadHeaterId?.let { state.heater(it) }
            if (heater != null) {
                KeypadPanel(
                    title = heater.name + "  (0 – ${heater.maxTemp} °C)",
                    initial = heater.target,
                    maxValue = heater.maxTemp,
                    onSet = { value ->
                        onSetTarget(heater, value)
                        onCloseKeypad()
                    },
                    onCancel = onCloseKeypad,
                    extraLabel = if (state.isPrinting) null else "PID",
                    extraMinValue = 9,
                    onExtra = { value ->
                        onPidCalibrate(heater, value)
                    },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.font * 3.2f),
                    horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
                ) {
                    KsButton(
                        onClick = onCooldown,
                        icon = "cool-down",
                        label = "Cooldown",
                        colorIndex = 4,
                        iconSize = dimens.font * 1.3f,
                        horizontal = true,
                        modifier = Modifier.weight(2f),
                    )
                    KsButton(
                        onClick = { showPreheat = !showPreheat },
                        icon = "fine-tune",
                        label = if (showPreheat) "Presets" else "Adjust",
                        colorIndex = 3,
                        active = !showPreheat,
                        iconSize = dimens.font * 1.3f,
                        horizontal = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (showPreheat) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = dimens.spacing),
                        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
                    ) {
                        for (row in presets.chunked(2)) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
                            ) {
                                for ((index, preset) in row.withIndex()) {
                                    KsButton(
                                        onClick = { onPreheat(preset.name, preset.bed, preset.extruder) },
                                        label = preset.name,
                                        colorIndex = (index + presets.indexOf(preset)) % 4 + 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val step = delta.toIntOrNull() ?: 10
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = dimens.spacing),
                        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
                        ) {
                            KsButton(
                                onClick = {
                                    activeHeater?.let {
                                        onSetTarget(
                                            it,
                                            (it.target - step).toInt().coerceAtLeast(0),
                                        )
                                    }
                                },
                                icon = "decrease",
                                colorIndex = 3,
                                enabled = activeHeater != null,
                                modifier = Modifier.weight(1f),
                            )
                            KsButton(
                                onClick = {
                                    activeHeater?.let {
                                        onSetTarget(
                                            it,
                                            (it.target + step).toInt().coerceAtMost(it.maxTemp),
                                        )
                                    }
                                },
                                icon = "increase",
                                colorIndex = 1,
                                enabled = activeHeater != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        KsText(
                            text = "Temperature (°C)",
                            size = dimens.font,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = dimens.font * 0.4f),
                        )
                        ToggleStrip(
                            values = tempDeltas,
                            selected = delta,
                            onSelect = { delta = it },
                            modifier = Modifier.height(dimens.font * 2.9f),
                        )
                    }
                }
            }
        }
    }
}
