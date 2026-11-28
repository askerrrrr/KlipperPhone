package com.ackep.klipperphone.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.max

/** LED section types supported by KlipperScreen. */
val LED_PREFIXES = listOf("dotstar", "led", "neopixel", "pca9533", "pca9632")

class PrinterRepository(context: Context) {
    private val settingsStore = SettingsStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = kotlinx.coroutines.flow.MutableStateFlow(PrinterUiState())
    val state: kotlinx.coroutines.flow.StateFlow<PrinterUiState> = _state

    private val lock = Any()
    private var settings = settingsStore.settings
    private var client: MoonrakerClient? = null
    private var demo: DemoPrinter? = null
    private var demoJob: Job? = null
    private var generation = 0
    private var reconnectJob: Job? = null
    private var manualClose = false
    private var connectAttempt = 0

    private val objects = java.util.concurrent.ConcurrentHashMap<String, JsonObject>()
    private val objectList = LinkedHashSet<String>()
    private data class PendingCall(val method: String, val filename: String? = null)
    private data class FileMeta(
        val printTime: Double? = null,
        val thumbnailUrl: String? = null,
        val weight: Double? = null,
        val objectHeight: Double? = null,
        val filamentTotal: Double? = null,
        val filamentType: String? = null,
        val filamentName: String? = null,
        val nozzleDiameter: Double? = null,
        val layerHeight: Double? = null,
        val firstLayerExtrTemp: Double? = null,
        val firstLayerBedTemp: Double? = null,
        val slicer: String? = null,
        val slicerVersion: String? = null,
    )

    private val pending = HashMap<Int, PendingCall>()
    private val fileMetadata = HashMap<String, FileMeta>()
    private val requestedMetadata = HashSet<String>()
    private val histories = HashMap<String, ArrayDeque<Float>>()
    private val targetHistories = HashMap<String, ArrayDeque<Float>>()
    private val historyTimes = HashMap<String, Long>()
    private val console = ArrayDeque<ConsoleLine>()
    private var files = emptyList<GcodeFile>()
    private var serverInfo: JsonObject? = null
    private var printerInfo: JsonObject? = null
    private var config: JsonObject? = null
    private var estimatedTime: Double? = null
    private var filamentWeightTotal: Double? = null
    private var objectHeight: Double? = null
    private var filamentTotal: Double? = null
    private var thumbnailUrl: String? = null
    private var metadataFilename: String = ""
    private var klippyStateOverride: String? = null
    private var saveConfigRequested = false
    private var lastGcodeResponse = ""
    private var availableCommands: Set<String> = emptySet()
    private var availableServices: Set<String> = emptySet()
    private var updateStatus = UpdateStatus()
    private var updateProgress = UpdateProgress()
    private var powerDevices: List<String> = emptyList()
    private var cameras: List<String> = emptyList()

    private val tempPaletteUse = HashMap<HeaterKind, Int>()

    init {
        _state.value = PrinterUiState(host = settings.display)
    }

    fun connect(newSettings: PrinterSettings) {
        settings = newSettings
        settingsStore.settings = newSettings
        manualClose = false
        synchronized(lock) {
            objects.clear()
            objectList.clear()
            pending.clear()
            fileMetadata.clear()
            requestedMetadata.clear()
            histories.clear()
            targetHistories.clear()
            console.clear()
            files = emptyList()
            serverInfo = null
            printerInfo = null
            config = null
            tempPaletteUse.clear()
            estimatedTime = null
            filamentWeightTotal = null
            objectHeight = null
            filamentTotal = null
            thumbnailUrl = null
            metadataFilename = ""
            klippyStateOverride = null
            saveConfigRequested = false
            lastGcodeResponse = ""
            availableCommands = emptySet()
            availableServices = emptySet()
            updateStatus = UpdateStatus()
            updateProgress = UpdateProgress()
            powerDevices = emptyList()
            cameras = emptyList()
        }
        demoJob?.cancel()
        demoJob = null
        generation++
        client?.close()
        client = null
        demo = null
        reconnectJob?.cancel()
        reconnectJob = null
        connectAttempt = 0

        if (newSettings.demo) {
            startDemo()
            return
        }

        if (newSettings.host.isBlank()) {
            _state.value = PrinterUiState(
                connection = ConnectionStatus.DISCONNECTED,
                host = newSettings.display,
            )
            return
        }

        _state.value = PrinterUiState(
            connection = ConnectionStatus.CONNECTING,
            host = newSettings.display,
            printerName = newSettings.host,
        )
        openSocket(generation)
    }

    private fun openSocket(gen: Int) {
        connectAttempt += 1
        _state.value = _state.value.copy(
            connection = ConnectionStatus.CONNECTING,
            connectionError = "",
            connectionAttempt = connectAttempt,
            connectionAttempts = MAX_CONNECTION_ATTEMPTS,
        )
        val baseUrl = settings.baseUrl
        val socket = MoonrakerClient(baseUrl, settings.apiKey, object : MoonrakerClient.Listener {
            override fun onOpen() {
                if (gen != generation) return
                connectAttempt = 0
                _state.value = _state.value.copy(
                    connection = ConnectionStatus.CONNECTED,
                    connectionError = "",
                )
                if (settings.apiKey.isNotBlank()) {
                    callTracked(
                        gen,
                        "server.connection.identify",
                        buildJsonObject {
                            put("client_name", "KlipperPhone")
                            put("version", "0.1.0")
                            put("type", "display")
                            put("url", "https://github.com/KlipperScreen/KlipperScreen")
                            put("api_key", settings.apiKey)
                        },
                    )
                }
                callTracked(gen, "server.info")
                callTracked(gen, "printer.info")
                callTracked(gen, "printer.objects.list")
                callTracked(gen, "printer.gcode.help")
                callTracked(gen, "machine.system_info")
                callTracked(gen, "machine.device_power.devices")
                callTracked(gen, "server.webcams.list")
            }

            override fun onClosed(code: Int, reason: String) {
                if (gen != generation) return
                handleDisconnect(reason.ifBlank { "Connection closed" })
            }

            override fun onFailure(error: String) {
                if (gen != generation) return
                handleDisconnect(error)
            }

            override fun onResult(id: Int, result: JsonElement) {
                if (gen != generation) return
                val call = synchronized(lock) { pending.remove(id) } ?: return
                handleResult(call.method, result, call.filename)
            }

            override fun onNotification(method: String, params: JsonArray) {
                if (gen != generation) return
                handleNotification(method, params)
            }

            override fun onRpcError(id: Int, message: String) {
                if (gen != generation) return
                val call = synchronized(lock) { pending.remove(id) }
                // Files without slicer metadata simply have no thumbnail; do not spam the UI.
                if (call?.method == "server.files.metadata") return
                if (call?.method?.startsWith("machine.update.") == true) {
                    updateStatus = updateStatus.copy(loading = false, error = message)
                    updateProgress = updateProgress.copy(active = false, error = true, message = message)
                    emitRealState()
                }
                addConsole(message)
                _state.value = _state.value.copy(displayMessage = message)
            }
        })
        client = socket
        socket.connect()
    }

