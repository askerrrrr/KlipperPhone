package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.ackep.klipperphone.R
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.KsText

/**
 * Shared connection/splash layout: the Klipper logo on the left and one plain
 * centred message on the right, matching KlipperScreen's splash panel.
 */
@Composable
fun ConnectionPanel(
    message: String,
    actions: @Composable RowScope.() -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ks_logo_klipper),
                    contentDescription = "Klipper",
                    modifier = Modifier
                        .size(dimens.font * 12f)
                        .padding(dimens.font * 0.4f),
                )
                Spacer(Modifier.width(dimens.font))
                KsText(
                    message,
                    size = dimens.font * 1.15f,
                    color = KsColors.text,
                    maxLines = 8,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 5.2f)
                .padding(top = dimens.spacing),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            content = actions,
        )
    }
}
