package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.str
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun SystemScreen(
    state: PrinterUiState,
    onRestartKlipper: () -> Unit,
    onFirmwareRestart: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val printer = state.printerInfo
    val server = state.serverInfo

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val rows = listOf(
                "Hostname" to state.printerName,
                "Moonraker" to (server?.let { it.str("moonraker_version") } ?: "-"),
                "Klipper" to (printer?.let { it.str("software_version") } ?: "-"),
                "Klipper state" to state.klippyState,
                "CPU" to (server?.let { it.str("cpu_info") } ?: "-"),
                "Python" to (server?.let { it.str("python_version") } ?: "-"),
            )
            items(rows) { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = dimens.font * 0.35f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    KsText(label, size = dimens.font, color = KsColors.textDim)
                    KsText(value, size = dimens.font, maxLines = 1)
                }
            }
            if (state.klippyMessage.isNotBlank()) {
                item {
                    Column(Modifier.padding(top = dimens.font * 0.5f)) {
                        KsText("Klipper message", size = dimens.font, color = KsColors.textDim)
                        KsText(
                            state.klippyMessage,
                            size = dimens.font * 0.9f,
                            color = KsColors.warning,
                            maxLines = 4,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 4f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = onRestartKlipper,
                icon = "refresh",
                label = "Restart Klipper",
                colorIndex = 4,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = onFirmwareRestart,
                icon = "refresh",
                label = "Firmware Restart",
                colorIndex = 3,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
