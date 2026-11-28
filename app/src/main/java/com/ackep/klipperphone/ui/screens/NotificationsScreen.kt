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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun NotificationsScreen(state: PrinterUiState) {
    val dimens = LocalKsDimens.current
    val errors = state.console
        .filter { it.text.startsWith("!!") }
        .map { it.text.removePrefix("!!").trim() }
        .distinct()
    val items = (state.warnings + errors).distinct()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        if (items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KsIcon("notifications", dimens.font * 4f, tint = KsColors.textDim)
                Spacer(Modifier.height(dimens.font))
                KsText(
                    "No notifications",
                    size = dimens.font,
                    color = KsColors.textDim,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(dimens.font * 0.35f)) {
                items(items) { text ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = dimens.font * 0.3f),
                        verticalAlignment = Alignment.Top,
                    ) {
                        KsIcon("warning", dimens.font * 1.4f, tint = KsColors.warning)
                        Spacer(Modifier.width(dimens.font * 0.5f))
                        KsText(
                            text,
                            size = dimens.font * 0.95f,
                            maxLines = 8,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        if (state.klippyMessage.isNotBlank()) {
            KsText(
                state.klippyMessage,
                size = dimens.font * 0.85f,
                color = KsColors.warning,
                maxLines = 4,
                weight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
