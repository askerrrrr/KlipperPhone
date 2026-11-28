package com.ackep.klipperphone.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object TempPalettes {
    private val materialDark = GraphPalette(
        extruder = listOf(0xFFC62828, 0xFF9C27B0, 0xFFF06292, 0xFFF44336, 0xFF6A1B9A),
        bed = listOf(0xFF00B0FF),
        fan = listOf(0xFF558B2F, 0xFF8BC34A, 0xFF00695C, 0xFF009688),
        sensor = listOf(0xFFFF8F00, 0xFF3F51B5, 0xFF9E9D24, 0xFFCDDC39, 0xFFFFC107),
    )
    private val zBolt = GraphPalette(
        extruder = listOf(0xFFED6500, 0xFFED8500, 0xFFEDA500, 0xFFEDC500, 0xFFEDF500),
        bed = listOf(0xFF009384),
        fan = listOf(0xFFA7E100, 0xFF7ECE21, 0xFFAAA920, 0xFFAC7140),
        sensor = listOf(0xFFB10080, 0xFF7800B0, 0xFFAC4958, 0xFFB1A080, 0xFFB1C080),
    )

    private var current = materialDark

    fun applyTheme(theme: String) {
        current = if (theme.trim().lowercase() == "z-bolt") zBolt else materialDark
    }

    fun forKind(kind: HeaterKind, index: Int): Long = when (kind) {
        HeaterKind.EXTRUDER -> current.extruder[index % current.extruder.size]
        HeaterKind.BED -> current.bed[index % current.bed.size]
        HeaterKind.FAN -> current.fan[index % current.fan.size]
        HeaterKind.GENERIC, HeaterKind.SENSOR -> current.sensor[index % current.sensor.size]
    }

    private data class GraphPalette(
        val extruder: List<Long>,
        val bed: List<Long>,
        val fan: List<Long>,
        val sensor: List<Long>,
    )
}

/**
 * Fully local Moonraker emulator. It keeps the UI usable without a printer and is
 * also handy while developing the panels.
 */
class DemoPrinter {
    private var extruderTemp = 24.4
    private var extruderTarget = 0.0
    private var bedTemp = 23.7
    private var bedTarget = 0.0
    private var sensorTemp = 42.0

    private var speedFactor = 1.0
    private var extrudeFactor = 1.0
    private var zOffset = 0.0
    private var fanSpeed = 0.0
    private var position = doubleArrayOf(0.0, 0.0, 0.0, 0.0)
    private var homedAxes = ""

    private var printState = "standby"
    private var filename = ""
    private var progress = 0.0
    private var printDuration = 0.0
    private var filamentUsed = 0.0
    private var printMessage = ""

    private var klippyState = "ready"
    private var klippyMessage = ""
    private var lastGcodeResponse = ""
    private var shaperTypeX = "mzv"
    private var shaperFreqX = 45.2
    private var shaperTypeY = "ei"
    private var shaperFreqY = 38.6
    private val ledOrders = mapOf(
        "led case_light" to "RGBW",
        "led logo" to "GRB",
    )
    private val ledColors = mutableMapOf(
        "led case_light" to doubleArrayOf(1.0, 0.62, 0.22, 0.0),
        "led logo" to doubleArrayOf(0.0, 0.35, 1.0, 0.0),
    )
    private val pinValues = mutableMapOf(
        "output_pin part_fan" to 0.35,
        "output_pin chamber_light" to 0.0,
        "pwm_tool fan0" to 0.6,
    )
    private val histories = mutableMapOf<String, ArrayDeque<Float>>()
    private val targetHistories = mutableMapOf<String, ArrayDeque<Float>>()
    private val consoleLines = mutableListOf<ConsoleLine>()
    private var tickCount = 0
    private val demoMesh = BedMesh(
        minX = 20.0,
        minY = 20.0,
        maxX = 220.0,
        maxY = 220.0,
        values = listOf(
            listOf(0.01, -0.01, 0.00, 0.03, 0.06),
            listOf(0.01, -0.01, 0.01, 0.04, 0.06),
            listOf(0.01, -0.02, 0.00, 0.03, 0.05),
            listOf(0.01, -0.02, -0.01, 0.03, 0.03),
            listOf(0.01, -0.01, -0.01, 0.01, -0.00),
        ),
        profile = "default",
        profiles = listOf("default", "PETG", "cold"),
    )
    private val demoBedLevel = BedLevel(
        mode = "screws_tilt_adjust",
        screws = listOf(
            BedScrew("screw1", "Front Left", 40.0, 40.0),
            BedScrew("screw2", "Front Right", 200.0, 40.0),
            BedScrew("screw3", "Back Right", 200.0, 200.0),
            BedScrew("screw4", "Back Left", 40.0, 200.0),
        ),
        results = mapOf(
            "screw1" to ScrewAdjust(z = 1.204, isBase = true),
            "screw2" to ScrewAdjust(z = 1.251, sign = "+", adjust = "00:05"),
            "screw3" to ScrewAdjust(z = 1.182, sign = "-", adjust = "00:02"),
            "screw4" to ScrewAdjust(z = 1.303, sign = "+", adjust = "00:10"),
        ),
        probeXOffset = 0.0,
        probeYOffset = 25.0,
        horizontalMoveZ = 5.0,
        probeHeight = 0.2,
        liftSpeed = 5.0,
        horizontalSpeed = 50.0,
    )

