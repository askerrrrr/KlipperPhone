package com.ackep.klipperphone.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton

/**
 * Shown when Moonraker is reachable but Klipper is not ready (startup, shutdown
 * or error). Uses the same centered two-row layout as the connection panel.
 */
@Composable
fun SplashScreen(
    state: PrinterUiState,
    onRestartKlipper: () -> Unit,
    onFirmwareRestart: () -> Unit,
    onRebootHost: () -> Unit,
    onShutdownHost: () -> Unit,
    onSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    var confirmShutdown by rememberSaveable { mutableStateOf(false) }

    val rawMessage = state.klippyMessage.trim()
    val primary = when (state.klippyState) {
        "error" -> "Klipper has encountered an error."
        "shutdown" -> "Klipper has shutdown"
        "startup" -> "Klipper is attempting to start"
        "disconnected" -> "Klipper has disconnected"
        else -> "Klipper: ${state.klippyState}"
    }
    val hint = when {
        state.klippyState == "error" &&
            rawMessage.contains("FIRMWARE_RESTART", ignoreCase = true) ->
            "A FIRMWARE_RESTART may fix the issue."
        state.klippyState == "error" &&
            (rawMessage.contains("micro-controller", ignoreCase = true) ||
                rawMessage.contains("MCU", ignoreCase = true)) ->
            "Please recompile and flash the micro-controller."
        else -> null
    }
    val message = listOfNotNull(
        primary,
        hint,
        rawMessage.takeIf {
            it.isNotBlank() &&
                !it.equals(primary, ignoreCase = true) &&
                !it.equals("Klipper is ready", ignoreCase = true)
        },
    ).joinToString("\n\n")

    ConnectionPanel(message = message) {
        KsButton(
            onClick = onRestartKlipper,
            icon = "refresh",
            label = "Restart Klipper",
            colorIndex = 4,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
        KsButton(
            onClick = onFirmwareRestart,
            icon = "refresh",
            label = "Firmware Restart",
            colorIndex = 3,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
        KsButton(
            onClick = onRebootHost,
            icon = "shutdown",
            label = "System Reboot",
            colorIndex = 2,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
        KsButton(
            onClick = { confirmShutdown = true },
            icon = "emergency",
            label = "System Shutdown",
            colorIndex = 1,
            iconSize = dimens.font * 1.8f,
            textColor = KsColors.text,
            modifier = Modifier.weight(1f),
        )
        KsButton(
            onClick = onSettings,
            icon = "settings",
            label = "Menu",
            colorIndex = 2,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
        KsButton(
            onClick = onRetry,
            icon = "arrow-right",
            label = "Retry",
            colorIndex = 4,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
    }

    if (confirmShutdown) {
        ConfirmDialog(
            message = "Shut down the printer host?",
            confirmLabel = "Shut Down",
            onConfirm = onShutdownHost,
            onDismiss = { confirmShutdown = false },
            danger = true,
        )
    }
}
