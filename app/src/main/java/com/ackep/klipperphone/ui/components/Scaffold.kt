package com.ackep.klipperphone.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.data.HeaterKind
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.roundInt
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.L10n
import com.ackep.klipperphone.ui.KsDimens
import com.ackep.klipperphone.ui.KsFontScale
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.ksDimens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KsScaffold(
    state: PrinterUiState,
    title: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onShortcut: () -> Unit,
    onEmergency: () -> Unit,
    onShutdown: () -> Unit,
    onDismissMessage: () -> Unit,
    fontScale: Float = 1f,
    use24h: Boolean = true,
    showPrinterName: Boolean = true,
    showPrinterSelect: Boolean = false,
    onPrinterSelect: () -> Unit = {},
    showShortcut: Boolean = true,
    screenBlankSeconds: Int = 0,
    screenBlankPrintingSeconds: Int = 0,
    translateTitle: Boolean = true,
    content: @Composable (KsDimens) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var blanked by remember { mutableStateOf(false) }

    fun setScreenBlanked(value: Boolean) {
        if (blanked == value) return
        blanked = value
        val window = activity?.window ?: return
        if (value) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply {
                screenBrightness = 0f
            }
        } else {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply {
                screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }

    val blankTimeout = if (state.isPrinting) {
        screenBlankPrintingSeconds
    } else {
        screenBlankSeconds
    }

    LaunchedEffect(blankTimeout, state.isPrinting) {
        lastInteraction = System.currentTimeMillis()
        if (blankTimeout <= 0) {
            setScreenBlanked(false)
            return@LaunchedEffect
        }
        while (true) {
            delay(1_000)
            if (System.currentTimeMillis() - lastInteraction >= blankTimeout * 1_000L) {
                setScreenBlanked(true)
            }
        }
    }

    // KlipperScreen closes the screensaver on every printer state change and
    // every popup message: job finished, error, pause, Klipper/Moonraker
    // disconnect or reconnect, warnings and G-code errors.
    val wakeSignature = listOf<Any?>(
        state.connection,
        state.connectionAttempt,
        state.connectionError,
        state.klippyState,
        state.klippyMessage,
        state.printState,
        state.printFilename,
        state.warnings,
        state.displayMessage,
        state.saveConfigPrompt,
        state.lastGcodeResponse.takeIf { isWakeGcodeResponse(it) },
    )
    var lastWakeSignature by remember { mutableStateOf(wakeSignature) }
    LaunchedEffect(wakeSignature) {
        if (wakeSignature != lastWakeSignature) {
            lastWakeSignature = wakeSignature
            lastInteraction = System.currentTimeMillis()
            setScreenBlanked(false)
        }
    }

    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { window ->
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window.attributes = window.attributes.apply {
                    screenBrightness =
                        android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(KsColors.bg)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteraction = System.currentTimeMillis()
                        if (blanked) setScreenBlanked(false)
                    }
                }
            }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val dimens = ksDimens(maxWidth, maxHeight, fontScale)
            KsFontScale {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalKsDimens provides dimens
                ) {
                    Row(Modifier.fillMaxSize()) {
                        ActionBar(
                            state = state,
                            canGoBack = canGoBack,
                            onBack = onBack,
                            onHome = onHome,
                            onShortcut = onShortcut,
                            onEmergency = onEmergency,
                            onShutdown = onShutdown,
                            showPrinterSelect = showPrinterSelect,
                            onPrinterSelect = onPrinterSelect,
                            showShortcut = showShortcut,
                            dimens = dimens,
                        )
                        Column(Modifier.fillMaxSize()) {
                            TitleBar(
                                state = state,
                                title = title,
                                translateTitle = translateTitle,
                                dimens = dimens,
                                use24h = use24h,
                                showPrinterName = showPrinterName,
                            )
                            Box(Modifier.fillMaxSize()) {
                                content(dimens)
                            }
                        }
                    }
                    if (state.displayMessage.isNotBlank()) {
                        LaunchedEffect(state.displayMessage) {
                            delay(5_000)
                            onDismissMessage()
                        }
                        MessageBanner(text = state.displayMessage)
                    }
                }
            }
        }
        if (blanked) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }
    }
}