    val macroNames = listOf(
        "START_PRINT" to "Start a print",
        "END_PRINT" to "End the current print",
        "PAUSE" to "Pause the print",
        "RESUME" to "Resume the print",
        "BED_MESH_CALIBRATE" to "Calibrate the bed mesh",
        "LOAD_FILAMENT" to "Load filament",
        "UNLOAD_FILAMENT" to "Unload filament",
        "PID_CALIBRATE" to "Calibrate the heater",
        "CLEAN_NOZZLE" to "Clean the nozzle",
        "M600" to "Filament change",
    )

    val demoFiles = mutableListOf(
        GcodeFile(
            "demo_benchy.gcode", 3_412_880, 1_767_000_000.0, 2_400.0, 12.4,
            filamentType = "PLA",
            filamentName = "Generic PLA",
            nozzleDiameter = 0.4,
            layerHeight = 0.2,
            firstLayerExtrTemp = 210.0,
            firstLayerBedTemp = 60.0,
            slicer = "PrusaSlicer",
            slicerVersion = "2.7.1",
        ),
        GcodeFile(
            "calibration_cube.gcode", 1_120_400, 1_767_100_000.0, 1_260.0, 6.1,
            filamentType = "PLA",
            filamentName = "Generic PLA",
            nozzleDiameter = 0.4,
            layerHeight = 0.2,
            firstLayerExtrTemp = 205.0,
            firstLayerBedTemp = 60.0,
            slicer = "OrcaSlicer",
            slicerVersion = "2.1.0",
        ),
        GcodeFile(
            "voron_cube.gcode", 2_500_000, 1_767_200_000.0, 1_800.0, 9.8,
            filamentType = "ABS",
            filamentName = "Generic ABS",
            nozzleDiameter = 0.4,
            layerHeight = 0.24,
            firstLayerExtrTemp = 240.0,
            firstLayerBedTemp = 100.0,
            slicer = "PrusaSlicer",
            slicerVersion = "2.7.1",
        ),
        GcodeFile(
            "PETG/temperature_tower.gcode", 4_100_000, 1_767_300_000.0, 3_600.0, 18.2,
            filamentType = "PETG",
            filamentName = "Generic PETG",
            nozzleDiameter = 0.6,
            layerHeight = 0.3,
            firstLayerExtrTemp = 235.0,
            firstLayerBedTemp = 80.0,
            slicer = "OrcaSlicer",
            slicerVersion = "2.1.0",
        ),
    )

    init {
        histories["extruder"] = ArrayDeque(List(180) { 24f + Random.nextFloat() * 0.4f })
        histories["heater_bed"] = ArrayDeque(List(180) { 23.5f + Random.nextFloat() * 0.3f })
        histories["temperature_sensor raspberry_pi"] =
            ArrayDeque(List(180) { 41.5f + Random.nextFloat() * 1.2f })
        targetHistories["extruder"] = ArrayDeque(List(180) { 0f })
        targetHistories["heater_bed"] = ArrayDeque(List(180) { 0f })
        consoleLines += ConsoleLine("KlipperScreen demo mode")
        consoleLines += ConsoleLine("Moonraker connected (simulated)")
    }

