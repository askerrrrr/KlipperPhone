package com.ackep.klipperphone

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ackep.klipperphone.data.AppConfig
import com.ackep.klipperphone.data.ConnectionStatus
import com.ackep.klipperphone.data.Heater
import com.ackep.klipperphone.data.MenuEntry
import com.ackep.klipperphone.data.TempPalettes
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.L10n
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsScaffold
import com.ackep.klipperphone.ui.screens.ConnectScreen
import com.ackep.klipperphone.ui.screens.ConsoleScreen
import com.ackep.klipperphone.ui.screens.BedMeshScreen
import com.ackep.klipperphone.ui.screens.BedLevelScreen
import com.ackep.klipperphone.ui.screens.ConfigScreen
import com.ackep.klipperphone.ui.screens.ConnectionStatusScreen
import com.ackep.klipperphone.ui.screens.CustomMenuScreen
import com.ackep.klipperphone.ui.screens.ExtrudeScreen
import com.ackep.klipperphone.ui.screens.FanScreen
import com.ackep.klipperphone.ui.screens.FilesScreen
import com.ackep.klipperphone.ui.screens.FineTuneScreen
import com.ackep.klipperphone.ui.screens.HomingScreen
import com.ackep.klipperphone.ui.screens.InputShaperScreen
import com.ackep.klipperphone.ui.screens.JobStatusScreen
import com.ackep.klipperphone.ui.screens.LedsScreen
import com.ackep.klipperphone.ui.screens.LimitsScreen
import com.ackep.klipperphone.ui.screens.MacrosScreen
import com.ackep.klipperphone.ui.screens.MainMenuScreen
import com.ackep.klipperphone.ui.screens.MoreScreen
import com.ackep.klipperphone.ui.screens.MoveScreen
import com.ackep.klipperphone.ui.screens.NotificationsScreen
import com.ackep.klipperphone.ui.screens.PinsScreen
import com.ackep.klipperphone.ui.screens.PlaceholderScreen
import com.ackep.klipperphone.ui.screens.PowerScreen
import com.ackep.klipperphone.ui.screens.PrinterSelectScreen
import com.ackep.klipperphone.ui.screens.SettingsScreen
import com.ackep.klipperphone.ui.screens.SplashScreen
import com.ackep.klipperphone.ui.screens.SystemScreen
import com.ackep.klipperphone.ui.screens.TemperatureScreen
import com.ackep.klipperphone.ui.screens.UpdateScreen
import com.ackep.klipperphone.ui.screens.ZCalibrateScreen
import com.ackep.klipperphone.ui.screens.defaultPreheatPresets

private val screenTitles = mapOf(
    "main" to "",
    "move" to "Move",
    "temperature" to "Temperature",
    "extrude" to "Extrude",
    "more" to "More",
    "files" to "Print",
    "job_status" to "Print Status",
    "macros" to "Macros",
    "console" to "Console",
    "fan" to "Fan",
    "power" to "Shutdown",
    "system" to "System",
    "settings" to "Settings",
    "notifications" to "Notifications",
    "fine_tune" to "Fine Tuning",
    "homing" to "Homing",
    "limits" to "Limits",
    "bedmesh" to "Bed Mesh",
    "bedlevel" to "Bed Level",
    "zcalibrate" to "Z Calibrate",
    "led" to "Leds",
    "pins" to "Pins",
    "input_shaper" to "Input Shaper",
    "updater" to "Update",
    "config" to "Configuration",
    "printers" to "Printers",
)

private fun panelRoute(panel: String): String? = when (panel.trim().lowercase()) {
    "move" -> "move"
    "temperature" -> "temperature"
    "extrude" -> "extrude"
    "fan" -> "fan"
    "gcode_macros", "macros" -> "macros"
    "console" -> "console"
    "bed_mesh", "bedmesh" -> "bedmesh"
    "bed_level", "bedlevel" -> "bedlevel"
    "zcalibrate", "z_calibrate" -> "zcalibrate"
    "limits" -> "limits"
    "fine_tune" -> "fine_tune"
    "system" -> "system"
    "settings" -> "settings"
    "notifications" -> "notifications"
    "gcodes", "files", "print" -> "files"
    "job_status" -> "job_status"
    "power" -> "power"
    "menu" -> "more"
    "printer_select", "printers" -> "printers"
    "led", "leds" -> "led"
    "pins" -> "pins"
    "input_shaper" -> "input_shaper"
    "updater" -> "updater"
    "network", "camera", "spoolman" -> "placeholder"
    else -> null
}

