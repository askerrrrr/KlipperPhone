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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.num
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.data.str
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ImmersiveDialogWindow
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsSelectionDialog
import com.ackep.klipperphone.ui.components.KsText
import java.util.Locale

private val shaperOptions = listOf("zv", "mzv", "zvd", "ei", "2hump_ei", "3hump_ei")

@Composable
fun InputShaperScreen(
    state: PrinterUiState,
    onSetInputShaper: (String, Double, String, Double) -> Unit,
    onScript: (String) -> Unit,
    onRequestSaveConfig: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val inputShaper = state.config?.obj("input_shaper")
    var typeX by remember(inputShaper?.str("shaper_type_x")) {
        mutableStateOf(inputShaper?.str("shaper_type_x")?.takeIf { it in shaperOptions } ?: "mzv")
    }
    var typeY by remember(inputShaper?.str("shaper_type_y")) {
        mutableStateOf(inputShaper?.str("shaper_type_y")?.takeIf { it in shaperOptions } ?: "mzv")
    }
    var freqX by remember(inputShaper?.num("shaper_freq_x")) {
        mutableFloatStateOf((inputShaper?.num("shaper_freq_x") ?: 0.0).toFloat())
    }
    var freqY by remember(inputShaper?.num("shaper_freq_y")) {
        mutableFloatStateOf((inputShaper?.num("shaper_freq_y") ?: 0.0).toFloat())
    }

    var status by remember { mutableStateOf("") }
    var calibrateLabel by remember { mutableStateOf("Finding ADXL") }
    var calibrateEnabled by remember {
        mutableStateOf(state.config?.contains("adxl345") == true)
    }
    var calibratingAxis by remember { mutableStateOf<String?>(null) }
    var showMeasureDialog by rememberSaveable { mutableStateOf(false) }
    var saveRequested by remember { mutableStateOf(false) }

    fun apply() {
        onSetInputShaper(typeX, freqX.toDouble(), typeY, freqY.toDouble())
    }

    LaunchedEffect(Unit) {
        onScript("SET_INPUT_SHAPER")
        onScript("ACCELEROMETER_QUERY")
    }

    LaunchedEffect(state.lastGcodeResponse) {
        val response = state.lastGcodeResponse
        if (response.isBlank()) return@LaunchedEffect
        val lower = response.lowercase(Locale.US)
        status = response
            .replace("shaper_", "")
            .replace("damping_", "")

        if ("got 0" in lower) {
            calibrateLabel = "Check ADXL Wiring"
            calibrateEnabled = false
        }
        if ("unknown command" in lower && "accelerometer_query" in lower) {
            calibrateLabel = "ADXL Not Configured"
            calibrateEnabled = false
        }
        if ("adxl345 values" in lower || "axes noise" in lower) {
            calibrateLabel = "Auto-calibrate"
            calibrateEnabled = true
        }

        val recommended = Regex(
            """shaper_type_([xy])\s*=\s*([a-z0-9_]+),\s*shaper_freq_\w*\s*=\s*([\d.]+)""",
            RegexOption.IGNORE_CASE,
        ).findAll(response)
        var appliedRecommendation = false
        for (match in recommended) {
            val axis = match.groupValues[1].lowercase(Locale.US)
            val type = match.groupValues[2].lowercase(Locale.US)
            val freq = match.groupValues[3].toFloatOrNull() ?: continue
            if (axis == "x") {
                typeX = type.takeIf { it in shaperOptions } ?: typeX
                freqX = freq
            } else {
                typeY = type.takeIf { it in shaperOptions } ?: typeY
                freqY = freq
            }
            appliedRecommendation = true
            if (calibratingAxis == axis || (calibratingAxis == "both" && axis == "y")) {
                calibrateLabel = "Calibrated"
                calibrateEnabled = true
            }
        }

        val current = Regex(
            """shaper_type_([xy]):([a-z0-9_]+)\s+shaper_freq_\w*:([\d.]+)""",
            RegexOption.IGNORE_CASE,
        ).findAll(response)
        for (match in current) {
            val axis = match.groupValues[1].lowercase(Locale.US)
            val type = match.groupValues[2].lowercase(Locale.US)
            val freq = match.groupValues[3].toFloatOrNull() ?: continue
            if (axis == "x") {
                typeX = type.takeIf { it in shaperOptions } ?: typeX
                freqX = freq
            } else {
                typeY = type.takeIf { it in shaperOptions } ?: typeY
                freqY = freq
            }
        }

        if (appliedRecommendation && !saveRequested) {
            saveRequested = true
            onRequestSaveConfig()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.font * 0.8f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.font * 0.4f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KsText(
                "Auto Calibration",
                size = dimens.font * 1.25f,
                weight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = { showMeasureDialog = true },
                icon = "move",
                label = calibrateLabel,
                colorIndex = 1,
                enabled = calibrateEnabled,
                horizontal = true,
                iconSize = dimens.font * 1.3f,
                modifier = Modifier
                    .width(dimens.font * 14f)
                    .height(dimens.font * 3.4f),
            )
        }

        Spacer(Modifier.height(dimens.font * 0.5f))
        KsText(
            "Manual Calibration",
            size = dimens.font * 1.25f,
            weight = FontWeight.Bold,
        )
        KsText(
            "NOTE: Edit your printer.cfg to save manual calibration changes.",
            size = dimens.font * 0.85f,
            color = KsColors.textDim,
            textAlign = TextAlign.Start,
        )

        AxisRow(
            axis = "X",
            type = typeX,
            freq = freqX,
            onTypeChange = {
                typeX = it
                apply()
            },
            onFreqChange = { freqX = it },
            onFreqFinished = { apply() },
        )
        AxisRow(
            axis = "Y",
            type = typeY,
            freq = freqY,
            onTypeChange = {
                typeY = it
                apply()
            },
            onFreqChange = { freqY = it },
            onFreqFinished = { apply() },
        )

        Spacer(Modifier.height(dimens.font * 0.4f))
        KsText(
            status.ifBlank { " " },
            size = dimens.font * 0.82f,
            color = KsColors.textDim,
            maxLines = 6,
        )
    }

    if (showMeasureDialog) {
        Dialog(
            onDismissRequest = { showMeasureDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            ImmersiveDialogWindow()
            Column(
                modifier = Modifier
                    .width(dimens.font * 20f)
                    .clip(RoundedCornerShape(dimens.font * 0.5f))
                    .background(KsColors.bg)
                    .padding(dimens.font * 0.8f),
                verticalArrangement = Arrangement.spacedBy(dimens.font * 0.5f),
            ) {
                for ((label, axis) in listOf(
                    "Measure X" to "x",
                    "Measure Y" to "y",
                    "Measure Both" to "both",
                )) {
                    KsButton(
                        onClick = {
                            showMeasureDialog = false
                            if (state.homedAxes != "xyz") onScript("G28")
                            calibratingAxis = axis
                            calibrateLabel = "Calibrating..."
                            calibrateEnabled = false
                            onScript(
                                when (axis) {
                                    "x" -> "SHAPER_CALIBRATE AXIS=X"
                                    "y" -> "SHAPER_CALIBRATE AXIS=Y"
                                    else -> "SHAPER_CALIBRATE"
                                }
                            )
                        },
                        label = label,
                        colorIndex = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dimens.font * 3.4f),
                    )
                }
                KsButton(
                    onClick = { showMeasureDialog = false },
                    label = "Cancel",
                    colorIndex = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.font * 3.4f),
                )
            }
        }
    }
}

