package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Color
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun PowerScreen(
    state: PrinterUiState,
    onRestartKlipper: () -> Unit,
    onFirmwareRestart: () -> Unit,
    onRebootHost: () -> Unit,
    onShutdownHost: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    var confirm by rememberSaveable { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        KsText(
            "Moonraker: " + if (state.connected) "connected" else "disconnected",
            size = dimens.font,
            color = if (state.connected) KsColors.echo else KsColors.error,
            modifier = Modifier.padding(bottom = dimens.font * 0.5f),
        )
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
                    onClick = { confirm = "Restart Klipper service?" to onRestartKlipper },
                    icon = "refresh",
                    label = "Restart Klipper",
                    colorIndex = 4,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { confirm = "Restart the printer firmware?" to onFirmwareRestart },
                    icon = "refresh",
                    label = "Firmware Restart",
                    colorIndex = 3,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                KsButton(
                    onClick = { confirm = "Reboot the printer host?" to onRebootHost },
                    icon = "shutdown",
                    label = "System Reboot",
                    colorIndex = 2,
                    modifier = Modifier.weight(1f),
                )
                KsButton(
                    onClick = { confirm = "Shut down the printer host?" to onShutdownHost },
                    icon = "emergency",
                    label = "System Shutdown",
                    colorIndex = 1,
                    textColor = Color(0xFFF14F4F),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(dimens.font * 0.4f))
            KsText(
                "These actions are sent to Moonraker (machine.shutdown / machine.reboot).",
                size = dimens.font * 0.8f,
                color = KsColors.textDim,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    confirm?.let { (message, action) ->
        ConfirmDialog(
            message = message,
            confirmLabel = "Confirm",
            onConfirm = action,
            onDismiss = { confirm = null },
            danger = true,
        )
    }
}