@Composable
fun KlipperPhoneApp(vm: AppViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stack by vm.stack.collectAsStateWithLifecycle()
    val keypadHeater by vm.keypadHeater.collectAsStateWithLifecycle()
    val hiddenGraphHeaters by vm.hiddenGraphHeaters.collectAsStateWithLifecycle()
    val filesListMode by vm.filesListMode.collectAsStateWithLifecycle()
    val filesSort by vm.filesSort.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SideEffect {
        KsColors.apply(config.theme)
        TempPalettes.applyTheme(config.theme)
        L10n.apply(context, config.language)
    }
    val screen = stack.last()
    val navigationBlocked = screen.id == "job_status" && state.isPrinting
    var emergencyConfirm by remember { mutableStateOf(false) }
    var pendingMenuEntry by remember { mutableStateOf<MenuEntry?>(null) }
    var pendingPid by remember { mutableStateOf<Pair<Heater, Int>?>(null) }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    if (screen.id == "connect") {
        ConnectScreen(
            initial = vm.currentSettings,
            onConnect = { vm.connect(it) },
            fontScale = config.fontScale,
            onBack = if (stack.size > 1) ({ vm.back() }) else null,
        )
        return
    }

    BackHandler(enabled = stack.size > 1 || keypadHeater != null || navigationBlocked) {
        if (!navigationBlocked) vm.back()
    }

    var lastPrintHost by remember { mutableStateOf("") }
    var lastNotifiedPrint by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(
        state.connection,
        state.host,
        state.printerName,
        state.printState,
        state.printFilename,
    ) {
        val printing = state.connected && state.isPrinting
        val key = "${state.host}|${state.printerName}|${state.printFilename}"
        val hostChanged = state.host != lastPrintHost
        if (printing && (lastNotifiedPrint != key || hostChanged)) {
            if (screen.id != "job_status") {
                vm.showPrintStatus()
            }
            lastNotifiedPrint = key
        } else if (!printing &&
            state.printState in setOf("standby", "complete", "cancelled", "error")
        ) {
            lastNotifiedPrint = null
        }
        lastPrintHost = state.host
    }

    fun navigate(id: String) {
        vm.navigate(id, screenTitles[id].orEmpty())
    }

    // KlipperScreen's auto_open_extrude option: when a print is paused, open
    // the Extrude panel automatically (once per pause).
    var wasPaused by remember { mutableStateOf(false) }
    LaunchedEffect(state.printState, config.autoOpenExtrude) {
        val paused = state.printState == "paused"
        if (paused && !wasPaused && config.autoOpenExtrude && screen.id != "extrude") {
            navigate("extrude")
        }
        wasPaused = paused
    }

    fun executeMenuEntry(entry: MenuEntry) {
        if (!entry.panel.isNullOrBlank()) {
            if (entry.panel.equals("menu", ignoreCase = true) && config.hasChildren(entry)) {
                vm.navigate("custom_menu", entry.name, entry.path)
                return
            }
            if (entry.panel.equals("network", ignoreCase = true)) {
                openWifiSettings(context)
                return
            }
            val route = panelRoute(entry.panel)
            if (route == "placeholder") {
                vm.navigate("placeholder", entry.name)
            } else if (route != null) {
                navigate(route)
            } else {
                vm.navigate("placeholder", entry.name)
            }
            return
        }
        if (!entry.method.isNullOrBlank()) {
            vm.runMenuEntry(entry)
            return
        }
        if (config.hasChildren(entry)) {
            vm.navigate("custom_menu", entry.name, entry.path)
        }
    }

    fun requestMenuEntry(entry: MenuEntry) {
        if (!entry.method.isNullOrBlank() && !entry.confirm.isNullOrBlank()) {
            pendingMenuEntry = entry
        } else {
            executeMenuEntry(entry)
        }
    }

    KsScaffold(
        state = state,
        title = screenTitles[screen.id] ?: screen.title,
        canGoBack = (stack.size > 1 || keypadHeater != null) && !navigationBlocked,
        onBack = {
            // Let panel-local BackHandlers (e.g. the LED selector) run first.
            if (backDispatcher?.hasEnabledCallbacks() == true) {
                backDispatcher.onBackPressed()
            } else {
                vm.back()
            }
        },
        onHome = vm::home,
        onShortcut = { navigate("macros") },
        onEmergency = {
            if (config.confirmEstop) emergencyConfirm = true
            else vm.repository.emergencyStop()
        },
        onShutdown = { navigate("power") },
        onDismissMessage = vm::clearMessage,
        fontScale = config.fontScale,
        use24h = config.use24h,
        showPrinterName = screen.id != "printers",
        showPrinterSelect = config.printers.size > 1,
        onPrinterSelect = { navigate("printers") },
        showShortcut = config.macroShortcutOnSidebar,
        screenBlankSeconds = config.screenPowerOffSeconds,
        screenBlankPrintingSeconds = config.screenPowerOffPrintingSeconds,
        translateTitle = screen.id != "custom_menu",
    ) {
        val showConnectionStatus =
            screen.id !in setOf("printers", "config", "settings") &&
                (state.connection == ConnectionStatus.CONNECTING ||
                    state.connection == ConnectionStatus.ERROR)
        val showSplash = state.connected &&
            state.klippyState != "ready" &&
            screen.id !in setOf("settings", "config", "printers")
        if (showConnectionStatus) {
            ConnectionStatusScreen(
                state = state,
                onRetry = vm::reconnect,
                onSettings = { navigate("settings") },
            )
        } else if (showSplash) {
            SplashScreen(
                state = state,
                onRestartKlipper = vm.repository::restartKlipper,
                onFirmwareRestart = vm.repository::firmwareRestart,
                onRebootHost = vm.repository::rebootHost,
                onShutdownHost = vm.repository::shutdownHost,
                onSettings = { navigate("settings") },
                onRetry = vm::reconnect,
            )
        } else when (screen.id) {
            "main" -> MainMenuScreen(
                state = state,
                keypadHeaterId = keypadHeater,
                onNavigate = ::navigate,
                onOpenKeypad = vm::openKeypad,
                onCloseKeypad = vm::closeKeypad,
                onSetTarget = { heater, value -> vm.repository.setTarget(heater, value) },
                onPidCalibrate = { heater, value -> pendingPid = heater to value },
                hiddenHeaterIds = hiddenGraphHeaters,
                onToggleHeaterGraph = vm::toggleGraphHeater,
                config = config,
                onCustomEntry = ::requestMenuEntry,
            )
            "move" -> MoveScreen(
                state = state,
                onMove = { axis, direction, distance ->
                    vm.repository.move(axis, direction, distance)
                },
                onNavigate = ::navigate,
                onDisableMotors = vm.repository::disableMotors,
            )
            "homing" -> HomingScreen(
                homedAxes = state.homedAxes,
                onHome = { axis ->
                    vm.repository.sendScript(if (axis == null) "G28" else "G28 $axis")
                },
            )
            "extrude" -> ExtrudeScreen(
                state = state,
                onNavigate = ::navigate,
                onExtrude = { distance, speed -> vm.repository.extrude(distance, speed) },
                onLoad = { speed ->
                    vm.repository.runMacro("LOAD_FILAMENT SPEED=${(speed * 60).toInt()}")
                },
                onUnload = { speed ->
                    vm.repository.runMacro("UNLOAD_FILAMENT SPEED=${(speed * 60).toInt()}")
                },
                onSelectTool = vm.repository::sendScript,
            )
            "temperature" -> TemperatureScreen(
                state = state,
                selectedHeaterId = screen.arg,
                keypadHeaterId = keypadHeater,
                onOpenKeypad = vm::openKeypad,
                onCloseKeypad = vm::closeKeypad,
                onSetTarget = { heater, value -> vm.repository.setTarget(heater, value) },
                onPidCalibrate = { heater, value -> pendingPid = heater to value },
                onCooldown = vm.repository::cooldown,
                onPreheat = { _, bed, extruder ->
                    state.heaters.firstOrNull { it.kind == com.ackep.klipperphone.data.HeaterKind.BED }
                        ?.let { vm.repository.setTarget(it, bed) }
                    state.heaters.firstOrNull { it.kind == com.ackep.klipperphone.data.HeaterKind.EXTRUDER }
                        ?.let { vm.repository.setTarget(it, extruder) }
                },
                presets = config.preheat.ifEmpty { defaultPreheatPresets },
            )
            "job_status" -> JobStatusScreen(
                state = state,
                onNavigate = ::navigate,
                onOpenHeater = { heaterId ->
                    vm.navigate("temperature", screenTitles["temperature"].orEmpty(), heaterId)
                },
                onPauseResume = {
                    if (state.isPaused) vm.repository.resumePrint() else vm.repository.pausePrint()
                },
                onCancel = vm.repository::cancelPrint,
                onRestart = {
                    state.printFilename
                        .takeIf { it.isNotBlank() }
                        ?.let(vm.repository::startPrint)
                },
                onMainMenu = vm::mainMenu,
                use24h = config.use24h,
            )
            "files" -> FilesScreen(
                state = state,
                onRefresh = vm::requestFiles,
                onStartPrint = { filename ->
                    vm.repository.startPrint(filename)
                },
                onDeleteFile = vm.repository::deleteFile,
                onRenameFile = vm.repository::renameFile,
                listMode = filesListMode,
                onToggleMode = vm::toggleFilesListMode,
                sort = filesSort,
                onSort = vm::setFilesSort,
                onEnsureMetadata = vm.repository::ensureMetadata,
            )
            "more" -> MoreScreen(
                state = state,
                onNavigate = { id, title ->
                    when {
                        id == "network" -> openWifiSettings(context)
                        id in screenTitles || id == "files" -> navigate(id)
                        else -> vm.navigate("placeholder", title)
                    }
                },
                onSaveConfig = vm.repository::saveConfig,
                appConfig = config,
                onCustomEntry = ::requestMenuEntry,
                onApplyZOffset = { command ->
                    vm.repository.sendScript("$command\nSAVE_CONFIG")
                },
            )
            "macros" -> MacrosScreen(
                state = state,
                onRunMacro = vm.repository::runMacro,
            )
            "console" -> ConsoleScreen(
                state = state,
                onSend = vm.repository::sendConsoleCommand,
            )
            "fan" -> FanScreen(
                state = state,
                onSetFan = vm.repository::setFan,
            )
            "led" -> LedsScreen(
                state = state,
                onSetLed = vm.repository::setLed,
            )
            "pins" -> PinsScreen(
                state = state,
                onSetPin = vm.repository::setPin,
            )
            "input_shaper" -> InputShaperScreen(
                state = state,
                onSetInputShaper = vm.repository::setInputShaper,
                onScript = vm.repository::sendScript,
                onRequestSaveConfig = vm.repository::requestSaveConfig,
            )
            "updater" -> UpdateScreen(
                state = state,
                onLoad = vm.repository::requestUpdateStatus,
                onRefresh = vm.repository::refreshUpdates,
                onFullUpdate = { vm.repository.updateProgram("full") },
                onUpdate = vm.repository::updateProgram,
                onRestart = vm.repository::restartService,
                onRecover = vm.repository::recoverUpdate,
                onDismissProgress = vm.repository::dismissUpdateProgress,
            )
            "power" -> PowerScreen(
                state = state,
                onRestartKlipper = vm.repository::restartKlipper,
                onFirmwareRestart = vm.repository::firmwareRestart,
                onRebootHost = vm.repository::rebootHost,
                onShutdownHost = vm.repository::shutdownHost,
            )
            "system" -> SystemScreen(
                state = state,
                onRestartKlipper = vm.repository::restartKlipper,
                onFirmwareRestart = vm.repository::firmwareRestart,
            )
            "settings" -> SettingsScreen(
                state = state,
                config = config,
                onUpdateMain = vm::updateMain,
                demo = vm.currentSettings.demo,
                onEditConnection = { vm.navigate("connect") },
                onToggleDemo = {
                    val settings = vm.repository.currentSettings
                    if (settings.demo) {
                        if (settings.host.isBlank()) {
                            vm.repository.saveSettings(settings.copy(demo = false))
                            vm.navigate("connect")
                        } else {
                            vm.connect(settings.copy(demo = false))
                        }
                    } else {
                        vm.connect(settings.copy(demo = true))
                    }
                },
                onCloseApp = {
                    (context as? android.app.Activity)?.finishAndRemoveTask()
                },
                onOpenConfig = { navigate("config") },
            )
            "notifications" -> NotificationsScreen(state)
            "fine_tune" -> FineTuneScreen(
                state = state,
                onSpeedFactor = vm.repository::setSpeedFactor,
                onFlowFactor = vm.repository::setFlowFactor,
                onZAdjust = vm.repository::adjustZOffset,
                onZReset = vm.repository::resetZOffset,
            )
            "limits" -> LimitsScreen(
                state = state,
                onSetLimit = vm.repository::setVelocityLimit,
            )
            "bedmesh" -> BedMeshScreen(
                state = state,
                onScript = vm.repository::sendScript,
            )
            "bedlevel" -> BedLevelScreen(
                state = state,
                onScript = vm.repository::sendScript,
            )
            "zcalibrate" -> ZCalibrateScreen(
                state = state,
                onScript = vm.repository::sendScript,
            )
            "config" -> ConfigScreen(
                configPath = vm.configPath,
                onGetText = vm::configText,
                onGetEditUri = vm::configEditUri,
                onReload = vm::reloadConfig,
                onReset = vm::resetConfig,
                onImport = vm::importConfig,
            )
            "printers" -> PrinterSelectScreen(
                printers = config.printers,
                activeName = vm.activePrinterName,
                onSelect = vm::connectToPrinter,
            )
            "custom_menu" -> CustomMenuScreen(
                config = config,
                path = screen.arg.orEmpty(),
                onEntry = ::requestMenuEntry,
            )
            else -> PlaceholderScreen(screen.title.ifBlank { "Panel" })
        }
    }

    if (emergencyConfirm) {
        ConfirmDialog(
            message = "Emergency stop the printer?",
            confirmLabel = "EMERGENCY STOP",
            onConfirm = vm.repository::emergencyStop,
            onDismiss = { emergencyConfirm = false },
            danger = true,
        )
    }

    pendingMenuEntry?.let { entry ->
        ConfirmDialog(
            message = entry.confirm ?: entry.name,
            confirmLabel = entry.name,
            onConfirm = {
                vm.runMenuEntry(entry)
                pendingMenuEntry = null
            },
            onDismiss = { pendingMenuEntry = null },
        )
    }

    pendingPid?.let { (heater, value) ->
        ConfirmDialog(
            message = "Initiate a PID calibration for:\n" +
                "${heater.name} @ $value °C\n\n" +
                "It may take more than 5 minutes depending on the heater power.",
            confirmLabel = "Accept",
            onConfirm = {
                vm.repository.sendScript(
                    "PID_CALIBRATE HEATER=${heaterGcode(heater)} TARGET=$value"
                )
                vm.closeKeypad()
            },
            onDismiss = { pendingPid = null },
        )
    }

    if (state.saveConfigPrompt) {
        ConfirmDialog(
            message = "Save configuration?\n\nKlipper will reboot",
            confirmLabel = "Save",
            onConfirm = vm.repository::saveConfig,
            onDismiss = vm.repository::dismissSaveConfig,
        )
    }
}

/** Opens the Android Wi-Fi settings screen, with fallbacks for older devices. */
private fun openWifiSettings(context: Context) {
    val intents = listOf(
        Intent(Settings.ACTION_WIFI_SETTINGS),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in intents) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
    Toast.makeText(context, "Unable to open Wi-Fi settings", Toast.LENGTH_SHORT).show()
}

private fun heaterGcode(heater: Heater): String = when {
    heater.id.startsWith("extruder") -> heater.id
    heater.id == "heater_bed" -> "heater_bed"
    else -> heater.id.substringAfter(' ')
}
