package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ackep.klipperphone.data.AppConfig
import com.ackep.klipperphone.data.LED_PREFIXES
import com.ackep.klipperphone.data.MenuEntry
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.AutoMenuGrid
import com.ackep.klipperphone.ui.components.ImmersiveDialogWindow
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.MenuItem
import java.util.Locale
import kotlin.math.abs

@Composable
fun MoreScreen(
    state: PrinterUiState,
    onNavigate: (String, String) -> Unit,
    onSaveConfig: () -> Unit,
    appConfig: AppConfig = AppConfig(),
    onCustomEntry: (MenuEntry) -> Unit = {},
    onApplyZOffset: (String) -> Unit = {},
) {
    var showSaveConfirm by rememberSaveable { mutableStateOf(false) }
    val config = state.config?.keys ?: emptySet()
    val objects = state.objects.keys

    val hasLeds = config.any { section ->
        LED_PREFIXES.any { prefix -> section.startsWith("$prefix ") }
    } || objects.any { name -> LED_PREFIXES.any { name.startsWith("$it ") } }
    val hasPins = config.any {
        it.startsWith("output_pin ") || it.startsWith("pwm_tool ")
    } || objects.any {
        it.startsWith("output_pin ") || it.startsWith("pwm_tool ")
    }

    val builtInItems = listOf(
        MenuItem(
            "bedlevel", "Bed Level", "bed-level", 1,
            config.contains("bed_screws") || config.contains("screws_tilt_adjust"),
        ),
        MenuItem("bedmesh", "Bed Mesh", "bed-mesh", 2, config.contains("bed_mesh")),
        MenuItem("zcalibrate", "Z Calibrate", "z-farther", 3),
        MenuItem("limits", "Limits", "fine-tune", 4),
        MenuItem("fan", "Fan", "fan", 1, state.fans.isNotEmpty()),
        MenuItem("led", "Leds", "light", 2, hasLeds),
        MenuItem("macros", "Macros", "custom-script", 3, state.macros.isNotEmpty()),
        MenuItem("pins", "Pins", "hashtag", 4, hasPins),
        MenuItem("power", "Power", "shutdown", 1, state.powerDevices.isNotEmpty()),
        MenuItem("camera", "Camera", "camera", 2, state.cameras.isNotEmpty()),
        MenuItem("console", "Console", "console", 3),
        MenuItem("updater", "Update", "refresh", 4),
        MenuItem("input_shaper", "Input Shaper", "move", 1, config.contains("input_shaper")),
        MenuItem("save", "Save Config", "complete", 2),
        MenuItem("settings", "KlipperPhone", "settings", 3),
        MenuItem("network", "Network", "network", 4),
        MenuItem("notifications", "Notifications", "notifications", 1),
        MenuItem("spoolman", "Spoolman", "spoolman", 2, false),
        MenuItem("system", "System", "info", 3, state.connected),
        MenuItem("fine_tune", "Fine Tuning", "fine-tune", 4, state.isPrinting),
    ).filter { it.enabled }

    val builtInKeys = builtInItems.map { it.key }.toSet()
    val custom = appConfig.moreMenuItems()
        .filter { it.isEnabled && it.key !in builtInKeys }
    val items = builtInItems + custom.mapIndexed { index, entry ->
        MenuItem(
            key = "custom:${entry.path}",
            name = entry.name,
            icon = entry.icon,
            color = entry.colorIndex ?: (index % 4 + 1),
            translate = false,
        )
    }

    AutoMenuGrid(
        items = items,
        onItem = { item ->
            val customEntry = custom.firstOrNull { "custom:${it.path}" == item.key }
            when {
                customEntry != null -> onCustomEntry(customEntry)
                item.key == "save" -> showSaveConfirm = true
                else -> onNavigate(item.key, item.name)
            }
        },
    )

    if (showSaveConfirm) {
        SaveConfigDialog(
            zOffset = state.zOffset,
            availableCommands = state.availableCommands,
            onSave = {
                showSaveConfirm = false
                onSaveConfig()
            },
            onApplyZOffset = { command ->
                showSaveConfirm = false
                onApplyZOffset(command)
            },
            onDismiss = { showSaveConfirm = false },
        )
    }
}

@Composable
private fun SaveConfigDialog(
    zOffset: Double,
    availableCommands: Set<String>,
    onSave: () -> Unit,
    onApplyZOffset: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val hasOffset = abs(zOffset) > 0.0001
    val canApplyProbe = "Z_OFFSET_APPLY_PROBE" in availableCommands
    val canApplyEndstop = "Z_OFFSET_APPLY_ENDSTOP" in availableCommands
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .width(dimens.font * 27f)
                .clip(RoundedCornerShape(dimens.font * 0.5f))
                .background(KsColors.bg)
                .padding(dimens.font * 0.8f),
            verticalArrangement = Arrangement.spacedBy(dimens.font * 0.5f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KsText(
                "Save configuration?",
                size = dimens.font * 1.25f,
                weight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            KsText(
                "Klipper will reboot",
                size = dimens.font,
                color = KsColors.textDim,
                textAlign = TextAlign.Center,
            )
            if (hasOffset) {
                Spacer(Modifier.height(dimens.font * 0.2f))
                KsText(
                    "Apply ${String.format(Locale.US, "%+.3f", zOffset)} offset?",
                    size = dimens.font,
                    textAlign = TextAlign.Center,
                )
                if (canApplyProbe || canApplyEndstop) {
                    Row(horizontalArrangement = Arrangement.spacedBy(dimens.spacing)) {
                        if (canApplyProbe) {
                            KsButton(
                                onClick = { onApplyZOffset("Z_OFFSET_APPLY_PROBE") },
                                label = "Save Z Probe",
                                colorIndex = 1,
                                iconSize = dimens.font * 1.2f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(dimens.font * 3.2f),
                            )
                        }
                        if (canApplyEndstop) {
                            KsButton(
                                onClick = { onApplyZOffset("Z_OFFSET_APPLY_ENDSTOP") },
                                label = "Save Z Endstop",
                                colorIndex = 2,
                                iconSize = dimens.font * 1.2f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(dimens.font * 3.2f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(dimens.font * 0.3f))
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.spacing)) {
                KsButton(
                    onClick = onSave,
                    icon = "complete",
                    label = "Save",
                    colorIndex = 1,
                    iconSize = dimens.font * 1.3f,
                    modifier = Modifier
                        .weight(1f)
                        .height(dimens.font * 3.4f),
                )
                KsButton(
                    onClick = onDismiss,
                    icon = "cancel",
                    label = "Cancel",
                    colorIndex = 2,
                    iconSize = dimens.font * 1.3f,
                    modifier = Modifier
                        .weight(1f)
                        .height(dimens.font * 3.4f),
                )
            }
        }
    }
}
