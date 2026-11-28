package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.AppConfig
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.data.HeaterKind
import com.ackep.klipperphone.data.MenuEntry
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KeypadPanel
import com.ackep.klipperphone.ui.components.MenuGrid
import com.ackep.klipperphone.ui.components.MenuItem

@Composable
fun MainMenuScreen(
    state: PrinterUiState,
    keypadHeaterId: String?,
    onNavigate: (String) -> Unit,
    onOpenKeypad: (String) -> Unit,
    onCloseKeypad: () -> Unit,
    onSetTarget: (Heater, Int) -> Unit,
    onPidCalibrate: (Heater, Int) -> Unit,
    hiddenHeaterIds: Set<String> = emptySet(),
    onToggleHeaterGraph: (String) -> Unit = {},
    config: AppConfig = AppConfig(),
    onCustomEntry: (MenuEntry) -> Unit = {},
) {
    val dimens = LocalKsDimens.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        HeaterListPanel(
            heaters = state.heaters,
            onHeaterClick = { heater -> onToggleHeaterGraph(heater.id) },
            onTempClick = { heater ->
                if (heater.canTarget) onOpenKeypad(heater.id)
            },
            hiddenIds = hiddenHeaterIds,
            selectedId = keypadHeaterId,
            modifier = Modifier.weight(1f),
        )
        if (keypadHeaterId != null) {
            val heater = state.heater(keypadHeaterId)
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
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = dimens.spacing),
                )
            } else {
                MenuPanel(
                    state = state,
                    config = config,
                    onNavigate = onNavigate,
                    onCustomEntry = onCustomEntry,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            MenuPanel(
                state = state,
                config = config,
                onNavigate = onNavigate,
                onCustomEntry = onCustomEntry,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MenuPanel(
    state: PrinterUiState,
    config: AppConfig,
    onNavigate: (String) -> Unit,
    onCustomEntry: (MenuEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasExtruder = state.heaters.any { it.kind == HeaterKind.EXTRUDER }
    val items = mutableListOf(
        MenuItem("move", "Move", "move", 1),
        MenuItem("temperature", "Temperature", "heat-up", 2, state.heaters.isNotEmpty()),
        MenuItem("extrude", "Extrude", "extrude", 3, hasExtruder),
        MenuItem("more", "More", "settings", 4),
    )
    if (hasExtruder) {
        if (state.isPrinting) {
            items += MenuItem("job_status", "Print Status", "printer", 1)
        } else {
            items += MenuItem("files", "Print", "printer", 1)
        }
    } else {
        items += MenuItem("files", "Gcodes", "files", 1)
    }

    val builtInKeys = items.map { it.key }.toSet()
    val custom = config.mainMenuItems()
        .filter { it.isEnabled && it.key !in builtInKeys }
    custom.forEachIndexed { index, entry ->
        items += MenuItem(
            key = "custom:${entry.path}",
            name = entry.name,
            icon = entry.icon,
            color = entry.colorIndex ?: (index % 4 + 1),
            translate = false,
        )
    }

    MenuGrid(
        items = items,
        onItem = { item ->
            if (item.key.startsWith("custom:")) {
                custom.firstOrNull { "custom:${it.path}" == item.key }
                    ?.let(onCustomEntry)
            } else {
                onNavigate(item.key)
            }
        },
        columns = 2,
        modifier = modifier
            .fillMaxSize()
            .padding(start = 4.dp),
    )
}
