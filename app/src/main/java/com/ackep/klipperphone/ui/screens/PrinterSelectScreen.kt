package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.ackep.klipperphone.data.PrinterProfile
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.AutoMenuGrid
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.MenuItem

@Composable
fun PrinterSelectScreen(
    printers: List<PrinterProfile>,
    activeName: String,
    onSelect: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current

    if (printers.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                KsIcon("printer", dimens.font * 4f, tint = KsColors.textDim)
                KsText(
                    "No printers configured",
                    size = dimens.font * 1.2f,
                    color = KsColors.textDim,
                )
                KsText(
                    "Add [printer Name] sections to KlipperPhone.conf.",
                    size = dimens.font * 0.85f,
                    color = KsColors.textDim,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    val items = printers.mapIndexed { index, printer ->
        MenuItem(
            key = printer.name,
            name = printer.name,
            icon = "printer",
            color = index % 4 + 1,
            active = printer.name == activeName,
            translate = false,
        )
    }

    AutoMenuGrid(
        items = items,
        onItem = { onSelect(it.key) },
    )
}