    private fun callTracked(
        gen: Int,
        method: String,
        params: JsonObject? = null,
        filename: String? = null,
    ) {
        val socket = client ?: return
        val id = socket.call(method, params)
        synchronized(lock) { pending[id] = PendingCall(method, filename) }
    }

    private fun handleDisconnect(reason: String) {
        if (manualClose || settings.demo) {
            _state.value = _state.value.copy(
                connection = ConnectionStatus.ERROR,
                connectionError = reason,
            )
            return
        }
        reconnectJob?.cancel()
        if (connectAttempt >= MAX_CONNECTION_ATTEMPTS) {
            _state.value = _state.value.copy(
                connection = ConnectionStatus.ERROR,
                connectionError = reason,
                connectionAttempt = connectAttempt,
                connectionAttempts = MAX_CONNECTION_ATTEMPTS,
            )
            return
        }
        _state.value = _state.value.copy(
            connection = ConnectionStatus.CONNECTING,
            connectionError = "",
            connectionAttempt = connectAttempt,
            connectionAttempts = MAX_CONNECTION_ATTEMPTS,
        )
        val gen = generation
        reconnectJob = scope.launch {
            delay(RETRY_DELAY_MS)
            if (gen == generation && !manualClose) {
                openSocket(gen)
            }
        }
    }