    fun tick() {
        tickCount++
        moveTowardsTargets()
        if (printState == "printing") {
            progress = min(1.0, progress + 0.0016)
            printDuration += 0.5
            filamentUsed += 1.7
            if (progress >= 1.0) {
                printState = "complete"
                printMessage = "Print complete"
                appendConsole("// Print complete")
            }
        }
        if (tickCount % 2 == 0) {
            appendHistory("extruder", extruderTemp.toFloat())
            appendHistory("heater_bed", bedTemp.toFloat())
            appendHistory("temperature_sensor raspberry_pi", sensorTemp.toFloat())
            appendTargetHistory("extruder", extruderTarget.toFloat())
            appendTargetHistory("heater_bed", bedTarget.toFloat())
        }
        sensorTemp = 42.0 + Random.nextFloat() * 0.6f
    }

    private fun moveTowardsTargets() {
        extruderTemp = approach(extruderTemp, extruderTarget, 1.8)
        bedTemp = approach(bedTemp, bedTarget, 0.9)
    }

    private fun approach(current: Double, target: Double, speed: Double): Double {
        val ambient = 24.0
        val goal = if (target <= 0) ambient else target
        val delta = goal - current
        if (abs(delta) < 0.15) return goal + (if (target <= 0) 0.0 else Random.nextDouble(-0.15, 0.15))
        val step = if (target <= 0) 0.25 else speed
        return current + delta.coerceIn(-step, step)
    }

    private fun appendHistory(id: String, value: Float) {
        val history = histories.getOrPut(id) { ArrayDeque() }
        history.addLast(value)
        while (history.size > 180) history.removeFirst()
    }

    private fun appendTargetHistory(id: String, value: Float) {
        val history = targetHistories.getOrPut(id) { ArrayDeque() }
        history.addLast(value)
        while (history.size > 180) history.removeFirst()
    }

    private fun appendConsole(text: String, command: Boolean = false) {
        consoleLines += ConsoleLine(text, command)
        while (consoleLines.size > 250) consoleLines.removeAt(0)
    }

