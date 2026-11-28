package com.ackep.klipperphone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.LED_PREFIXES
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.arr
import com.ackep.klipperphone.data.asArr
import com.ackep.klipperphone.data.asObj
import com.ackep.klipperphone.data.doubles
import com.ackep.klipperphone.data.num
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.data.str
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import kotlin.math.roundToInt

private val ledChannels = listOf(
    "R" to 0,
    "G" to 1,
    "B" to 2,
    "W" to 3,
)

private data class LedDevice(
    val id: String,
    val name: String,
    val colorOrder: String,
    val color: List<Double>,
)

@Composable
fun LedsScreen(
    state: PrinterUiState,
    onSetLed: (String, List<Double>) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val leds = remember(state.config, state.objects) { collectLeds(state) }
    var selectedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(leds) {
        if (selectedId != null && leds.none { it.id == selectedId }) {
            selectedId = null
        }
        if (leds.size == 1) {
            selectedId = leds.first().id
        }
    }

    val selected = leds.firstOrNull { it.id == selectedId }
    BackHandler(enabled = selected != null && leds.size > 1) {
        selectedId = null
    }

    when {
        selected != null -> LedColorPanel(
            led = selected,
            onSetLed = onSetLed,
        )
        leds.isEmpty() -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(dimens.font),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KsIcon("light", dimens.font * 4f, tint = KsColors.textDim)
            Spacer(Modifier.height(dimens.font))
            KsText("No LEDs found", size = dimens.font * 1.1f, color = KsColors.textDim)
        }
        else -> LedSelector(
            leds = leds,
            onSelect = { selectedId = it.id },
        )
    }
}

@Composable
private fun LedSelector(
    leds: List<LedDevice>,
    onSelect: (LedDevice) -> Unit,
) {
    val dimens = LocalKsDimens.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.font * 0.7f),
        horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        items(leds) { led ->
            KsButton(
                onClick = { onSelect(led) },
                icon = "light",
                label = led.name.uppercase(),
                colorIndex = (leds.indexOf(led) % 4) + 1,
                iconSize = dimens.font * 1.8f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimens.font * 5f),
            )
        }
    }
}

@Composable
private fun LedColorPanel(
    led: LedDevice,
    onSetLed: (String, List<Double>) -> Unit,
) {
    val dimens = LocalKsDimens.current
    var color by remember(led.id) { mutableStateOf(led.color) }
    var draggingChannel by remember(led.id) { mutableStateOf(-1) }

    LaunchedEffect(led.color) {
        if (draggingChannel < 0) color = led.color
    }

    fun apply() = onSetLed(led.id, color)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.font * 0.7f),
        horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.8f),
    ) {
        Column(
            modifier = Modifier.weight(1.35f),
            verticalArrangement = Arrangement.spacedBy(dimens.font * 0.35f),
        ) {
            KsText(
                led.name,
                size = dimens.font * 1.3f,
                weight = FontWeight.Bold,
                maxLines = 1,
            )
            for ((letter, index) in ledChannels) {
                if (!led.colorOrder.contains(letter)) continue
                val channelColor = channelPreview(index)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.font * 3.2f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(dimens.font * 2.6f)
                            .padding(dimens.font * 0.2f)
                            .clip(RoundedCornerShape(dimens.font * 0.35f))
                            .background(channelColor)
                            .clickable {
                                val next = MutableList(4) { 0.0 }
                                next[index] = 1.0
                                color = next
                                apply()
                            }
                    )
                    Slider(
                        value = (color.getOrElse(index) { 0.0 } * 255).toFloat(),
                        onValueChange = { value ->
                            draggingChannel = index
                            color = color.toMutableList().also { it[index] = value.toDouble() / 255.0 }
                        },
                        onValueChangeFinished = {
                            draggingChannel = -1
                            apply()
                        },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = KsColors.active,
                            activeTrackColor = KsColors.active,
                            inactiveTrackColor = KsColors.activeDark,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = dimens.font * 0.4f),
                    )
                    KsText(
                        "${(color.getOrElse(index) { 0.0 } * 255).roundToInt()}",
                        size = dimens.font,
                        modifier = Modifier.width(dimens.font * 2.4f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimens.font * 0.5f),
        ) {
            val preview = rgbwToRgb(color)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimens.font * 5.5f)
                    .clip(RoundedCornerShape(dimens.font * 0.5f))
                    .background(
                        Color(
                            preview[0].toFloat(),
                            preview[1].toFloat(),
                            preview[2].toFloat(),
                        )
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                KsText(
                    rgbToHex(preview),
                    size = dimens.font,
                    weight = FontWeight.Bold,
                    color = if (preview.sum() > 1.5) Color.Black else Color.White,
                    modifier = Modifier.padding(dimens.font * 0.4f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                PresetButton(
                    label = "Off",
                    color = Color.Black,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        color = List(4) { 0.0 }
                        apply()
                    },
                )
                PresetButton(
                    label = "On",
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        color = List(4) { index ->
                            if (led.colorOrder.contains(ledChannels[index].first)) 1.0 else 0.0
                        }
                        apply()
                    },
                )
            }
        }
    }
}

