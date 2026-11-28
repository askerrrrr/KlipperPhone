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
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.HeaterKind
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.round1
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.ToggleStrip

private val extrudeDistances = listOf("5", "10", "15", "25")
private val extrudeSpeeds = listOf("1", "2", "5", "25")

@Composable
fun ExtrudeScreen(
    state: PrinterUiState,
    onNavigate: (String) -> Unit,
    onExtrude: (Double, Double) -> Unit,
    onLoad: (Double) -> Unit,
    onUnload: (Double) -> Unit,
    onSelectTool: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current
    var distance by rememberSaveable { mutableStateOf("10") }
    var speed by rememberSaveable { mutableStateOf("2") }
    val dist = distance.toDoubleOrNull() ?: 10.0
    val spd = speed.toDoubleOrNull() ?: 2.0

    val extruders = state.heaters.filter { it.kind == HeaterKind.EXTRUDER }
    val loadMacro = state.macros.any { it.name.uppercase().contains("LOAD_FILAMENT") }
    val unloadMacro = state.macros.any { it.name.uppercase().contains("UNLOAD_FILAMENT") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 5.0f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            for ((index, heater) in extruders.withIndex()) {
                val active = heater.id == state.extruderName
                KsButton(
                    onClick = {
                        val tool = if (heater.id == "extruder") 0
                        else heater.id.drop(8).toIntOrNull() ?: index
                        onSelectTool("T$tool")
                    },
                    icon = heater.icon,
                    label = if (extruders.size > 1) "T$index" else null,
                    borderColor = if (active) KsColors.active else null,
                    backgroundColor = if (active) KsColors.activeDark else KsColors.buttonsBg,
                    iconSize = dimens.img * 1.15f,
                    modifier = Modifier.weight(1f),
                )
            }
            KsButton(
                onClick = { onNavigate("temperature") },
                icon = "heat-up",
                label = "Temperature",
                colorIndex = 4,
                iconSize = dimens.img * 1.15f,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = dimens.spacing),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = { onExtrude(dist, spd) },
                icon = "extrude",
                label = "Extrude",
                colorIndex = 4,
                iconSize = dimens.img * 1.2f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = {
                    if (loadMacro) onLoad(spd) else onExtrude(dist, spd)
                },
                icon = "arrow-down",
                label = "Load",
                colorIndex = 3,
                iconSize = dimens.img * 1.2f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = {
                    if (unloadMacro) onUnload(spd) else onExtrude(-dist, spd)
                },
                icon = "arrow-up",
                label = "Unload",
                colorIndex = 2,
                iconSize = dimens.img * 1.2f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = { onExtrude(-dist, spd) },
                icon = "retract",
                label = "Retract",
                colorIndex = 1,
                iconSize = dimens.img * 1.2f,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = dimens.font * 0.15f),
            horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.4f),
        ) {
            KsText(
                "Distance (mm)",
                size = dimens.font,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            KsText(
                "Speed (mm/s)",
                size = dimens.font,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 2.9f),
            horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.4f),
        ) {
            ToggleStrip(
                values = extrudeDistances,
                selected = distance,
                onSelect = { distance = it },
                modifier = Modifier.weight(1f),
            )
            ToggleStrip(
                values = extrudeSpeeds,
                selected = speed,
                onSelect = { speed = it },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
