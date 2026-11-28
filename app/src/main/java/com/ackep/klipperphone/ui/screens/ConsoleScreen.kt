package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.ConsoleLine
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.KsMonoStyle
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.KsTextField

@Composable
fun ConsoleScreen(
    state: PrinterUiState,
    onSend: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.console.size) {
        if (state.console.isNotEmpty()) {
            listState.scrollToItem(state.console.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.font * 0.3f))
                .background(KsColors.listBg)
                .padding(horizontal = dimens.font * 0.5f, vertical = dimens.font * 0.3f),
        ) {
            items(state.console) { line ->
                ConsoleLineRow(line)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = dimens.spacing),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KsTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = "G-code command",
                monospace = true,
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 2.4f),
                onDone = {
                    if (input.isNotBlank()) {
                        onSend(input)
                        input = ""
                    }
                },
            )
            KsButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onSend(input)
                        input = ""
                    }
                },
                icon = "complete",
                colorIndex = 1,
                fill = false,
                modifier = Modifier.size(dimens.font * 2.4f),
            )
        }
    }
}

@Composable
private fun ConsoleLineRow(line: ConsoleLine) {
    val dimens = LocalKsDimens.current
    val color = when {
        line.text.startsWith("!!") -> KsColors.error
        line.command -> KsColors.echo
        line.text.startsWith("//") -> KsColors.textDim
        else -> KsColors.text
    }
    KsText(
        text = if (line.command) "> ${line.text}" else line.text,
        size = dimens.font * 0.85f,
        color = color,
        maxLines = 20,
        style = KsMonoStyle,
        modifier = Modifier.padding(vertical = 1.dp),
    )
}