    fun snapshot(): PrinterUiState {
        val extruderCount = 1
        val heaters = listOf(
            Heater(
                id = "extruder",
                kind = HeaterKind.EXTRUDER,
                name = "Extruder",
                temperature = extruderTemp,
                target = extruderTarget,
                power = if (extruderTarget > 0) 0.62 else 0.0,
                maxTemp = 300,
                canTarget = true,
                color = TempPalettes.forKind(HeaterKind.EXTRUDER, 0),
                history = histories["extruder"]?.toList() ?: emptyList(),
                targetHistory = targetHistories["extruder"]?.toList() ?: emptyList(),
                icon = "extruder",
            ),
            Heater(
                id = "heater_bed",
                kind = HeaterKind.BED,
                name = "Heater Bed",
                temperature = bedTemp,
                target = bedTarget,
                power = if (bedTarget > 0) 0.48 else 0.0,
                maxTemp = 120,
                canTarget = true,
                color = TempPalettes.forKind(HeaterKind.BED, 0),
                history = histories["heater_bed"]?.toList() ?: emptyList(),
                targetHistory = targetHistories["heater_bed"]?.toList() ?: emptyList(),
                icon = "bed",
            ),
            Heater(
                id = "temperature_sensor raspberry_pi",
                kind = HeaterKind.SENSOR,
                name = "Raspberry Pi",
                temperature = sensorTemp,
                target = 0.0,
                power = 0.0,
                maxTemp = 100,
                canTarget = false,
                color = TempPalettes.forKind(HeaterKind.SENSOR, 0),
                history = histories["temperature_sensor raspberry_pi"]?.toList() ?: emptyList(),
                icon = "heat-up",
            ),
        )

        val layers = if (printState != "standby" && filename.isNotEmpty()) (progress * 120).toInt() else null

        return PrinterUiState(
            connection = ConnectionStatus.CONNECTED,
            lastGcodeResponse = lastGcodeResponse,
            availableCommands = setOf(
                "Z_OFFSET_APPLY_PROBE",
                "Z_OFFSET_APPLY_ENDSTOP",
                "SHAPER_CALIBRATE",
                "ACCELEROMETER_QUERY",
                "MEASURE_AXES_NOISE",
            ),
            availableServices = setOf("klipper", "moonraker"),
            host = "demo",
            printerName = "Demo Printer",
            klippyState = klippyState,
            klippyMessage = klippyMessage,
            printState = printState,
            printFilename = filename,
            progress = progress.toFloat(),
            printDuration = printDuration,
            totalDuration = if (filename.isEmpty()) 0.0 else 2400.0,
            filamentUsed = filamentUsed,
            currentLayer = layers,
            totalLayers = if (layers != null) 120 else null,
            layerHeight = if (layers != null) 0.24 else null,
            printMessage = printMessage,
            position = position.toList(),
            homedAxes = homedAxes,
            extruderName = "extruder",
            speedFactor = speedFactor,
            extrudeFactor = extrudeFactor,
            zOffset = zOffset,
            maxVelocity = 300.0,
            maxZVelocity = 15.0,
            maxAccel = 3000.0,
            requestedSpeed = if (printState == "printing") 50.0 * speedFactor else 0.0,
            liveSpeed = if (printState == "printing") 50.0 * speedFactor else 0.0,
            flowrate = if (printState == "printing") 4.0 * extrudeFactor else 0.0,
            pressureAdvance = 0.04,
            objectHeight = if (filename.isNotEmpty()) 12.5 else null,
            filamentTotal = if (filename.isNotEmpty()) 3200.0 else null,
            heaters = heaters,
            fans = listOf(FanDevice("fan", "Fan", fanSpeed)),
            macros = macroNames.map { Macro(it.first, it.second) },
            files = demoFiles.toList(),
            console = consoleLines.toList(),
            serverInfo = buildJsonObject {
                put("klippy_connected", klippyState == "ready")
                put("klippy_state", klippyState)
            },
            printerInfo = buildJsonObject {
                put("hostname", "demo-printer")
                put("state", klippyState)
                put("state_message", klippyMessage)
                put("software_version", "v0.12.0-demo")
            },
            config = demoConfig(),
            warnings = emptyList(),
            objects = buildJsonObject {
                put("fan", buildJsonObject {})
                for ((id, color) in ledColors) {
                    put(id, buildJsonObject {
                        put("color_data", buildJsonArray {
                            add(buildJsonArray {
                                for (value in color) add(JsonPrimitive(value))
                            })
                        })
                    })
                }
                for ((id, value) in pinValues) {
                    put(id, buildJsonObject {
                        put("value", value)
                    })
                }
            },
            bedMesh = demoMesh,
            bedLevel = demoBedLevel,
            powerDevices = listOf("Printer"),
            cameras = emptyList(),
        )
    }

    private fun demoConfig(): JsonObject = buildJsonObject {
        put("printer", buildJsonObject {
            put("max_velocity", 300)
            put("max_accel", 3000)
            put("max_z_velocity", 15)
            put("square_corner_velocity", 5)
            put("kinematics", "corexy")
        })
        put("extruder", buildJsonObject {
            put("max_temp", 300)
            put("filament_diameter", 1.75)
        })
        put("heater_bed", buildJsonObject { put("max_temp", 120) })
        put("probe", buildJsonObject {
            put("z_offset", 1.2)
            put("x_offset", 0.0)
            put("y_offset", 25.0)
        })
        put("bed_screws", buildJsonObject {})
        put("screws_tilt_adjust", buildJsonObject {
            put("screw1", "40, 40")
            put("screw1_name", "Front Left")
            put("screw2", "200, 40")
            put("screw2_name", "Front Right")
            put("screw3", "200, 200")
            put("screw3_name", "Back Right")
            put("screw4", "40, 200")
            put("screw4_name", "Back Left")
            put("horizontal_move_z", "5")
            put("speed", "50")
            put("probe_speed", "5")
        })
        put("bed_mesh", buildJsonObject {})
        put("adxl345", buildJsonObject {})
        put("input_shaper", buildJsonObject {
            put("shaper_type_x", shaperTypeX)
            put("shaper_freq_x", shaperFreqX)
            put("shaper_type_y", shaperTypeY)
            put("shaper_freq_y", shaperFreqY)
        })
        for ((id, order) in ledOrders) {
            put(id, buildJsonObject {
                put("color_order", order)
            })
        }
        put("output_pin part_fan", buildJsonObject {
            put("pwm", true)
            put("value", pinValues["output_pin part_fan"] ?: 0.0)
        })
        put("output_pin chamber_light", buildJsonObject {
            put("value", pinValues["output_pin chamber_light"] ?: 0.0)
        })
        put("pwm_tool fan0", buildJsonObject {
            put("pwm", true)
            put("value", pinValues["pwm_tool fan0"] ?: 0.0)
        })
    }

