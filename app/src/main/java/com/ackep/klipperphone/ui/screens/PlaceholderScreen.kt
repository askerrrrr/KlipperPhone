package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun PlaceholderScreen(title: String, icon: String = "info") {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.font * 3f),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KsIcon(icon, dimens.font * 5f, tint = KsColors.textDim)
        Spacer(Modifier.height(dimens.font))
        KsText(
            title,
            size = dimens.font * 1.4f,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(dimens.font * 0.5f))
        KsText(
            "This KlipperScreen panel is not implemented in the Android port yet.\n" +
                "The navigation, Moonraker connection and core printer panels are functional.",
            size = dimens.font * 0.9f,
            color = KsColors.textDim,
            maxLines = 4,
            textAlign = TextAlign.Center,
        )
    }
}
