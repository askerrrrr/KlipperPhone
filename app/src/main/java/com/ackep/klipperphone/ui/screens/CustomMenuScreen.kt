package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.ackep.klipperphone.data.AppConfig
import com.ackep.klipperphone.data.MenuEntry
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.AutoMenuGrid
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.MenuItem

@Composable
fun CustomMenuScreen(
    config: AppConfig,
    path: String,
    onEntry: (MenuEntry) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val entries = config.childrenOf(path).filter { it.isEnabled }

    if (entries.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                KsText(
                    "This menu is empty",
                    size = dimens.font * 1.2f,
                    color = KsColors.textDim,
                    textAlign = TextAlign.Center,
                )
                KsText(
                    "Add entries under [$path] in KlipperPhone.conf",
                    size = dimens.font * 0.85f,
                    color = KsColors.textDim,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    val items = entries.mapIndexed { index, entry ->
        MenuItem(
            key = entry.path,
            name = entry.name,
            icon = entry.icon,
            color = entry.colorIndex ?: (index % 4 + 1),
            translate = false,
        )
    }

    AutoMenuGrid(
        items = items,
        onItem = { item ->
            entries.firstOrNull { it.path == item.key }?.let(onEntry)
        },
    )
}
