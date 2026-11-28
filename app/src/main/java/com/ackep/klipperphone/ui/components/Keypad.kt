package com.ackep.klipperphone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens

/**
 * Numeric keypad following KlipperScreen's `widgets/keypad.py` layout:
 * entry field with a close button, rounded numpad grid, and an action row.
 */
@Composable
fun KeypadPanel(
    title: String,
    initial: Double,
    maxValue: Int,
    onSet: (Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    extraLabel: String? = null,
    onExtra: ((Int) -> Unit)? = null,
    extraMinValue: Int = 0,
) {
    val dimens = LocalKsDimens.current
    var entry by remember(initial) {
        mutableStateOf(if (initial > 0) initial.toInt().toString() else "")
    }
    var error by remember { mutableStateOf(false) }

    fun append(value: String) {
        error = false
        if (value == "." && entry.contains(".")) return
        if (entry.length >= 5) return
        entry += value
    }

    fun submit() {
        val parsed = entry.toIntOrNull()
        if (parsed == null || parsed < 0 || parsed > maxValue) {
            error = true
            return
        }
        onSet(parsed)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimens.spacing),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 2.2f)
                    .clip(RoundedCornerShape(dimens.font * 0.25f))
                    .background(KsColors.activeDark),
                contentAlignment = Alignment.Center,
            ) {
                KsText(
                    text = if (entry.isEmpty()) "0" else entry,
                    size = dimens.font * 1.4f,
                    weight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
            KsButton(
                onClick = onCancel,
                icon = "cancel",
                iconSize = dimens.font * 1.2f,
                fill = false,
                modifier = Modifier
                    .width(dimens.font * 2.2f)
                    .height(dimens.font * 2.2f),
                backgroundColor = KsColors.activeDark,
            )
        }
        KsText(
            text = title,
            size = dimens.font * 0.9f,
            color = if (error) KsColors.error else KsColors.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.font * 0.7f))
                .background(KsColors.bg),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("B", "0", "."),
                )
                for (row in rows) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        for (key in row) {
                            KsButton(
                                onClick = {
                                    when (key) {
                                        "B" -> entry = entry.dropLast(1)
                                        else -> append(key)
                                    }
                                },
                                icon = if (key == "B") "backspace" else null,
                                label = if (key == "B") null else key,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                backgroundColor = KsColors.buttonsBg,
                                fontSize = dimens.font * 1.2f,
                                iconSize = dimens.font * 1.4f,
                                bold = true,
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 2.6f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            if (extraLabel != null && onExtra != null) {
                KsButton(
                    onClick = {
                        val parsed = entry.toIntOrNull() ?: 0
                        onExtra(parsed)
                    },
                    label = extraLabel,
                    colorIndex = 2,
                    enabled = (entry.toIntOrNull() ?: 0) > extraMinValue,
                    fontSize = dimens.font * 0.9f,
                    modifier = Modifier.weight(1f),
                    fill = true,
                )
            }
            KsButton(
                onClick = ::submit,
                icon = "complete",
                iconSize = dimens.font * 1.5f,
                colorIndex = 1,
                modifier = Modifier.weight(1f),
                fill = true,
            )
        }
    }
}
