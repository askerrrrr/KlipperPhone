package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.roundInt
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.ToggleStrip
import kotlin.math.roundToInt

/**
 * Fine tuning panel, mirroring KlipperScreen's `panels/fine_tune.py`.
 *
 * Layout (landscape): three columns for Z offset, speed factor and extrusion
 * factor. The top button of each column shows the current value and resets it,
 * the next two buttons decrease/increase by the selected delta, and the bottom
 * strip selects the delta.
 */
@Composable
fun FineTuneScreen(
    state: PrinterUiState,
    onSpeedFactor: (Int) -> Unit,
    onFlowFactor: (Int) -> Unit,
    onZAdjust: (Double) -> Unit,
    onZReset: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    var zDelta by rememberSaveable { mutableStateOf("0.05") }
    var speedDelta by rememberSaveable { mutableStateOf("25%") }
    var extrudeDelta by rememberSaveable { mutableStateOf("2%") }

    val speed = (state.speedFactor * 100).roundToInt().coerceAtLeast(1)
    val flow = (state.extrudeFactor * 100).roundToInt().coerceAtLeast(1)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing),
        horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        FineTuneColumn(Modifier.weight(1f)) {
            KsButton(
                onClick = onZReset,
                icon = "refresh",
                label = String.format(java.util.Locale.US, "%.3f mm", state.zOffset),
                colorIndex = 1,
                horizontal = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = { onZAdjust(zDelta.toDoubleOrNull() ?: 0.05) },
                icon = "z-farther",
                label = "Z+",
                colorIndex = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = { onZAdjust(-(zDelta.toDoubleOrNull() ?: 0.05)) },
                icon = "z-closer",
                label = "Z-",
                colorIndex = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            ToggleStrip(
                values = listOf("0.01", "0.05"),
                selected = zDelta,
                onSelect = { zDelta = it },
            )
        }

        FineTuneColumn(Modifier.weight(1f)) {
            KsButton(
                onClick = { onSpeedFactor(100) },
                icon = "refresh",
                label = "$speed %",
                colorIndex = 3,
                horizontal = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = {
                    onSpeedFactor(speed + (speedDelta.removeSuffix("%").toIntOrNull() ?: 25))
                },
                icon = "speed+",
                label = "Speed +",
                colorIndex = 3,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = {
                    val delta = speedDelta.removeSuffix("%").toIntOrNull() ?: 25
                    onSpeedFactor((speed - delta).coerceAtLeast(1))
                },
                icon = "speed-",
                label = "Speed -",
                colorIndex = 3,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            ToggleStrip(
                values = listOf("5%", "25%"),
                selected = speedDelta,
                onSelect = { speedDelta = it },
            )
        }

        FineTuneColumn(Modifier.weight(1f)) {
            KsButton(
                onClick = { onFlowFactor(100) },
                icon = "refresh",
                label = "$flow %",
                colorIndex = 4,
                horizontal = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = {
                    onFlowFactor(flow + (extrudeDelta.removeSuffix("%").toIntOrNull() ?: 2))
                },
                icon = "flow+",
                label = "Extrusion +",
                colorIndex = 4,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            KsButton(
                onClick = {
                    val delta = extrudeDelta.removeSuffix("%").toIntOrNull() ?: 2
                    onFlowFactor((flow - delta).coerceAtLeast(1))
                },
                icon = "flow-",
                label = "Extrusion -",
                colorIndex = 4,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            ToggleStrip(
                values = listOf("1%", "2%"),
                selected = extrudeDelta,
                onSelect = { extrudeDelta = it },
            )
        }
    }
}

@Composable
private fun FineTuneColumn(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
        content = content,
    )
}
