package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.data.roundInt
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.HeaterGraph
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun HeaterListPanel(
    heaters: List<Heater>,
    onHeaterClick: (Heater) -> Unit,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    onTempClick: (Heater) -> Unit = onHeaterClick,
    hiddenIds: Set<String> = emptySet(),
) {
    val dimens = LocalKsDimens.current
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 1.7f)
                .padding(horizontal = dimens.font * 0.35f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            KsText(
                "Temp (°C)",
                size = dimens.font * 0.95f,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(dimens.font * 1.8f))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimens.font * 0.12f),
        ) {
            for (heater in heaters) {
                HeaterRow(
                    heater = heater,
                    selected = heater.id == selectedId,
                    visible = heater.id !in hiddenIds,
                    onClick = { onHeaterClick(heater) },
                    onTempClick = { onTempClick(heater) },
                )
            }
        }
        HeaterGraph(
            heaters = heaters.filter { it.id !in hiddenIds },
            modifier = Modifier
                .weight(1.15f)
                .fillMaxWidth()
                .padding(
                    start = dimens.font * 0.35f,
                    end = dimens.font * 0.35f,
                    top = dimens.font * 0.3f,
                    bottom = dimens.font * 0.2f,
                ),
        )
    }
}

@Composable
fun HeaterRow(
    heater: Heater,
    selected: Boolean,
    visible: Boolean = true,
    onClick: () -> Unit,
    onTempClick: () -> Unit = onClick,
) {
    val dimens = LocalKsDimens.current
    val bar = Color(heater.color)
    val shape = if (KsColors.squareButtons) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(dimens.font * 0.4f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.font * 2.15f)
            .padding(horizontal = dimens.font * 0.35f, vertical = 1.dp)
            .clip(shape)
            .background(if (selected) KsColors.activeDark else KsColors.listBg)
            .drawBehind {
                if (visible) {
                    val w = dimens.font.toPx() * 0.4f
                    drawRect(color = bar, topLeft = Offset(0f, 0f), size = Size(w, size.height))
                }
            }
            .padding(start = dimens.font * 0.8f, end = dimens.font * 0.5f),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Tap the name to toggle its graph visibility (main menu) or select
            // the heater for delta adjustment (temperature panel).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(onClick = onClick),
            ) {
                KsIcon(heater.icon, dimens.font * 1.25f)
                Spacer(Modifier.width(dimens.font * 0.38f))
                KsText(
                    text = heater.name,
                    size = dimens.font,
                    color = if (visible) KsColors.text else KsColors.textDim,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
            // Tap the temperature value to open the keypad.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onTempClick)
                    .padding(horizontal = dimens.font * 0.3f),
            ) {
                KsText(
                    text = heater.temperature.roundInt(),
                    size = dimens.font,
                    weight = FontWeight.Medium,
                )
                if (heater.target > 0) {
                    KsText(
                        text = " / ",
                        size = dimens.font,
                        color = KsColors.textDim,
                    )
                    KsText(
                        text = heater.target.roundInt(),
                        size = dimens.font,
                        weight = FontWeight.Medium,
                    )
                }
            }
            Spacer(Modifier.width(dimens.font * 0.3f))
        }
    }
}
