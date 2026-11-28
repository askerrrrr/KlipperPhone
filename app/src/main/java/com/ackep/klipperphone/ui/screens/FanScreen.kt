package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.FanDevice
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun FanScreen(
    state: PrinterUiState,
    onSetFan: (String, Int) -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.font * 0.8f),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        for (fan in state.fans) {
            FanRow(fan = fan, onSetFan = onSetFan)
        }
        if (state.fans.isEmpty()) {
            KsText(
                "No fans found",
                size = dimens.font,
                color = KsColors.textDim,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FanRow(fan: FanDevice, onSetFan: (String, Int) -> Unit) {
    val dimens = LocalKsDimens.current
    var value by remember(fan.id) { mutableFloatStateOf(fan.speed.toFloat()) }
    LaunchedEffect(fan.speed) {
        if (kotlin.math.abs(value - fan.speed) > 0.02f) value = fan.speed.toFloat()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimens.font * 0.25f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KsIcon("fan", dimens.font * 1.6f)
            KsText(
                fan.name,
                size = dimens.font * 1.1f,
                weight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = dimens.font * 0.4f),
            )
            KsText("${(value * 100).toInt()}%", size = dimens.font * 1.1f)
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onSetFan(fan.id, (value * 100).toInt()) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = KsColors.active,
                activeTrackColor = KsColors.active,
                inactiveTrackColor = KsColors.activeDark,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