    fun startPrint(name: String) {
        filename = name
        printState = "printing"
        progress = 0.02
        printDuration = 0.0
        filamentUsed = 0.0
        printMessage = ""
        appendConsole("// Started printing $name")
    }

    fun pause() {
        if (printState == "printing") {
            printState = "paused"
            appendConsole("// Print paused")
        }
    }

    fun resume() {
        if (printState == "paused") {
            printState = "printing"
            appendConsole("// Print resumed")
        }
    }

    fun cancel() {
        printState = "cancelled"
        progress = 0.0
        printMessage = "Print cancelled"
        appendConsole("// Print cancelled")
    }

    fun emergencyStop() {
        printState = "error"
        klippyState = "shutdown"
        klippyMessage = "Emergency stop"
        printMessage = "Emergency stop"
        appendConsole("!! Emergency stop")
    }

    fun restartKlipper() {
        klippyState = "ready"
        klippyMessage = ""
        printState = "standby"
        printMessage = ""
        appendConsole("// Klipper restarted")
    }

    fun setTarget(id: String, target: Double) {
        when {
            id.startsWith("extruder") -> extruderTarget = target
            id == "heater_bed" -> bedTarget = target
        }
        appendConsole("SET_HEATER_TEMPERATURE HEATER=\"${id.substringAfter(' ')}\" TARGET=$target", true)
    }

    fun cooldown() {
        extruderTarget = 0.0
        bedTarget = 0.0
        appendConsole("M140 S0", true)
        appendConsole("M104 S0", true)
        appendConsole("// Cooling down")
    }

    fun setFan(percent: Int) {
        fanSpeed = (percent / 100.0).coerceIn(0.0, 1.0)
        appendConsole("M106 S${percent * 255 / 100}", true)
    }

    fun setLed(id: String, color: List<Double>) {
        ledColors[id] = DoubleArray(4) { index ->
            color.getOrElse(index) { 0.0 }.coerceIn(0.0, 1.0)
        }
        appendConsole("SET_LED LED=\"${id.substringAfter(' ')}\"", true)
    }

    fun setPin(id: String, value: Double) {
        pinValues[id] = value.coerceIn(0.0, 1.0)
        appendConsole("SET_PIN PIN=${id.substringAfter(' ')} VALUE=$value", true)
    }

    fun setInputShaper(typeX: String, freqX: Double, typeY: String, freqY: Double) {
        shaperTypeX = typeX
        shaperFreqX = freqX
        shaperTypeY = typeY
        shaperFreqY = freqY
        lastGcodeResponse =
            "shaper_type_x:$typeX shaper_freq_x:$freqX " +
                "shaper_type_y:$typeY shaper_freq_y:$freqY"
        appendConsole("SET_INPUT_SHAPER", true)
    }

    fun setSpeedFactor(percent: Int) {
        speedFactor = percent / 100.0
        appendConsole("M220 S$percent", true)
    }

    fun setFlowFactor(percent: Int) {
        extrudeFactor = percent / 100.0
        appendConsole("M221 S$percent", true)
    }

    fun setZOffset(offset: Double) {
        zOffset = offset
        appendConsole("SET_GCODE_OFFSET Z=$offset MOVE=1", true)
    }

