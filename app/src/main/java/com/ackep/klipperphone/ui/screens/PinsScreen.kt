package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.asObj
import com.ackep.klipperphone.data.boolOr
import com.ackep.klipperphone.data.num
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PinDevice(
    val id: String,
    val name: String,
    val pwm: Boolean,
    val value: Double,
)

private val pinPrefixes = listOf("pwm_tool", "output_pin")

@Composable
fun PinsScreen(
    state: PrinterUiState,
    onSetPin: (String, Double) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val pins = remember(state.config, state.objects) { collectPins(state) }

    if (pins.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(dimens.font),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KsIcon("hashtag", dimens.font * 4f, tint = KsColors.textDim)
            Spacer(Modifier.height(dimens.font))
            KsText("No pins found", size = dimens.font * 1.1f, color = KsColors.textDim)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.font * 0.7f),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        items(pins, key = { it.id }) { pin ->
            PinRow(pin = pin, onSetPin = onSetPin)
        }
    }
}

@Composable
private fun PinRow(
    pin: PinDevice,
    onSetPin: (String, Double) -> Unit,
) {
    val dimens = LocalKsDimens.current
    if (pin.pwm) {
        var value by remember(pin.id) { mutableFloatStateOf(pin.value.toFloat()) }
        var dragging by remember(pin.id) { mutableStateOf(false) }
        LaunchedEffect(pin.value) {
            if (!dragging && abs(value - pin.value.toFloat()) > 0.005f) {
                value = pin.value.toFloat()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.font * 0.35f))
                .background(KsColors.listBg)
                .padding(horizontal = dimens.font * 0.6f, vertical = dimens.font * 0.25f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KsText(
                    pin.name,
                    size = dimens.font * 1.1f,
                    weight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                KsText("${(value * 100).roundToInt()}%", size = dimens.font)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                KsButton(
                    onClick = { onSetPin(pin.id, 0.0) },
                    icon = "cancel",
                    colorIndex = 1,
                    fill = false,
                    iconSize = dimens.font * 1.5f,
                    contentPadding = 0.dp,
                    modifier = Modifier.size(dimens.font * 2.8f),
                )
                Slider(
                    value = value,
                    onValueChange = {
                        dragging = true
                        value = it
                    },
                    onValueChangeFinished = {
                        dragging = false
                        onSetPin(pin.id, value.toDouble())
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = KsColors.active,
                        activeTrackColor = KsColors.active,
                        inactiveTrackColor = KsColors.activeDark,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = dimens.font * 0.4f),
                )
            }
        }
    } else {
        var checked by remember(pin.id) { mutableStateOf(pin.value >= 0.5) }
        LaunchedEffect(pin.value) {
            checked = pin.value >= 0.5
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.font * 0.35f))
                .background(KsColors.listBg)
                .padding(horizontal = dimens.font * 0.7f, vertical = dimens.font * 0.5f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KsText(
                pin.name,
                size = dimens.font * 1.1f,
                weight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(dimens.font * 0.5f))
            Switch(
                checked = checked,
                onCheckedChange = {
                    checked = it
                    onSetPin(pin.id, if (it) 1.0 else 0.0)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KsColors.text,
                    checkedTrackColor = KsColors.active,
                    uncheckedThumbColor = KsColors.textDim,
                    uncheckedTrackColor = KsColors.activeDark,
                ),
            )
        }
    }
}

private fun collectPins(state: PrinterUiState): List<PinDevice> {
    val config = state.config
    val ids = LinkedHashSet<String>()
    config?.keys?.forEach { section ->
        if (pinPrefixes.any { section.startsWith("$it ") }) ids += section
    }
    state.objects.keys.forEach { name ->
        if (pinPrefixes.any { name.startsWith("$it ") }) ids += name
    }
    return ids.mapNotNull { id ->
        val name = id.substringAfter(' ')
        if (name.startsWith("_")) return@mapNotNull null
        val section = config?.obj(id)
        val pwm = section?.boolOr("pwm") == true || section?.boolOr("hardware_pwm") == true
        val value = state.objects[id]?.asObj()?.num("value")
            ?: section?.num("value")
            ?: 0.0
        PinDevice(id = id, name = name, pwm = pwm, value = value)
    }
}
