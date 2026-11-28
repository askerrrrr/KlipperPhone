package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterSettings
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.KsDimens
import com.ackep.klipperphone.ui.KsFontScale
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.KsTextField
import com.ackep.klipperphone.ui.ksDimens

@Composable
fun ConnectScreen(
    initial: PrinterSettings,
    onConnect: (PrinterSettings) -> Unit,
    fontScale: Float = 1f,
    onBack: (() -> Unit)? = null,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(KsColors.bg)
    ) {
        val dimens = ksDimens(maxWidth, maxHeight, fontScale)
        KsFontScale {
            androidx.compose.runtime.CompositionLocalProvider(LocalKsDimens provides dimens) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(dimens.font),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dimens.font * 3f),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        if (onBack != null) {
                            KsButton(
                                onClick = onBack,
                                icon = "back",
                                iconSize = dimens.font * 2f,
                                fill = false,
                                backgroundColor = Color.Transparent,
                                modifier = Modifier.size(dimens.font * 3f),
                            )
                        }
                    }
                    Spacer(Modifier.weight(0.7f))
                    Row(
                        modifier = Modifier
                            .widthIn(max = dimens.font * 44)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(dimens.font * 0.8f))
                            .background(KsColors.bg)
                            .border(1.dp, KsColors.activeDark, RoundedCornerShape(dimens.font * 0.8f))
                            .padding(dimens.font * 1.6f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(dimens.font * 2f),
                    ) {
                        Column(
                            modifier = Modifier.weight(0.9f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(dimens.font * 9f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(com.ackep.klipperphone.R.drawable.ks_logo_klipper),
                                    contentDescription = "KlipperScreen",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Spacer(Modifier.height(dimens.font * 0.8f))
                            KsText(
                                "KlipperScreen",
                                size = dimens.font * 1.8f,
                                weight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            KsText(
                                "for Android",
                                size = dimens.font,
                                color = KsColors.textDim,
                                textAlign = TextAlign.Center,
                            )
                        }
                        ConnectForm(
                            initial = initial,
                            dimens = dimens,
                            onConnect = onConnect,
                            modifier = Modifier.weight(1.1f),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    KsText(
                        "Connect to Moonraker (Klipper) on port 7125. UI and icons follow the KlipperScreen project (AGPL-3.0).",
                        size = dimens.font * 0.8f,
                        color = KsColors.textDim,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = dimens.font * 2f),
                    )
                    Spacer(Modifier.height(dimens.font * 0.5f))
                }
            }
        }
    }
}

@Composable
private fun ConnectForm(
    initial: PrinterSettings,
    dimens: KsDimens,
    onConnect: (PrinterSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var host by remember { mutableStateOf(initial.host) }
    var port by remember { mutableStateOf(initial.port.toString()) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var demo by remember { mutableStateOf(initial.demo) }

    Column(modifier = modifier) {
        KsText("Moonraker host", size = dimens.font * 0.95f, color = KsColors.textDim)
        Spacer(Modifier.height(dimens.font * 0.25f))
        KsTextField(
            value = host,
            onValueChange = { host = it },
            placeholder = "192.168.1.100",
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 2.3f),
        )
        Spacer(Modifier.height(dimens.font * 0.7f))
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.8f)) {
            Column(modifier = Modifier.weight(0.45f)) {
                KsText("Port", size = dimens.font * 0.95f, color = KsColors.textDim)
                Spacer(Modifier.height(dimens.font * 0.25f))
                KsTextField(
                    value = port,
                    onValueChange = { port = it.filter { ch -> ch.isDigit() }.take(5) },
                    placeholder = "7125",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.font * 2.3f),
                )
            }
            Column(modifier = Modifier.weight(0.55f)) {
                KsText("API key (optional)", size = dimens.font * 0.95f, color = KsColors.textDim)
                Spacer(Modifier.height(dimens.font * 0.25f))
                KsTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    placeholder = "",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.font * 2.3f),
                )
            }
        }
        Spacer(Modifier.height(dimens.font * 0.8f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.font * 0.3f))
                .clickable { demo = !demo }
                .padding(vertical = dimens.font * 0.25f),
        ) {
            Box(
                modifier = Modifier
                    .size(dimens.font * 1.4f)
                    .clip(RoundedCornerShape(dimens.font * 0.2f))
                    .background(if (demo) KsColors.active else KsColors.activeDark)
                    .border(1.dp, KsColors.lines, RoundedCornerShape(dimens.font * 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                if (demo) KsIcon("complete", dimens.font)
            }
            Spacer(Modifier.width(dimens.font * 0.5f))
            KsText("Demo mode (no printer required)", size = dimens.font * 0.95f)
        }
        Spacer(Modifier.height(dimens.font * 0.9f))
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.6f)) {
            KsButton(
                onClick = {
                    onConnect(
                        PrinterSettings(
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 7125,
                            apiKey = apiKey.trim(),
                            demo = true,
                        )
                    )
                },
                label = "Demo",
                icon = "printer",
                iconSize = dimens.font * 1.5f,
                colorIndex = 4,
                modifier = Modifier
                    .weight(0.75f)
                    .height(dimens.font * 4.2f),
                fill = true,
            )
            KsButton(
                onClick = {
                    onConnect(
                        PrinterSettings(
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 7125,
                            apiKey = apiKey.trim(),
                            demo = demo,
                        )
                    )
                },
                label = "Connect",
                icon = "complete",
                iconSize = dimens.font * 1.5f,
                colorIndex = 1,
                enabled = demo || host.isNotBlank(),
                modifier = Modifier
                    .weight(1.25f)
                    .height(dimens.font * 4.2f),
                fill = true,
            )
        }
    }
}