    fun deleteFile(path: String) {
        demoFiles.removeAll { it.path == path }
        appendConsole("// Deleted $path")
    }

    fun renameFile(source: String, dest: String) {
        val index = demoFiles.indexOfFirst { it.path == source }
        if (index >= 0) {
            demoFiles[index] = demoFiles[index].copy(path = dest)
        }
        appendConsole("// Renamed $source to $dest")
    }

    fun motorOff() {
        homedAxes = ""
        appendConsole("M18", true)
        appendConsole("// Motors disabled")
    }

    fun handleScript(script: String) {
        for (raw in script.split('\n')) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            appendConsole(line, true)
            handleCommand(line)
        }
    }

    private fun handleCommand(line: String) {
        val upper = line.uppercase()
        when {
            upper.startsWith("G28") -> {
                val args = upper.removePrefix("G28").trim()
                val requested = if (args.isEmpty()) {
                    "xyz"
                } else {
                    buildString {
                        if ("X" in args) append('x')
                        if ("Y" in args) append('y')
                        if ("Z" in args) append('z')
                    }
                }
                homedAxes = (homedAxes + requested)
                    .toCharArray()
                    .distinct()
                    .sorted()
                    .joinToString("")
                val pos = position.copyOf()
                if ('x' in homedAxes) pos[0] = 0.0
                if ('y' in homedAxes) pos[1] = 0.0
                if ('z' in homedAxes) pos[2] = 0.0
                position = pos
                appendConsole("// Homing complete")
            }
            upper.startsWith("M104") -> {
                Regex("S(\\d+)").find(upper)?.let { extruderTarget = it.groupValues[1].toDouble() }
            }
            upper.startsWith("M140") -> {
                Regex("S(\\d+)").find(upper)?.let { bedTarget = it.groupValues[1].toDouble() }
            }
            upper.startsWith("SET_HEATER_TEMPERATURE") -> {
                val target = Regex("TARGET=(\\d+)").find(upper)?.groupValues?.get(1)?.toDouble() ?: 0.0
                if (upper.contains("HEATER=\"?HEATER_BED")) bedTarget = target else extruderTarget = target
            }
            upper.startsWith("M106") -> {
                val s = Regex("S(\\d+)").find(upper)?.groupValues?.get(1)?.toInt() ?: 255
                fanSpeed = (s / 255.0).coerceIn(0.0, 1.0)
            }
            upper.startsWith("M107") -> fanSpeed = 0.0
            upper.startsWith("M220") -> {
                Regex("S(\\d+)").find(upper)?.let { speedFactor = it.groupValues[1].toDouble() / 100.0 }
            }
            upper.startsWith("M221") -> {
                Regex("S(\\d+)").find(upper)?.let { extrudeFactor = it.groupValues[1].toDouble() / 100.0 }
            }
            upper.startsWith("M18") || upper.startsWith("M84") -> homedAxes = ""
            upper.startsWith("SET_LED") -> {
                val name = Regex("LED=\"?([^\"\\s]+)\"?")
                    .find(line)?.groupValues?.get(1)
                if (name != null) {
                    fun channel(key: String): Double =
                        Regex("""$key=([\d.]+)""", RegexOption.IGNORE_CASE)
                            .find(line)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                    val id = ledColors.keys.firstOrNull { it.substringAfter(' ') == name }
                    if (id != null) {
                        ledColors[id] = doubleArrayOf(
                            channel("RED"),
                            channel("GREEN"),
                            channel("BLUE"),
                            channel("WHITE"),
                        )
                    }
                }
            }
            upper.startsWith("SET_PIN") -> {
                val name = Regex("PIN=\"?([^\"\\s]+)\"?")
                    .find(line)?.groupValues?.get(1)
                val value = Regex("""VALUE=([\d.]+)""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1)?.toDoubleOrNull()
                if (name != null && value != null) {
                    val id = pinValues.keys.firstOrNull { it.substringAfter(' ') == name }
                    if (id != null) pinValues[id] = value.coerceIn(0.0, 1.0)
                }
            }
            upper.startsWith("SET_INPUT_SHAPER") -> {
                val typeX = Regex("""SHAPER_TYPE_X=([a-z0-9_]+)""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1)
                val typeY = Regex("""SHAPER_TYPE_Y=([a-z0-9_]+)""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1)
                val freqX = Regex("""SHAPER_FREQ_X=([\d.]+)""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1)?.toDoubleOrNull()
                val freqY = Regex("""SHAPER_FREQ_Y=([\d.]+)""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1)?.toDoubleOrNull()
                if (typeX != null) shaperTypeX = typeX
                if (typeY != null) shaperTypeY = typeY
                if (freqX != null) shaperFreqX = freqX
                if (freqY != null) shaperFreqY = freqY
                lastGcodeResponse =
                    "shaper_type_x:$shaperTypeX shaper_freq_x:$shaperFreqX " +
                        "shaper_type_y:$shaperTypeY shaper_freq_y:$shaperFreqY"
            }
            upper.startsWith("ACCELEROMETER_QUERY") -> {
                lastGcodeResponse = "adxl345 values (demo): x=0.12 y=-0.04 z=9.81"
                appendConsole("adxl345 values (demo)")
            }
            upper.startsWith("MEASURE_AXES_NOISE") -> {
                lastGcodeResponse = "Axes noise for xy-axis accelerometer: 0.042"
                appendConsole("Axes noise for xy-axis accelerometer: 0.042")
            }
            upper.startsWith("SHAPER_CALIBRATE") -> {
                val axis = Regex("""AXIS=([XY])""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1)?.lowercase()
                if (axis == null || axis == "x") {
                    shaperTypeX = "mzv"
                    shaperFreqX = 42.7
                }
                if (axis == null || axis == "y") {
                    shaperTypeY = "ei"
                    shaperFreqY = 38.4
                }
                lastGcodeResponse = buildString {
                    if (axis == null || axis == "x") {
                        append("Recommended shaper_type_x = mzv, shaper_freq_x = 42.7 Hz")
                    }
                    if (axis == null) append('\n')
                    if (axis == null || axis == "y") {
                        append("Recommended shaper_type_y = ei, shaper_freq_y = 38.4 Hz")
                    }
                }
                appendConsole("// Shaper calibration finished")
            }
            upper.startsWith("SAVE_CONFIG") -> {
                lastGcodeResponse = "// Configuration saved to printer.cfg"
                appendConsole("// Configuration saved to printer.cfg")
            }
            upper.startsWith("SET_GCODE_OFFSET") -> {
                Regex("Z=(-?[\\d.]+)").find(upper)?.let { zOffset = it.groupValues[1].toDouble() }
            }
            upper.startsWith("G0") || upper.startsWith("G1") -> applyMove(upper)
            upper.startsWith("START_PRINT") -> {
                startPrint("demo_benchy.gcode")
            }
            upper.startsWith("END_PRINT") -> {
                printState = "complete"
                progress = 1.0
                appendConsole("// Print finished")
            }
            upper.startsWith("PAUSE") -> pause()
            upper.startsWith("RESUME") -> resume()
            upper.startsWith("LOAD_FILAMENT") -> appendConsole("// Filament loaded")
            upper.startsWith("UNLOAD_FILAMENT") -> appendConsole("// Filament unloaded")
            upper.startsWith("BED_MESH_CALIBRATE") -> appendConsole("// Bed mesh calibrated")
            upper.startsWith("PID_CALIBRATE") -> appendConsole("// PID calibration finished")
            upper.startsWith("M600") -> appendConsole("// Filament change requested")
            upper.startsWith("T0") || upper.startsWith("T1") -> appendConsole("// Tool changed")
        }
    }

    private fun applyMove(line: String) {
        fun value(axis: String): Double? =
            Regex("$axis(-?[\\d.]+)").find(line)?.groupValues?.get(1)?.toDoubleOrNull()

        value("X")?.let { position[0] = it }
        value("Y")?.let { position[1] = it }
        value("Z")?.let { position[2] = it }
        if (position[0] != 0.0 || position[1] != 0.0) {
            homedAxes = "xyz"
        }
    }
}
