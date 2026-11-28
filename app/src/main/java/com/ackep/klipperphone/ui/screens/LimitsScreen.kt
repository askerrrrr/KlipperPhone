package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.num
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import kotlin.math.roundToInt

@Composable
fun LimitsScreen(
    state: PrinterUiState,
    onSetLimit: (String, Double) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val printer = state.config?.obj("printer")
    val options = listOf(
        LimitOption(
            "Max Acceleration", "max_accel", "mm/s²",
            printer?.num("max_accel")?.toDouble() ?: state.maxAccel,
        ),
        LimitOption(
            "Minimum Cruise Ratio", "minimum_cruise_ratio", "%",
            (printer?.num("minimum_cruise_ratio") ?: 0.5) * 100.0,
            max = 99.0,
        ),
        LimitOption(
            "Max Velocity", "max_velocity", "mm/s",
            printer?.num("max_velocity")?.toDouble() ?: state.maxVelocity,
        ),
        LimitOption(
            "Square Corner Velocity", "square_corner_velocity", "mm/s",
            printer?.num("square_corner_velocity") ?: 5.0,
        ),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.font * 0.35f),
    ) {
        KsText(
            "Set Velocity Limit",
            size = dimens.font,
            color = KsColors.textDim,
        )
        for (option in options) {
            LimitRow(
                option = option,
                onSet = { value -> onSetLimit(option.option, value) },
            )
        }
    }
}

private data class LimitOption(
    val name: String,
    val option: String,
    val units: String,
    val value: Double,
    val max: Double? = null,
)

@Composable
private fun LimitRow(option: LimitOption, onSet: (Double) -> Unit) {
    val dimens = LocalKsDimens.current
    var value by remember(option.value) { mutableFloatStateOf(option.value.toFloat()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimens.font * 0.1f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KsText(
                option.name,
                size = dimens.font * 1.05f,
                weight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            KsText(
                "${value.roundToInt()} ${option.units}",
                size = dimens.font,
            )
            Spacer(Modifier.width(dimens.font * 0.4f))
            KsButton(
                onClick = {
                    value = option.value.toFloat()
                    onSet(option.value)
                },
                icon = "refresh",
                colorIndex = 1,
                iconSize = dimens.font * 1.2f,
                fill = false,
                modifier = Modifier.size(dimens.font * 2.4f),
            )
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onSet(value.toDouble()) },
            valueRange = 1f..((option.max ?: option.value * 1.5).toFloat().coerceAtLeast(2f)),
            colors = SliderDefaults.colors(
                thumbColor = KsColors.active,
                activeTrackColor = KsColors.active,
                inactiveTrackColor = KsColors.activeDark,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
