package com.ackep.klipperphone.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.ConnectionStatus
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.L10n
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton

/**
 * Full-screen connection state, using the same centered two-row layout as the
 * Klipper splash screen.
 */
@Composable
fun ConnectionStatusScreen(
    state: PrinterUiState,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val connecting = state.connection == ConnectionStatus.CONNECTING
    val attempts = state.connectionAttempts
    val attempt = state.connectionAttempt
    val attemptSuffix =
        if (attempts > 0 && attempt > 1) {
            " (${L10n.tr("attempt")} $attempt ${L10n.tr("of")} $attempts)"
        } else {
            ""
        }

    val message = when {
        connecting -> "Connecting to ${state.host}$attemptSuffix"
        state.connection == ConnectionStatus.ERROR && attempts > 0 && attempt >= attempts ->
            "${state.connectionError.ifBlank { state.host }}\n\n" +
                "Unable to connect after $attempts attempts."
        state.connectionError.isNotBlank() -> state.connectionError
        else -> state.host
    }

    ConnectionPanel(message = message) {
        KsButton(
            onClick = onRetry,
            icon = "refresh",
            label = "Retry",
            colorIndex = 1,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
        KsButton(
            onClick = onSettings,
            icon = "settings",
            label = "Settings",
            colorIndex = 4,
            iconSize = dimens.font * 1.8f,
            modifier = Modifier.weight(1f),
        )
    }
}
