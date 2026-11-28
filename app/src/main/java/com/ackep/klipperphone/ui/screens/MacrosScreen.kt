package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun MacrosScreen(
    state: PrinterUiState,
    onRunMacro: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current

    if (state.macros.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            KsText(
                "No macros found",
                size = dimens.font,
                color = KsColors.textDim,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimens.spacing),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        itemsIndexed(state.macros, key = { _, macro -> macro.name }) { _, macro ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimens.font * 0.45f))
                    .background(KsColors.listBg)
                    .padding(
                        start = dimens.font * 0.85f,
                        end = dimens.font * 0.7f,
                        top = dimens.font * 0.45f,
                        bottom = dimens.font * 0.45f,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KsIcon(
                    "custom-script",
                    dimens.font * 2.1f,
                    tint = KsColors.text,
                )
                Spacer(Modifier.width(dimens.font * 0.7f))
                Column(Modifier.weight(1f)) {
                    KsText(
                        macro.name.replace('_', ' '),
                        size = dimens.font * 1.05f,
                        weight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    if (macro.description.isNotBlank()) {
                        KsText(
                            macro.description,
                            size = dimens.font * 0.8f,
                            color = KsColors.textDim,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(dimens.font * 0.5f))
                KsButton(
                    onClick = { onRunMacro(macro.name) },
                    icon = "resume",
                    colorIndex = 3,
                    iconSize = dimens.font * 1.6f,
                    fill = false,
                    modifier = Modifier.size(dimens.font * 3.2f),
                )
            }
        }
    }
}