@Composable
private fun AxisRow(
    axis: String,
    type: String,
    freq: Float,
    onTypeChange: (String) -> Unit,
    onFreqChange: (Float) -> Unit,
    onFreqFinished: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.font * 3.6f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KsText(
            axis,
            size = dimens.font * 1.1f,
            weight = FontWeight.Bold,
            modifier = Modifier.width(dimens.font * 2f),
        )
        Slider(
            value = freq,
            onValueChange = onFreqChange,
            onValueChangeFinished = onFreqFinished,
            valueRange = 0f..133f,
            colors = SliderDefaults.colors(
                thumbColor = KsColors.active,
                activeTrackColor = KsColors.active,
                inactiveTrackColor = KsColors.activeDark,
            ),
            modifier = Modifier.weight(1f),
        )
        KsText(
            String.format(Locale.US, "%.1f Hz", freq),
            size = dimens.font,
            modifier = Modifier
                .width(dimens.font * 5.5f)
                .padding(start = dimens.font * 0.3f),
        )
        Box {
            KsButton(
                onClick = { expanded = true },
                label = type,
                colorIndex = 3,
                fill = false,
                modifier = Modifier
                    .width(dimens.font * 7f)
                    .height(dimens.font * 2.6f),
            )
            if (expanded) {
                KsSelectionDialog(
                    title = "$axis input shaper",
                    options = shaperOptions.map { it to it },
                    selected = type,
                    onSelect = onTypeChange,
                    onDismiss = { expanded = false },
                )
            }
        }
    }
}
