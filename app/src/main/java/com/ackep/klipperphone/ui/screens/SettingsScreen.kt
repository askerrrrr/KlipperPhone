package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.ackep.klipperphone.data.AppConfig
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.KsThemes
import com.ackep.klipperphone.ui.L10n
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsSelectionDialog
import com.ackep.klipperphone.ui.components.KsText

private val fontSizeOptions = listOf(
    "small" to "Small",
    "medium" to "Medium",
    "large" to "Large",
    "extralarge" to "Extra Large",
)

private val screenTimeoutOptions = listOf(
    "off" to "Never",
    "60" to "1 minute",
    "120" to "2 minutes",
    "300" to "5 minutes",
    "900" to "15 minutes",
    "1800" to "30 minutes",
    "3600" to "1 hour",
    "7200" to "2 hours",
    "14400" to "4 hours",
)

@Composable
fun SettingsScreen(
    state: PrinterUiState,
    config: AppConfig,
    onUpdateMain: (Map<String, String>) -> Unit,
    onEditConnection: () -> Unit,
    onToggleDemo: () -> Unit,
    onCloseApp: () -> Unit,
    onOpenConfig: () -> Unit,
    demo: Boolean,
) {
    val dimens = LocalKsDimens.current
    var confirmClose by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        SettingsSectionTitle("Appearance")
        DropdownSetting(
            label = "Theme",
            current = KsThemes.byId(config.theme).label,
            options = KsThemes.all.map { it.id to it.label },
            onSelect = { onUpdateMain(mapOf("theme" to it)) },
        )
        DropdownSetting(
            label = "Language",
            current = L10n.label(config.language),
            options = L10n.options(),
            onSelect = { onUpdateMain(mapOf("language" to it)) },
        )
        DropdownSetting(
            label = "Font Size",
            current = fontSizeOptions.firstOrNull { it.first == config.fontSize }?.second
                ?: config.fontSize,
            options = fontSizeOptions,
            onSelect = { onUpdateMain(mapOf("font_size" to it)) },
        )

        SettingsSectionTitle("Display")
        DropdownSetting(
            label = "Screen Power Off Time",
            current = timeoutLabel(config.screenPowerOffSeconds),
            options = screenTimeoutOptions,
            onSelect = { onUpdateMain(mapOf("screen_blanking" to it)) },
        )
        DropdownSetting(
            label = "Screen Power Off Time (Printing)",
            current = timeoutLabel(config.screenPowerOffPrintingSeconds),
            options = screenTimeoutOptions,
            onSelect = { onUpdateMain(mapOf("screen_blanking_printing" to it)) },
        )

        SettingsSectionTitle("Behaviour")
        ToggleSetting(
            label = "Confirm Emergency Stop",
            checked = config.confirmEstop,
            onCheckedChange = {
                onUpdateMain(mapOf("confirm_estop" to it.toString()))
            },
        )
        ToggleSetting(
            label = "Macro shortcut on sidebar",
            checked = config.macroShortcutOnSidebar,
            onCheckedChange = {
                onUpdateMain(mapOf("side_macro_shortcut" to it.toString()))
            },
        )

        SettingsSectionTitle("Printing")
        ToggleSetting(
            label = "Auto-open Extrude On Pause",
            checked = config.autoOpenExtrude,
            onCheckedChange = {
                onUpdateMain(mapOf("auto_open_extrude" to it.toString()))
            },
        )

        SettingsSectionTitle("Connection")
        SettingsRow(
            label = "Moonraker host",
            value = state.host,
            action = "Edit",
            actionColor = 4,
            onAction = onEditConnection,
        )

        SettingsSectionTitle("Configuration")
        SettingsRow(
            label = "Configuration file",
            value = "KlipperPhone.conf",
            action = "Edit",
            actionColor = 4,
            onAction = onOpenConfig,
        )

        SettingsSectionTitle("Mode")
        SettingsRow(
            label = "Demo mode",
            value = if (demo) "On" else "Off",
            action = if (demo) "Disable" else "Enable",
            actionColor = 4,
            onAction = onToggleDemo,
        )

        SettingsSectionTitle("About")
        KsText(
            "KlipperPhone 0.1.0",
            size = dimens.font,
            weight = FontWeight.Bold,
        )
        KsText(
            "An Android re-implementation of KlipperScreen (github.com/KlipperScreen/KlipperScreen). " +
                "Themes and icons are based on the KlipperScreen styles. " +
                "KlipperScreen is licensed under AGPL-3.0; this app is distributed under the same license.",
            size = dimens.font * 0.82f,
            color = KsColors.textDim,
            maxLines = 8,
        )
        Spacer(Modifier.height(dimens.font * 0.3f))
        KsButton(
            onClick = { confirmClose = true },
            icon = "shutdown",
            label = "Close application",
            colorIndex = 2,
            iconSize = dimens.font * 1.4f,
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 3.4f),
        )
    }

    if (confirmClose) {
        ConfirmDialog(
            message = "Close KlipperPhone? The printer will keep printing.",
            confirmLabel = "Close app",
            onConfirm = onCloseApp,
            onDismiss = { confirmClose = false },
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    val dimens = LocalKsDimens.current
    KsText(
        title,
        size = dimens.font * 1.15f,
        weight = FontWeight.Bold,
        modifier = Modifier.padding(top = dimens.font * 0.35f),
    )
}

@Composable
private fun DropdownSetting(
    label: String,
    current: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    val dimens = LocalKsDimens.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.font * 0.35f))
            .background(KsColors.listBg)
            .padding(horizontal = dimens.font * 0.7f, vertical = dimens.font * 0.35f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KsText(
            label,
            size = dimens.font,
            weight = FontWeight.Medium,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(dimens.font * 0.5f))
        Box {
            KsButton(
                onClick = { expanded = true },
                label = current,
                colorIndex = 4,
                fill = false,
                modifier = Modifier
                    .width(dimens.font * 10f)
                    .height(dimens.font * 2.3f),
            )
            if (expanded) {
                KsSelectionDialog(
                    title = label,
                    options = options,
                    selected = options.firstOrNull { it.second == current }?.first,
                    onSelect = onSelect,
                    onDismiss = { expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ToggleSetting(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val dimens = LocalKsDimens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.font * 0.35f))
            .background(KsColors.listBg)
            .padding(horizontal = dimens.font * 0.7f, vertical = dimens.font * 0.35f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KsText(
            label,
            size = dimens.font,
            weight = FontWeight.Medium,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(dimens.font * 0.5f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KsColors.text,
                checkedTrackColor = KsColors.active,
                uncheckedThumbColor = KsColors.textDim,
                uncheckedTrackColor = KsColors.activeDark,
            ),
        )
    }
}

@Composable
private fun SettingsRow(
    label: String,
    value: String,
    action: String? = null,
    actionColor: Int = 4,
    onAction: (() -> Unit)? = null,
) {
    val dimens = LocalKsDimens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.font * 0.35f))
            .background(KsColors.listBg)
            .padding(horizontal = dimens.font * 0.7f, vertical = dimens.font * 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            KsText(label, size = dimens.font, weight = FontWeight.Medium)
            KsText(value, size = dimens.font * 0.85f, color = KsColors.textDim)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.width(dimens.font * 0.5f))
            KsButton(
                onClick = onAction,
                label = action,
                colorIndex = actionColor,
                fill = false,
                modifier = Modifier
                    .width(dimens.font * 10f)
                    .height(dimens.font * 2.3f),
            )
        }
    }
}

private fun timeoutLabel(seconds: Int): String {
    if (seconds <= 0) return "Never"
    return screenTimeoutOptions.firstOrNull { it.first == seconds.toString() }?.second
        ?: if (seconds % 3600 == 0) "${seconds / 3600} hours"
        else "${seconds / 60} minutes"
}