    private fun startDemo() {
        val d = DemoPrinter()
        demo = d
        val gen = generation
        _state.value = d.snapshot().copy(host = "demo", connection = ConnectionStatus.CONNECTED)
        demoJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive && gen == generation) {
                delay(500)
                d.tick()
                emitDemo()
            }
        }
    }

    private fun emitDemo() {
        val d = demo ?: return
        val message = _state.value.displayMessage
        val current = _state.value
        _state.value = d.snapshot().copy(
            host = "demo",
            displayMessage = message,
            saveConfigPrompt = saveConfigRequested,
            availableServices = current.availableServices.ifEmpty {
                setOf("klipper", "moonraker")
            },
            updateStatus = updateStatus,
            updateProgress = updateProgress,
        )
    }

    private fun handleResult(method: String, result: JsonElement, filename: String? = null) {
        when (method) {
            "server.info" -> {
                serverInfo = result.asObj()
                emitRealState()
            }
            "printer.info" -> {
                printerInfo = result.asObj()
                emitRealState()
            }
            "printer.objects.list" -> {
                val list = result.asObj()?.arr("objects")?.mapNotNull {
                    (it as? JsonPrimitive)?.content
                } ?: emptyList()
                synchronized(lock) {
                    objectList.clear()
                    objectList.addAll(list)
                }
                subscribeObjects()
                emitRealState()
            }
            "printer.objects.subscribe" -> {
                val status = result.asObj()?.obj("status")
                if (status != null) {
                    synchronized(lock) {
                        for ((name, value) in status) {
                            if (value is JsonObject) objects[name] = value
                        }
                    }
                    emitRealState()
                }
            }
            "server.files.list" -> {
                val arr = result as? JsonArray
                if (arr != null) {
                    files = arr.mapNotNull { parseFile(it) }
                    emitRealState()
                    files.take(40).forEach { requestFileMetadata(it.path) }
                }
            }
            "printer.objects.query" -> {
                val status = result.asObj()?.obj("status")
                if (status != null) {
                    synchronized(lock) {
                        for ((name, value) in status) {
                            if (value is JsonObject) objects[name] = value
                        }
                    }
                    emitRealState()
                }
            }
            "server.files.metadata" -> {
                val obj = result.asObj()
                if (obj != null) {
                    val file = filename ?: metadataFilename
                    val thumbs = obj.arr("thumbnails")
                    val best = thumbs?.mapNotNull { it.asObj() }
                        ?.maxByOrNull { it.intOr("width", 0) }
                    val url = best?.let {
                        buildThumbnailUrl(file, it.str("relative_path"))
                    }?.takeIf { it.isNotBlank() }
                    val meta = FileMeta(
                        printTime = obj.num("estimated_time"),
                        thumbnailUrl = url,
                        weight = obj.num("filament_weight_total"),
                        objectHeight = obj.num("object_height"),
                        filamentTotal = obj.num("filament_total"),
                        filamentType = obj.strOrNull("filament_type"),
                        filamentName = obj.strOrNull("filament_name"),
                        nozzleDiameter = obj.num("nozzle_diameter"),
                        layerHeight = obj.num("layer_height"),
                        firstLayerExtrTemp = obj.num("first_layer_extr_temp"),
                        firstLayerBedTemp = obj.num("first_layer_bed_temp"),
                        slicer = obj.strOrNull("slicer"),
                        slicerVersion = obj.strOrNull("slicer_version"),
                    )
                    if (file.isNotBlank()) {
                        synchronized(lock) { fileMetadata[file] = meta }
                    }
                    if (file == metadataFilename) {
                        estimatedTime = meta.printTime
                        filamentWeightTotal = meta.weight
                        objectHeight = meta.objectHeight
                        filamentTotal = meta.filamentTotal
                        thumbnailUrl = meta.thumbnailUrl
                    }
                    emitRealState()
                }
            }
            "printer.gcode.help" -> {
                val commands = result.asObj()?.keys?.toSet().orEmpty()
                if (commands.isNotEmpty()) availableCommands = commands
                emitRealState()
            }
            "machine.system_info" -> {
                val systemInfo = result.asObj()?.obj("system_info")
                availableServices = (
                    systemInfo?.arr("available_services")
                        ?: result.asObj()?.arr("available_services")
                    )?.mapNotNull {
                    (it as? JsonPrimitive)?.content
                }.orEmpty().toSet()
                if (updateStatus.loaded) {
                    updateStatus = updateStatus.copy(
                        programs = updateStatus.programs.map {
                            it.copy(canRestart = it.id in availableServices)
                        }
                    )
                }
                emitRealState()
            }
            "machine.update.status", "machine.update.refresh" -> {
                updateStatus = parseUpdateStatus(result.asObj(), availableServices)
                updateProgress = UpdateProgress()
                emitRealState()
            }
            "machine.device_power.devices" -> {
                powerDevices = result.asObj()?.arr("devices")?.mapNotNull {
                    it.asObj()?.strOrNull("device")
                }.orEmpty()
                emitRealState()
            }
            "server.webcams.list" -> {
                cameras = result.asObj()?.arr("webcams")?.mapNotNull {
                    it.asObj()?.strOrNull("name")
                }.orEmpty()
                emitRealState()
            }
        }
    }

    private fun handleNotification(method: String, params: JsonArray) {
        when (method) {
            "notify_status_update" -> {
                val update = params.getOrNull(0).asObj() ?: return
                synchronized(lock) {
                    for ((name, value) in update) {
                        if (value !is JsonObject) continue
                        val old = objects[name]
                        objects[name] = old?.mergeWith(value) ?: value
                    }
                }
                emitRealState()
            }
            "notify_klippy_ready" -> {
                klippyStateOverride = "ready"
                addConsole("Klipper is ready")
                callTracked(generation, "server.info")
                callTracked(generation, "printer.info")
                callTracked(generation, "printer.objects.list")
                emitRealState()
            }
            "notify_klippy_shutdown" -> {
                klippyStateOverride = "shutdown"
                addConsole("Klipper shutdown")
                emitRealState()
            }
            "notify_klippy_disconnected" -> {
                klippyStateOverride = "disconnected"
                addConsole("Klipper disconnected")
                emitRealState()
            }
            "notify_gcode_response" -> {
                val line = (params.getOrNull(0) as? JsonPrimitive)?.content ?: return
                if (line.isNotBlank()) {
                    addConsole(line)
                    lastGcodeResponse = line
                    _state.value = _state.value.copy(lastGcodeResponse = line)
                    // Klipper asks to save the config after PID calibration,
                    // bed mesh, z-offset apply and similar commands.
                    if (line.contains("SAVE_CONFIG") &&
                        _state.value.klippyState == "ready" &&
                        !saveConfigRequested
                    ) {
                        saveConfigRequested = true
                        emitRealState()
                    }
                }
            }
            "notify_update_response" -> {
                val obj = params.getOrNull(0).asObj() ?: return
                val application = obj.strOrNull("application")
                    ?: obj.obj("application")?.keys?.joinToString(", ").orEmpty()
                val message = obj.str("message")
                val complete = obj.boolOr("complete")
                val error = obj.boolOr("error") || message.contains("error", ignoreCase = true)
                updateProgress = UpdateProgress(
                    active = true,
                    application = application,
                    message = message,
                    complete = complete,
                    error = error,
                )
                if (message.isNotBlank()) addConsole(message)
                if (complete) {
                    updateStatus = updateStatus.copy(loading = false)
                    requestUpdateStatus()
                }
                emitRealState()
            }
            "notify_filelist_changed" -> requestFiles()
        }
    }

    private fun subscribeObjects() {
        val wanted = LinkedHashMap<String, JsonElement>()
        wanted["toolhead"] = JsonArray(
            listOf(
                "position",
                "homed_axes",
                "extruder",
                "max_velocity",
                "max_accel",
                "axis_minimum",
                "axis_maximum",
            ).map { JsonPrimitive(it) }
        )
        wanted["print_stats"] = JsonNull
        wanted["display_status"] = JsonNull
        wanted["virtual_sdcard"] = JsonNull
        wanted["gcode_move"] = JsonNull
        wanted["motion_report"] = JsonNull
        wanted["idle_timeout"] = JsonNull
        wanted["webhooks"] = JsonArray(
            listOf("state", "state_message").map { JsonPrimitive(it) }
        )
        wanted["configfile"] = JsonArray(listOf("config").map { JsonPrimitive(it) })
        if ("bed_mesh" in synchronized(lock) { objectList }) {
            wanted["bed_mesh"] = JsonNull
        }
        if ("screws_tilt_adjust" in synchronized(lock) { objectList }) {
            wanted["screws_tilt_adjust"] = JsonNull
        }

        val list = synchronized(lock) { objectList.toList() }
        for (name in list) {
            if (isInteresting(name)) wanted[name] = JsonNull
        }
        callTracked(
            generation,
            "printer.objects.subscribe",
            buildJsonObject { put("objects", JsonObject(wanted)) },
        )
    }

    private fun isInteresting(name: String): Boolean {
        if (name == "fan" || name == "heater_bed") return true
        if (Regex("^extruder\\d*$").matches(name)) return true
        if (LED_PREFIXES.any { name.startsWith("$it ") }) return true
        return name.startsWith("gcode_macro ") ||
            name.startsWith("heater_generic ") ||
            name.startsWith("temperature_fan ") ||
            name.startsWith("temperature_sensor ") ||
            name.startsWith("fan_generic ") ||
            name.startsWith("output_pin ") ||
            name.startsWith("pwm_tool ") ||
            name.startsWith("filament_switch_sensor ") ||
            name.startsWith("filament_motion_sensor ")
    }

    private fun emitRealState() {
        val state = buildState()
        _state.value = state
    }

    private fun buildState(): PrinterUiState {
        maybeRequestMetadata()
        val cfg = config ?: synchronized(lock) {
            objects["configfile"]?.obj("config")
        }.also { config = it }

        val toolhead = objects["toolhead"]
        val printStats = objects["print_stats"]
        val display = objects["display_status"]
        val virtualSd = objects["virtual_sdcard"]
        val move = objects["gcode_move"]

        val webhooks = objects["webhooks"]
        val override = klippyStateOverride
        val klippyState = when {
            override == "shutdown" || override == "disconnected" -> override
            webhooks?.str("state")?.isNotBlank() == true -> webhooks.str("state")
            !override.isNullOrEmpty() -> override
            else -> serverInfo?.str("klippy_state")
                ?: printerInfo?.str("state")
                ?: "startup"
        }
        val stateMessage = (
            webhooks?.str("state_message")?.takeIf { it.isNotBlank() }
                ?: printerInfo?.str("state_message").orEmpty()
            ).let { message ->
                if (klippyState != "ready" &&
                    message.equals("Printer is ready", ignoreCase = true)
                ) "" else message
            }
        val printerName = printerInfo?.str("hostname")?.ifBlank { null }
            ?: settings.host.ifBlank { "Printer" }

        val heaters = buildHeaters(cfg)
        val fans = buildFans()
        val macros = buildMacros(cfg)
        val progress = display?.num("progress") ?: virtualSd?.num("progress") ?: 0.0
        val position = toolhead?.arr("position").doubles().let {
            if (it.size >= 4) it else listOf(0.0, 0.0, 0.0, 0.0)
        }
        val info = printStats?.obj("info")
        val motion = objects["motion_report"]
        val extruderKey = toolhead?.str("extruder").orEmpty().ifBlank { "extruder" }
        val filamentDiameter = cfg?.obj(extruderKey)?.num("filament_diameter") ?: 1.75
        val filamentArea = PI * (filamentDiameter / 2.0) * (filamentDiameter / 2.0)
        val speedFactor = move?.num("speed_factor") ?: 1.0
        val requestedSpeed = (move?.num("speed") ?: 0.0) / 60.0 * speedFactor
        val liveSpeed = motion?.num("live_velocity") ?: 0.0
        val flowrate = (motion?.num("live_extruder_velocity") ?: 0.0) * filamentArea
        val pressureAdvance = objects[extruderKey]?.num("pressure_advance") ?: 0.0

        val warnings = mutableListOf<String>()
        serverInfo?.arr("warnings")?.forEach { w ->
            when (w) {
                is JsonPrimitive -> w.content
                is JsonObject -> w.str("message")
                else -> null
            }?.let { warnings += it }
        }
        serverInfo?.arr("failed_components")?.forEach {
            (it as? JsonPrimitive)?.content?.let { c -> warnings += "Failed component: $c" }
        }
        serverInfo?.arr("missing_klippy_requirements")?.forEach {
            (it as? JsonPrimitive)?.content?.let { c -> warnings += "Missing Klipper requirement: $c" }
        }
        if (stateMessage.isNotBlank() && !klippyState.equals("ready", true)) warnings += stateMessage

        return PrinterUiState(
            connection = _state.value.connection,
            connectionError = _state.value.connectionError,
            connectionAttempt = _state.value.connectionAttempt,
            connectionAttempts = _state.value.connectionAttempts,
            saveConfigPrompt = saveConfigRequested,
            lastGcodeResponse = lastGcodeResponse,
            availableCommands = availableCommands,
            availableServices = availableServices,
            updateStatus = updateStatus,
            updateProgress = updateProgress,
            host = settings.display,
            printerName = printerName,
            klippyState = klippyState,
            klippyMessage = stateMessage,
            printState = printStats?.str("state") ?: "standby",
            printFilename = printStats?.str("filename").orEmpty(),
            progress = progress.toFloat(),
            printDuration = printStats?.num("print_duration") ?: 0.0,
            totalDuration = printStats?.num("total_duration") ?: 0.0,
            filamentUsed = printStats?.num("filament_used") ?: 0.0,
            currentLayer = info?.int("current_layer"),
            totalLayers = info?.int("total_layer"),
            layerHeight = info?.num("layer_height"),
            printMessage = printStats?.str("message")
                .orEmpty()
                .ifBlank { display?.str("message").orEmpty() },
            position = position,
            homedAxes = toolhead?.str("homed_axes").orEmpty(),
            extruderName = extruderKey,
            speedFactor = speedFactor,
            extrudeFactor = move?.num("extrude_factor") ?: 1.0,
            zOffset = move?.arr("homing_origin")?.doubles()?.getOrNull(2) ?: 0.0,
            maxVelocity = toolhead?.num("max_velocity") ?: 300.0,
            maxZVelocity = cfg?.obj("printer")?.num("max_z_velocity") ?: 15.0,
            maxAccel = toolhead?.num("max_accel") ?: 3000.0,
            requestedSpeed = requestedSpeed,
            liveSpeed = liveSpeed,
            flowrate = flowrate,
            pressureAdvance = pressureAdvance,
            objectHeight = objectHeight,
            filamentTotal = filamentTotal,
            heaters = heaters,
            fans = fans,
            macros = macros,
            files = files.map { file ->
                val meta = synchronized(lock) { fileMetadata[file.path] }
                if (meta == null) file else file.copy(
                    printTime = file.printTime ?: meta.printTime,
                    thumbnailUrl = meta.thumbnailUrl ?: file.thumbnailUrl,
                    filamentWeight = file.filamentWeight ?: meta.weight,
                    filamentType = meta.filamentType ?: file.filamentType,
                    filamentName = meta.filamentName ?: file.filamentName,
                    nozzleDiameter = meta.nozzleDiameter ?: file.nozzleDiameter,
                    layerHeight = meta.layerHeight ?: file.layerHeight,
                    firstLayerExtrTemp = meta.firstLayerExtrTemp ?: file.firstLayerExtrTemp,
                    firstLayerBedTemp = meta.firstLayerBedTemp ?: file.firstLayerBedTemp,
                    slicer = meta.slicer ?: file.slicer,
                    slicerVersion = meta.slicerVersion ?: file.slicerVersion,
                )
            },
            console = synchronized(lock) { console.toList() },
            serverInfo = serverInfo,
            printerInfo = printerInfo,
            config = cfg,
            warnings = warnings,
            displayMessage = _state.value.displayMessage,
            objects = JsonObject(synchronized(lock) { LinkedHashMap(objects) }),
            estimatedTime = estimatedTime,
            filamentWeightTotal = filamentWeightTotal,
            thumbnailUrl = thumbnailUrl,
            apiKey = settings.apiKey,
            bedMesh = buildBedMesh(),
            bedLevel = buildBedLevel(),
            powerDevices = powerDevices,
            cameras = cameras,
        )
    }

    private fun buildBedMesh(): BedMesh? {
        val mesh = objects["bed_mesh"] ?: return null
        val matrix = mesh.arr("probed_matrix")
            ?.mapNotNull { row -> row.asArr()?.doubles()?.takeIf { it.isNotEmpty() } }
            .orEmpty()
        if (matrix.isEmpty()) return null
        val min = mesh.arr("mesh_min").doubles()
        val max = mesh.arr("mesh_max").doubles()
        val profiles = mesh.obj("profiles")?.keys?.sorted().orEmpty()
        return BedMesh(
            minX = min.getOrNull(0) ?: 0.0,
            minY = min.getOrNull(1) ?: 0.0,
            maxX = max.getOrNull(0) ?: 0.0,
            maxY = max.getOrNull(1) ?: 0.0,
            values = matrix,
            profile = mesh.str("profile_name"),
            profiles = profiles,
        )
    }

    private fun maybeRequestMetadata() {
        val name = objects["print_stats"]?.str("filename").orEmpty()
        if (name.isBlank() || name == metadataFilename) return
        metadataFilename = name
        estimatedTime = null
        filamentWeightTotal = null
        thumbnailUrl = null
        synchronized(lock) { requestedMetadata.add(name) }
        callTracked(
            generation,
            "server.files.metadata",
            buildJsonObject { put("filename", name) },
            name,
        )
    }

    /** Requests metadata for a file on demand (e.g. when its details are opened). */
    fun ensureMetadata(path: String) = requestFileMetadata(path)

    private fun requestFileMetadata(path: String) {
        if (settings.demo || path.isBlank()) return
        val isNew = synchronized(lock) { requestedMetadata.add(path) }
        if (!isNew) return
        callTracked(
            generation,
            "server.files.metadata",
            buildJsonObject { put("filename", path) },
            path,
        )
    }

    private fun buildThumbnailUrl(filename: String, relativePath: String): String {
        if (relativePath.isBlank()) return ""
        if (relativePath.startsWith("http://") || relativePath.startsWith("https://")) {
            return relativePath
        }
        val dir = filename.substringBeforeLast('/', "")
        val full = if (dir.isBlank()) relativePath else "$dir/$relativePath"
        val encoded = full.split('/').joinToString("/") {
            urlEncode(it).replace("+", "%20")
        }
        return settings.baseUrl.trimEnd('/') + "/server/files/gcodes/" + encoded
    }

    private fun buildBedLevel(): BedLevel? {
        val cfg = config ?: return null
        val tilt = cfg.obj("screws_tilt_adjust")
        val manual = cfg.obj("bed_screws")
        val mode = when {
            tilt != null -> "screws_tilt_adjust"
            manual != null -> "bed_screws"
            else -> return null
        }
        val section = tilt ?: manual!!
        var horizontalMoveZ = 5.0
        var probeHeight = 0.0
        var liftSpeed = 5.0
        var horizontalSpeed = 50.0
        val screws = mutableListOf<BedScrew>()

        for ((key, value) in section) {
            val text = (value as? JsonPrimitive)?.content ?: continue
            when (key) {
                "horizontal_move_z" -> horizontalMoveZ = text.toDoubleOrNull() ?: horizontalMoveZ
                "probe_height" -> probeHeight = text.toDoubleOrNull() ?: probeHeight
                "probe_speed" -> liftSpeed = text.toDoubleOrNull() ?: liftSpeed
                "speed" -> horizontalSpeed = text.toDoubleOrNull() ?: horizontalSpeed
                else -> {
                    if (!key.startsWith("screw")) continue
                    val match = Regex("""(-?[\d.]+)\s*,\s*(-?[\d.]+)""").find(text) ?: continue
                    val number = key.filter { it.isDigit() }
                    val displayName = section.strOrNull("screw${number}_name")
                        ?: if (number.isBlank()) key else "Screw $number"
                    screws += BedScrew(
                        name = key,
                        displayName = displayName,
                        x = match.groupValues[1].toDoubleOrNull() ?: 0.0,
                        y = match.groupValues[2].toDoubleOrNull() ?: 0.0,
                    )
                }
            }
        }
        if (screws.isEmpty()) return null

        val results = mutableMapOf<String, ScrewAdjust>()
        objects["screws_tilt_adjust"]?.obj("results")?.forEach { (name, value) ->
            val obj = value as? JsonObject ?: return@forEach
            results[name] = ScrewAdjust(
                z = obj.num("z") ?: 0.0,
                sign = obj.str("sign"),
                adjust = obj.str("adjust"),
                isBase = obj.boolOr("is_base"),
            )
        }

        val probe = cfg.obj("probe")
        return BedLevel(
            mode = mode,
            screws = screws.sortedWith(compareBy({ it.y }, { it.x })),
            results = results,
            probeXOffset = probe?.num("x_offset") ?: 0.0,
            probeYOffset = probe?.num("y_offset") ?: 0.0,
            horizontalMoveZ = horizontalMoveZ,
            probeHeight = probeHeight,
            liftSpeed = liftSpeed,
            horizontalSpeed = horizontalSpeed,
        )
    }

    private fun buildHeaters(cfg: JsonObject?): List<Heater> {
        val list = synchronized(lock) { objectList.toList() }
        val extruders = list.filter { Regex("^extruder\\d*$").matches(it) }
            .sortedBy { if (it == "extruder") 0 else it.drop(8).toIntOrNull() ?: 0 }
        val ids = mutableListOf<String>()
        ids += extruders
        if ("heater_bed" in list) ids += "heater_bed"
        ids += list.filter { it.startsWith("heater_generic ") }.sorted()
        ids += list.filter { it.startsWith("temperature_fan ") }.sorted()
        ids += list.filter { it.startsWith("temperature_sensor ") }.sorted()

        val paletteUse = HashMap<HeaterKind, Int>()
        val now = System.currentTimeMillis()
        val result = mutableListOf<Heater>()

        for (id in ids) {
            val obj = objects[id] ?: continue
            val temperature = obj.num("temperature") ?: continue
            val target = obj.num("target") ?: 0.0
            val kind = when {
                id.startsWith("extruder") -> HeaterKind.EXTRUDER
                id == "heater_bed" -> HeaterKind.BED
                id.startsWith("temperature_fan ") -> HeaterKind.FAN
                id.startsWith("heater_generic ") -> HeaterKind.GENERIC
                else -> HeaterKind.SENSOR
            }
            val paletteIndex = paletteUse.getOrDefault(kind, 0)
            paletteUse[kind] = paletteIndex + 1
            val canTarget = kind != HeaterKind.SENSOR
            val maxTemp = cfg?.obj(id)?.num("max_temp")?.toInt() ?: when (kind) {
                HeaterKind.EXTRUDER -> 300
                HeaterKind.BED -> 120
                else -> 100
            }
            val icon = when {
                kind == HeaterKind.EXTRUDER && extruders.size > 1 -> {
                    val n = if (id == "extruder") 0 else id.drop(8).toIntOrNull() ?: 0
                    "extruder-$n"
                }
                kind == HeaterKind.EXTRUDER -> "extruder"
                kind == HeaterKind.BED -> "bed"
                kind == HeaterKind.FAN -> "fan"
                kind == HeaterKind.GENERIC -> "heater"
                else -> "heat-up"
            }
            val name = when (kind) {
                HeaterKind.EXTRUDER -> if (extruders.size > 1) {
                    val n = if (id == "extruder") 0 else id.drop(8).toIntOrNull() ?: 0
                    "Extruder $n"
                } else "Extruder"
                HeaterKind.BED -> "Heater Bed"
                else -> prettify(id.substringAfter(' '))
            }

            val sampleHistory = synchronized(lock) {
                val h = histories.getOrPut(id) { ArrayDeque() }
                val th = targetHistories.getOrPut(id) { ArrayDeque() }
                val last = historyTimes[id] ?: 0L
                val targetChanged = th.lastOrNull()?.toFloat() != target.toFloat()
                if (targetChanged || now - last >= 3000) {
                    h.addLast(temperature.toFloat())
                    while (h.size > 180) h.removeFirst()
                    th.addLast(target.toFloat())
                    while (th.size > 180) th.removeFirst()
                    historyTimes[id] = now
                }
                h.toList() to th.toList()
            }

            result += Heater(
                id = id,
                kind = kind,
                name = name,
                temperature = temperature,
                target = target,
                power = obj.num("power") ?: 0.0,
                maxTemp = maxTemp,
                canTarget = canTarget,
                color = TempPalettes.forKind(kind, paletteIndex),
                history = sampleHistory.first,
                targetHistory = sampleHistory.second,
                icon = icon,
            )
        }
        return result
    }

    private fun buildFans(): List<FanDevice> {
        val list = synchronized(lock) { objectList.toList() }
        val ids = mutableListOf<String>()
        if ("fan" in list) ids += "fan"
        ids += list.filter { it.startsWith("fan_generic ") }.sorted()
        return ids.mapNotNull { id ->
            val obj = objects[id] ?: return@mapNotNull null
            val name = if (id == "fan") "Fan" else prettify(id.substringAfter(' '))
            FanDevice(id, name, obj.num("speed") ?: 0.0)
        }
    }

    private fun buildMacros(cfg: JsonObject?): List<Macro> {
        val list = synchronized(lock) { objectList.toList() }
        val configKeys = cfg?.keys.orEmpty()
        val names = (list + configKeys)
            .filter { it.startsWith("gcode_macro ") }
            .map { it.substringAfter(' ').trim() }
            .filter { it.isNotEmpty() }
            .filterNot { it.startsWith("_") }
            .distinct()
            .sorted()
        return names.map { name ->
            Macro(name, cfg?.obj("gcode_macro $name")?.str("description").orEmpty())
        }
    }

    fun requestFiles() {
        if (settings.demo) return
        val socket = client ?: return
        val id = socket.call("server.files.list", buildJsonObject { put("path", "gcodes") })
        synchronized(lock) { pending[id] = PendingCall("server.files.list") }
    }

    private fun parseFile(element: JsonElement): GcodeFile? {
        val obj = element.asObj() ?: return null
        val path = obj.strOrNull("path") ?: return null
        if (path.endsWith(".gcode") || path.endsWith(".gco") || path.endsWith(".g")) {
            return GcodeFile(
                path = path,
                size = obj.num("size")?.toLong() ?: 0L,
                modified = obj.num("modified") ?: 0.0,
            )
        }
        return null
    }

    fun setTarget(heater: Heater, target: Int) {
        val t = target.coerceIn(0, heater.maxTemp)
        val script = when (heater.kind) {
            HeaterKind.EXTRUDER -> {
                val tool = if (heater.id == "extruder") 0 else heater.id.drop(8).toIntOrNull() ?: 0
                "M104 T$tool S$t"
            }
            HeaterKind.BED -> "M140 S$t"
            HeaterKind.FAN -> "SET_TEMPERATURE_FAN_TARGET TEMPERATURE_FAN=\"${heater.id.substringAfter(' ')}\" TARGET=$t"
            HeaterKind.GENERIC -> "SET_HEATER_TEMPERATURE HEATER=\"${heater.id.substringAfter(' ')}\" TARGET=$t"
            HeaterKind.SENSOR -> return
        }
        sendScript(script)
    }

    fun cooldown() {
        if (settings.demo) {
            demo?.cooldown()
            return
        }
        val heaters = _state.value.heaters
        val extruders = heaters.filter { it.kind == HeaterKind.EXTRUDER }
        val generic = heaters.filter { it.kind == HeaterKind.GENERIC }
        val fans = heaters.filter { it.kind == HeaterKind.FAN }
        val lines = mutableListOf("M140 S0")
        extruders.forEach { lines += "M104 T${if (it.id == "extruder") 0 else it.id.drop(8)} S0" }
        generic.forEach { lines += "SET_HEATER_TEMPERATURE HEATER=\"${it.id.substringAfter(' ')}\" TARGET=0" }
        fans.forEach { lines += "SET_TEMPERATURE_FAN_TARGET TEMPERATURE_FAN=\"${it.id.substringAfter(' ')}\" TARGET=0" }
        sendScript(lines.joinToString("\n"))
    }

    fun move(axis: String, direction: String, distance: Double) {
        val state = state.value
        val speed = if (axis == "Z") state.maxZVelocity else max(state.maxVelocity, 1.0)
        val script = "G91\nG0 $axis$direction$distance F${(speed * 60).toInt()}\nG90"
        sendScript(script)
    }

    fun home() = sendScript("G28")

    fun disableMotors() = sendScript("M18")

    fun extrude(distance: Double, speed: Double, load: Boolean = false) {
        val extruderTemp = state.value.extruder?.temperature ?: 0.0
        if (extruderTemp < 170 && !load) {
            _state.value = _state.value.copy(
                displayMessage = "Extruder is too cold to extrude (min 170 °C)",
            )
            return
        }
        sendScript("M83\nG1 E$distance F${(speed * 60).toInt()}")
    }

    fun runMacro(name: String) = sendScript(name)

    fun sendConsoleCommand(text: String) {
        if (text.isBlank()) return
        addConsole(text, command = true)
        sendScript(text)
    }

    fun callMethod(method: String, params: JsonObject? = null) {
        if (settings.demo) {
            addConsole("$method ${params ?: ""}".trim())
            return
        }
        callTracked(generation, method, params)
    }

    /** Requests the Moonraker Update Manager status. */
    fun requestUpdateStatus() {
        if (settings.demo) {
            updateStatus = demoUpdateStatus()
            emitDemo()
            return
        }
        if (client == null) return
        updateStatus = updateStatus.copy(loading = true, error = "")
        emitRealState()
        callTracked(generation, "machine.update.status")
    }

    /** Forces Moonraker to refresh its update cache and returns the new status. */
    fun refreshUpdates() {
        if (settings.demo) {
            updateStatus = demoUpdateStatus().copy(loading = true)
            emitDemo()
            scope.launch {
                delay(700)
                updateStatus = demoUpdateStatus()
                emitDemo()
            }
            return
        }
        if (client == null) return
        updateStatus = updateStatus.copy(loading = true, error = "")
        emitRealState()
        callTracked(generation, "machine.update.refresh")
    }

    /** Starts an update for one component, or "full" for all of them. */
    fun updateProgram(program: String) {
        val label = program.takeUnless { it == "full" } ?: "all components"
        updateProgress = UpdateProgress(
            active = true,
            application = program,
            message = "Starting update for $label...",
        )
        if (settings.demo) {
            emitDemo()
            scope.launch {
                delay(1_200)
                updateProgress = UpdateProgress(
                    active = true,
                    application = program,
                    message = "Update finished",
                    complete = true,
                )
                val updated = if (program == "full") {
                    updateStatus.programs.map {
                        it.copy(
                            version = it.remoteVersion,
                            commitsBehind = emptyList(),
                            packageCount = 0,
                        )
                    }
                } else {
                    updateStatus.programs.map {
                        if (it.id == program) {
                            it.copy(
                                version = it.remoteVersion,
                                commitsBehind = emptyList(),
                                packageCount = 0,
                            )
                        } else it
                    }
                }
                updateStatus = updateStatus.copy(loading = false, programs = updated)
                emitDemo()
            }
            return
        }
        emitRealState()
        val method = when (program) {
            "full" -> "machine.update.full"
            "klipper" -> "machine.update.klipper"
            "moonraker" -> "machine.update.moonraker"
            "system" -> "machine.update.system"
            else -> "machine.update.client"
        }
        val params = if (method == "machine.update.client") {
            buildJsonObject { put("name", program) }
        } else null
        callTracked(generation, method, params)
    }

    fun restartService(program: String) {
        if (settings.demo) {
            addConsole("Restarting $program")
            emitDemo()
            return
        }
        callTracked(
            generation,
            "machine.services.restart",
            buildJsonObject { put("service", program) },
        )
    }

    fun recoverUpdate(program: String, hard: Boolean) {
        if (settings.demo) {
            updateStatus = demoUpdateStatus()
            emitDemo()
            return
        }
        updateProgress = UpdateProgress(
            active = true,
            application = program,
            message = "Starting recovery for $program...",
        )
        emitRealState()
        callTracked(
            generation,
            "machine.update.recover",
            buildJsonObject {
                put("name", program)
                put("hard", hard)
            },
        )
    }

    fun dismissUpdateProgress() {
        updateProgress = UpdateProgress()
        if (settings.demo) emitDemo() else emitRealState()
    }

    private fun demoUpdateStatus(): UpdateStatus = UpdateStatus(
        loaded = true,
        programs = listOf(
            UpdateProgram(
                id = "klipper",
                name = "Klipper",
                version = "v0.12.0-demo",
                remoteVersion = "v0.12.0-demo",
                configuredType = "git_repo",
                canRestart = true,
            ),
            UpdateProgram(
                id = "moonraker",
                name = "Moonraker",
                version = "v0.9.0-demo",
                remoteVersion = "v0.9.1-demo",
                configuredType = "git_repo",
                commitsBehind = listOf(
                    UpdateCommit(
                        "Update Moonraker",
                        "Moonraker Team",
                        "Demo commit available for update testing.",
                    )
                ),
                canRestart = true,
            ),
            UpdateProgram(
                id = "system",
                name = "System",
                packageCount = 2,
                packageList = listOf("demo-package-one", "demo-package-two"),
            ),
        ),
    )

    private fun parseUpdateStatus(root: JsonObject?, services: Set<String>): UpdateStatus {
        val versionInfo = root?.obj("version_info")
        if (versionInfo == null) {
            return UpdateStatus(
                loaded = true,
                available = false,
                error = root?.str("error").orEmpty(),
            )
        }
        val programs = versionInfo.entries.mapNotNull { (id, value) ->
            val info = value.asObj() ?: return@mapNotNull null
            val commits = info.arr("commits_behind")?.mapNotNull { item ->
                val commit = item.asObj() ?: return@mapNotNull null
                UpdateCommit(
                    subject = commit.str("subject"),
                    author = commit.str("author"),
                    message = commit.str("message"),
                )
            }.orEmpty()
            val packages = info.arr("package_list")?.mapNotNull {
                (it as? JsonPrimitive)?.content
            }.orEmpty()
            val name = id.replace('_', ' ')
                .replaceFirstChar { it.uppercase() }
            UpdateProgram(
                id = id,
                name = name,
                version = info.str("version"),
                remoteVersion = info.str("remote_version"),
                commitsBehind = commits,
                packageCount = info.int("package_count") ?: 0,
                packageList = packages,
                configuredType = info.str("configured_type"),
                isValid = info.boolOr("is_valid", true),
                isDirty = info.boolOr("is_dirty"),
                canRestart = id in services,
            )
        }.sortedBy { it.name.lowercase() }
        return UpdateStatus(
            loaded = true,
            available = true,
            programs = programs,
        )
    }

    fun sendScript(script: String) {
        if (script.isBlank()) return
        if (settings.demo) {
            demo?.handleScript(script)
            if (script.trim().uppercase().startsWith("PID_CALIBRATE")) {
                // Klipper asks to save the config once PID calibration finishes.
                saveConfigRequested = true
            }
            emitDemo()
            return
        }
        callTracked(generation, "printer.gcode.script", buildJsonObject { put("script", script) })
    }

    /** Confirms Klipper's SAVE_CONFIG prompt (e.g. after PID calibration). */
    fun saveConfig() {
        saveConfigRequested = false
        sendScript("SAVE_CONFIG")
        if (settings.demo) emitDemo() else emitRealState()
    }

    /** Dismisses Klipper's SAVE_CONFIG prompt without saving. */
    fun dismissSaveConfig() {
        saveConfigRequested = false
        if (settings.demo) emitDemo() else emitRealState()
    }

    fun startPrint(filename: String) {
        if (settings.demo) {
            demo?.startPrint(filename)
            emitDemo()
            return
        }
        callTracked(generation, "printer.print.start", buildJsonObject { put("filename", filename) })
    }

    fun deleteFile(path: String) {
        if (settings.demo) {
            demo?.deleteFile(path)
            emitDemo()
            return
        }
        callTracked(
            generation,
            "server.files.delete_file",
            buildJsonObject { put("path", "gcodes/$path") },
        )
    }

    fun renameFile(source: String, dest: String) {
        if (settings.demo) {
            demo?.renameFile(source, dest)
            emitDemo()
            return
        }
        callTracked(
            generation,
            "server.files.move",
            buildJsonObject {
                put("source", "gcodes/$source")
                put("dest", "gcodes/$dest")
            },
        )
    }

    fun pausePrint() {
        if (settings.demo) {
            demo?.pause()
            emitDemo()
            return
        }
        callTracked(generation, "printer.print.pause")
    }

    fun resumePrint() {
        if (settings.demo) {
            demo?.resume()
            emitDemo()
            return
        }
        callTracked(generation, "printer.print.resume")
    }

    fun cancelPrint() {
        if (settings.demo) {
            demo?.cancel()
            emitDemo()
            return
        }
        callTracked(generation, "printer.print.cancel")
    }

    fun emergencyStop() {
        if (settings.demo) {
            demo?.emergencyStop()
            emitDemo()
            return
        }
        callTracked(generation, "printer.emergency_stop")
    }

    fun restartKlipper() {
        if (settings.demo) {
            demo?.restartKlipper()
            emitDemo()
            return
        }
        callTracked(generation, "printer.restart")
    }

    fun firmwareRestart() {
        if (settings.demo) {
            demo?.restartKlipper()
            emitDemo()
            return
        }
        callTracked(generation, "printer.firmware_restart")
    }

    fun shutdownHost() = callTracked(generation, "machine.shutdown")

    fun rebootHost() = callTracked(generation, "machine.reboot")

    /** Sets a Klipper LED using the same command as the original Leds panel. */
    fun setLed(id: String, color: List<Double>) {
        if (settings.demo) {
            demo?.setLed(id, color)
            emitDemo()
            return
        }
        val name = id.substringAfter(' ')
        fun fmt(value: Double): String =
            java.lang.String.format(java.util.Locale.US, "%.3f", value.coerceIn(0.0, 1.0))
        val r = color.getOrElse(0) { 0.0 }
        val g = color.getOrElse(1) { 0.0 }
        val b = color.getOrElse(2) { 0.0 }
        val w = color.getOrElse(3) { 0.0 }
        sendScript(
            "SET_LED LED=\"$name\" RED=${fmt(r)} GREEN=${fmt(g)} " +
                "BLUE=${fmt(b)} WHITE=${fmt(w)} SYNC=0 TRANSMIT=1"
        )
    }

    /** Sets an output_pin / pwm_tool value from 0.0 to 1.0. */
    fun setPin(id: String, value: Double) {
        val v = value.coerceIn(0.0, 1.0)
        if (settings.demo) {
            demo?.setPin(id, v)
            emitDemo()
            return
        }
        val name = id.substringAfter(' ')
        val formatted = java.lang.String.format(java.util.Locale.US, "%.3f", v)
        sendScript("SET_PIN PIN=$name VALUE=$formatted")
    }

    /** Applies manual or automatic input shaper values at runtime. */
    fun setInputShaper(
        typeX: String,
        freqX: Double,
        typeY: String,
        freqY: Double,
    ) {
        if (settings.demo) {
            demo?.setInputShaper(typeX, freqX, typeY, freqY)
            emitDemo()
            return
        }
        val fx = java.lang.String.format(java.util.Locale.US, "%.1f", freqX)
        val fy = java.lang.String.format(java.util.Locale.US, "%.1f", freqY)
        sendScript(
            "SET_INPUT_SHAPER SHAPER_TYPE_X=$typeX SHAPER_FREQ_X=$fx " +
                "SHAPER_TYPE_Y=$typeY SHAPER_FREQ_Y=$fy"
        )
    }

    /** Asks Klipper to print the current input shaper settings. */
    fun queryInputShaper() = sendScript("SET_INPUT_SHAPER")

    /** Opens the SAVE_CONFIG confirmation dialog after an automatic calibration. */
    fun requestSaveConfig() {
        saveConfigRequested = true
        if (settings.demo) emitDemo() else emitRealState()
    }

    fun setFan(id: String, percent: Int) {
        val p = percent.coerceIn(0, 100)
        if (settings.demo) {
            demo?.setFan(p)
            emitDemo()
            return
        }
        val script = if (id == "fan") "M106 S${p * 255 / 100}"
        else "SET_FAN_SPEED FAN=\"${id.substringAfter(' ')}\" SPEED=${"%.2f".format(p / 100.0)}"
        sendScript(script)
    }

    fun setSpeedFactor(percent: Int) {
        val p = percent.coerceIn(1, 999)
        if (settings.demo) {
            demo?.setSpeedFactor(p)
            emitDemo()
            return
        }
        sendScript("M220 S$p")
    }

    fun setFlowFactor(percent: Int) {
        val p = percent.coerceIn(1, 999)
        if (settings.demo) {
            demo?.setFlowFactor(p)
            emitDemo()
            return
        }
        sendScript("M221 S$p")
    }

    fun setZOffset(offset: Double) {
        if (settings.demo) {
            demo?.setZOffset(offset)
            emitDemo()
            return
        }
        sendScript("SET_GCODE_OFFSET Z=$offset MOVE=1")
    }

    /** Baby-stepping: adjusts the current Z offset by [delta] mm. */
    fun adjustZOffset(delta: Double) {
        if (settings.demo) {
            demo?.setZOffset(_state.value.zOffset + delta)
            emitDemo()
            return
        }
        val sign = if (delta >= 0) "+" else ""
        val formatted = java.lang.String.format(java.util.Locale.US, "%s%.3f", sign, delta)
        sendScript("SET_GCODE_OFFSET Z_ADJUST=$formatted MOVE=1")
    }

    /** Resets the babystepping Z offset to zero. */
    fun resetZOffset() {
        if (settings.demo) {
            demo?.setZOffset(0.0)
            emitDemo()
            return
        }
        sendScript("SET_GCODE_OFFSET Z=0 MOVE=1")
    }

    fun setVelocityLimit(option: String, value: Double) {
        val formatted = if (option == "minimum_cruise_ratio") {
            "%.2f".format(java.util.Locale.US, value / 100.0)
        } else {
            value.roundToIntValue().toString()
        }
        sendScript("SET_VELOCITY_LIMIT ${option.uppercase()}=$formatted")
    }

    private fun Double.roundToIntValue(): Int = kotlin.math.round(this).toInt()

    fun addConsole(text: String, command: Boolean = false) {
        synchronized(lock) {
            console.addLast(ConsoleLine(text, command))
            while (console.size > 250) console.removeFirst()
        }
        val current = _state.value
        _state.value = current.copy(console = synchronized(lock) { console.toList() })
    }

    /** Stops automatic reconnects and closes the current socket. */
    fun stopReconnect() {
        manualClose = true
        reconnectJob?.cancel()
        reconnectJob = null
        client?.close()
        client = null
    }

    fun clearDisplayMessage() {
        _state.value = _state.value.copy(displayMessage = "")
    }

    fun disconnect() {
        manualClose = true
        generation++
        client?.close()
        client = null
        demoJob?.cancel()
        demoJob = null
        demo = null
        _state.value = PrinterUiState(connection = ConnectionStatus.DISCONNECTED, host = settings.display)
    }

    fun saveSettings(value: PrinterSettings) {
        settings = value
        settingsStore.settings = value
    }

    val currentSettings: PrinterSettings get() = settings

    fun shutdown() {
        manualClose = true
        generation++
        client?.close()
        demoJob?.cancel()
        scope.cancel()
    }

    private fun prettify(value: String): String =
        value.replace('_', ' ').split(' ').filter { it.isNotBlank() }
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }

    companion object {
        private const val MAX_CONNECTION_ATTEMPTS = 4
        private const val RETRY_DELAY_MS = 4_000L

        fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")
    }
}