@Composable
private fun PresetButton(
    label: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val shape = if (KsColors.squareButtons) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(dimens.font * 0.35f)
    }
    Column(
        modifier = modifier
            .height(dimens.font * 4.2f)
            .clip(shape)
            .background(KsColors.listBg)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(dimens.font * 1.8f)
                .clip(RoundedCornerShape(dimens.font * 0.25f))
                .background(color)
        )
        Spacer(Modifier.height(dimens.font * 0.15f))
        KsText(label, size = dimens.font * 0.85f)
    }
}

private fun collectLeds(state: PrinterUiState): List<LedDevice> {
    val config = state.config
    val ids = LinkedHashSet<String>()
    config?.keys?.forEach { section ->
        if (LED_PREFIXES.any { section.startsWith("$it ") }) ids += section
    }
    state.objects.keys.forEach { name ->
        if (LED_PREFIXES.any { name.startsWith("$it ") }) ids += name
    }
    return ids.mapNotNull { id ->
        val name = id.substringAfter(' ')
        if (name.startsWith("_")) return@mapNotNull null
        val section = config?.obj(id)
        val order = section?.let { colorOrder(it) } ?: "RGB"
        val colorObject = state.objects[id]?.asObj()
        val live = colorObject?.arr("color_data")
            ?.firstOrNull()
            ?.asArr()
            ?.doubles()
            .orEmpty()
        val color = if (live.size >= 3) {
            List(4) { index -> live.getOrElse(index) { 0.0 } }
        } else {
            List(4) { index ->
                when (index) {
                    0 -> section?.num("initial_red") ?: 0.0
                    1 -> section?.num("initial_green") ?: 0.0
                    2 -> section?.num("initial_blue") ?: 0.0
                    else -> section?.num("initial_white") ?: 0.0
                }
            }
        }
        LedDevice(id = id, name = name, colorOrder = order, color = color)
    }
}

private fun colorOrder(section: kotlinx.serialization.json.JsonObject): String {
    section.str("color_order")
        .uppercase()
        .filter { it in "RGBW" }
        .takeIf { it.isNotEmpty() }
        ?.let { return it }
    val keys = section.keys
    val order = buildString {
        if ("initial_red" in keys || "red_pin" in keys) append('R')
        if ("initial_green" in keys || "green_pin" in keys) append('G')
        if ("initial_blue" in keys || "blue_pin" in keys) append('B')
        if ("initial_white" in keys || "white_pin" in keys) append('W')
    }
    return order.ifBlank { "RGB" }
}

private fun rgbwToRgb(color: List<Double>): List<Double> {
    val r = color.getOrElse(0) { 0.0 }
    val g = color.getOrElse(1) { 0.0 }
    val b = color.getOrElse(2) { 0.0 }
    val w = color.getOrElse(3) { 0.0 }
    if (r == 0.0 && g == 0.0 && b == 0.0) return listOf(w, w, w)
    return listOf(
        r + (1 - r) * w / 3,
        g + (1 - g) * w / 3,
        b + (1 - b) * w / 3,
    )
}

private fun channelPreview(index: Int): Color = when (index) {
    0 -> Color(1f, 0f, 0f)
    1 -> Color(0f, 1f, 0f)
    2 -> Color(0f, 0f, 1f)
    else -> Color.White
}

private fun rgbToHex(color: List<Double>): String {
    fun channel(value: Double): String =
        (value.coerceIn(0.0, 1.0) * 255).roundToInt().toString(16).padStart(2, '0')
    return "#${channel(color[0])}${channel(color[1])}${channel(color[2])}".uppercase()
}