@Composable
private fun ActionBar(
    state: PrinterUiState,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onShortcut: () -> Unit,
    onEmergency: () -> Unit,
    onShutdown: () -> Unit,
    showPrinterSelect: Boolean,
    onPrinterSelect: () -> Unit,
    showShortcut: Boolean,
    dimens: KsDimens,
) {
    val iconSize = dimens.img * 1.05f
    Column(
        modifier = Modifier
            .width(dimens.actionBarWidth)
            .fillMaxHeight()
            .background(KsColors.bg)
            .padding(vertical = dimens.spacing),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ActionBarButton(
            icon = "back",
            enabled = canGoBack,
            iconSize = iconSize,
            onClick = onBack,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        ActionBarButton(
            icon = "main",
            enabled = canGoBack,
            iconSize = iconSize,
            onClick = onHome,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        if (showPrinterSelect) {
            ActionBarButton(
                icon = "shuffle",
                enabled = true,
                iconSize = iconSize,
                onClick = onPrinterSelect,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
        if (showShortcut) {
            ActionBarButton(
                icon = "custom-script",
                enabled = true,
                iconSize = iconSize,
                onClick = onShortcut,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
        if (state.isPrinting) {
            ActionBarButton(
                icon = "emergency",
                enabled = true,
                iconSize = iconSize,
                onClick = onEmergency,
                tint = Color(0xFFF14F4F),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            ActionBarButton(
                icon = "shutdown",
                enabled = true,
                iconSize = iconSize,
                onClick = onShutdown,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ActionBarButton(
    icon: String,
    enabled: Boolean,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = KsColors.text,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        KsButton(
            onClick = onClick,
            icon = icon,
            enabled = enabled,
            iconSize = iconSize,
            fill = false,
            modifier = Modifier.size(iconSize * 1.7f),
            contentPadding = 0.dp,
            backgroundColor = Color.Transparent,
            textColor = tint,
        )
    }
}

/**
 * Mirrors the messages the original KlipperScreen shows as popups and
 * therefore uses to wake the screen.
 */
private fun isWakeGcodeResponse(text: String): Boolean {
    val value = text.trim()
    if (value.isEmpty()) return false
    val lower = value.lowercase(Locale.US)
    if (lower.startsWith("echo: ")) return true
    if (value.startsWith("!!")) return true
    if ("unknown" in lower &&
        "testz" !in lower &&
        "measure_axes_noise" !in lower &&
        "accelerometer_query" !in lower
    ) {
        return true
    }
    return false
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun TitleBar(
    state: PrinterUiState,
    title: String,
    translateTitle: Boolean,
    dimens: KsDimens,
    use24h: Boolean,
    showPrinterName: Boolean,
) {
    val time by produceState(initialValue = currentTime(use24h)) {
        while (true) {
            value = currentTime(use24h)
            delay(1000)
        }
    }
    val battery = rememberBatteryState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.titleBarHeight)
            .padding(horizontal = dimens.font * 0.35f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.45f),
        ) {
            for (heater in titleHeaters(state)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KsIcon(
                        name = heater.icon,
                        size = dimens.font * 1.0f,
                        tint = KsColors.text,
                    )
                    Spacer(Modifier.width(dimens.font * 0.15f))
                    KsText(
                        text = heater.temperature.roundInt() + "°",
                        size = dimens.font * 0.95f,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = dimens.font * 0.4f),
            contentAlignment = Alignment.Center,
        ) {
            val localizedTitle = if (translateTitle) L10n.tr(title) else title
            val caption = when {
                !showPrinterName -> localizedTitle
                localizedTitle.isBlank() -> state.printerName
                else -> "${state.printerName} | $localizedTitle"
            }
            KsText(
                text = caption,
                size = dimens.font,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
        KsText(text = time, size = dimens.font)
        if (battery.first >= 0) {
            Spacer(Modifier.width(dimens.font * 0.6f))
            val icon = when {
                battery.second -> "battery-charging"
                battery.first > 75 -> "battery-100"
                battery.first > 50 -> "battery-75"
                battery.first > 25 -> "battery-50"
                battery.first > 10 -> "battery-25"
                else -> "battery-0"
            }
            KsIcon(name = icon, size = dimens.font * 1.3f)
            KsText(text = "${battery.first}%", size = dimens.font * 0.95f)
        }
    }
}

private fun titleHeaters(state: PrinterUiState): List<Heater> {
    val result = mutableListOf<Heater>()
    result += state.heaters.filter { it.kind == com.ackep.klipperphone.data.HeaterKind.EXTRUDER }
    state.heaters.firstOrNull { it.kind == com.ackep.klipperphone.data.HeaterKind.BED }?.let {
        result += it
    }
    for (heater in state.heaters) {
        if (result.size >= 3) break
        if (heater.kind != com.ackep.klipperphone.data.HeaterKind.EXTRUDER &&
            heater.kind != com.ackep.klipperphone.data.HeaterKind.BED
        ) {
            result += heater
        }
    }
    return result.take(3)
}

@Composable
private fun rememberBatteryState(): Pair<Int, Boolean> {
    val context = LocalContext.current
    var value by remember { mutableStateOf(-1 to false) }
    LaunchedEffect(Unit) {
        while (true) {
            try {
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (intent != null) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
                    value = percent to (plugged || status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL)
                }
            } catch (_: Exception) {
                // Battery info is optional
            }
            delay(30_000)
        }
    }
    return value
}

private fun currentTime(use24h: Boolean): String =
    SimpleDateFormat(if (use24h) "HH:mm" else "hh:mm a", Locale.getDefault()).format(Date())

@Composable
private fun MessageBanner(text: String) {
    val dimens = LocalKsDimens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = dimens.font * 0.6f),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(dimens.font * 0.4f))
                .background(KsColors.error)
                .padding(horizontal = dimens.font * 1.2f, vertical = dimens.font * 0.5f),
        ) {
            KsText(text, size = dimens.font, weight = FontWeight.Medium)
        }
    }
}


