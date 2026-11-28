package com.ackep.klipperphone.data

import kotlinx.serialization.json.JsonObject

enum class ConnectionStatus { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

enum class HeaterKind { EXTRUDER, BED, GENERIC, SENSOR, FAN }

data class Heater(
    val id: String,
    val kind: HeaterKind,
    val name: String,
    val temperature: Double = 0.0,
    val target: Double = 0.0,
    val power: Double = 0.0,
    val maxTemp: Int = 300,
    val canTarget: Boolean = true,
    val color: Long = 0xFFC62828,
    val history: List<Float> = emptyList(),
    val targetHistory: List<Float> = emptyList(),
    val icon: String = "heat-up",
) {
    val isHeating: Boolean get() = target > 0
    val displayTemp: String get() = temperature.round1()
    val displayTarget: String get() = target.round1()
}

data class FanDevice(
    val id: String,
    val name: String,
    val speed: Double = 0.0,
)

data class Macro(
    val name: String,
    val description: String = "",
)

data class GcodeFile(
    val path: String,
    val size: Long = 0,
    val modified: Double = 0.0,
    val printTime: Double? = null,
    val filamentWeight: Double? = null,
    val thumbnailUrl: String? = null,
    val filamentType: String? = null,
    val filamentName: String? = null,
    val nozzleDiameter: Double? = null,
    val layerHeight: Double? = null,
    val firstLayerExtrTemp: Double? = null,
    val firstLayerBedTemp: Double? = null,
    val slicer: String? = null,
    val slicerVersion: String? = null,
) {
    val displayName: String get() = path.substringAfterLast('/')
    val folder: String get() = if (path.contains('/')) path.substringBeforeLast('/') else ""
}

data class ConsoleLine(
    val text: String,
    val command: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

data class PrintThumbnail(
    val width: Int,
    val height: Int,
    val relativePath: String,
)

data class BedMesh(
    val minX: Double,
    val minY: Double,
    val maxX: Double,
    val maxY: Double,
    val values: List<List<Double>>,
    val profile: String = "",
    val profiles: List<String> = emptyList(),
)

data class BedScrew(
    val name: String,
    val displayName: String,
    val x: Double,
    val y: Double,
)

data class ScrewAdjust(
    val z: Double = 0.0,
    val sign: String = "",
    val adjust: String = "",
    val isBase: Boolean = false,
)

data class BedLevel(
    val mode: String,
    val screws: List<BedScrew>,
    val results: Map<String, ScrewAdjust> = emptyMap(),
    val probeXOffset: Double = 0.0,
    val probeYOffset: Double = 0.0,
    val horizontalMoveZ: Double = 5.0,
    val probeHeight: Double = 0.0,
    val liftSpeed: Double = 5.0,
    val horizontalSpeed: Double = 50.0,
)

data class UpdateCommit(
    val subject: String,
    val author: String,
    val message: String,
)

data class UpdateProgram(
    val id: String,
    val name: String,
    val version: String = "",
    val remoteVersion: String = "",
    val commitsBehind: List<UpdateCommit> = emptyList(),
    val packageCount: Int = 0,
    val packageList: List<String> = emptyList(),
    val configuredType: String = "",
    val isValid: Boolean = true,
    val isDirty: Boolean = false,
    val canRestart: Boolean = false,
) {
    val needsUpdate: Boolean
        get() = when {
            id == "system" -> packageCount > 0
            configuredType == "git_repo" ->
                !isValid || isDirty || commitsBehind.isNotEmpty() ||
                    (version.isNotBlank() && remoteVersion.isNotBlank() && version != remoteVersion)
            else -> version.isNotBlank() && remoteVersion.isNotBlank() && version != remoteVersion
        }
}

data class UpdateStatus(
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val available: Boolean = true,
    val error: String = "",
    val programs: List<UpdateProgram> = emptyList(),
)

data class UpdateProgress(
    val active: Boolean = false,
    val application: String = "",
    val message: String = "",
    val complete: Boolean = false,
    val error: Boolean = false,
)

data class PrinterUiState(
    val connection: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectionError: String = "",
    val connectionAttempt: Int = 0,
    val connectionAttempts: Int = 0,
    val saveConfigPrompt: Boolean = false,
    val updateStatus: UpdateStatus = UpdateStatus(),
    val updateProgress: UpdateProgress = UpdateProgress(),
    val availableServices: Set<String> = emptySet(),
    val lastGcodeResponse: String = "",
    val availableCommands: Set<String> = emptySet(),
    val host: String = "",
    val printerName: String = "Printer",
    val klippyState: String = "startup",
    val klippyMessage: String = "",
    val printState: String = "standby",
    val printFilename: String = "",
    val progress: Float = 0f,
    val printDuration: Double = 0.0,
    val totalDuration: Double = 0.0,
    val filamentUsed: Double = 0.0,
    val currentLayer: Int? = null,
    val totalLayers: Int? = null,
    val layerHeight: Double? = null,
    val printMessage: String = "",
    val position: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
    val homedAxes: String = "",
    val extruderName: String = "extruder",
    val speedFactor: Double = 1.0,
    val extrudeFactor: Double = 1.0,
    val zOffset: Double = 0.0,
    val maxVelocity: Double = 300.0,
    val maxZVelocity: Double = 15.0,
    val maxAccel: Double = 3000.0,
    val requestedSpeed: Double = 0.0,
    val liveSpeed: Double = 0.0,
    val flowrate: Double = 0.0,
    val pressureAdvance: Double = 0.0,
    val objectHeight: Double? = null,
    val filamentTotal: Double? = null,
    val heaters: List<Heater> = emptyList(),
    val fans: List<FanDevice> = emptyList(),
    val macros: List<Macro> = emptyList(),
    val files: List<GcodeFile> = emptyList(),
    val filesRoot: String = "gcodes",
    val console: List<ConsoleLine> = emptyList(),
    val serverInfo: JsonObject? = null,
    val printerInfo: JsonObject? = null,
    val config: JsonObject? = null,
    val warnings: List<String> = emptyList(),
    val displayMessage: String = "",
    val objects: JsonObject = JsonObject(emptyMap()),
    val batteryPercent: Int = -1,
    val batteryCharging: Boolean = false,
    val estimatedTime: Double? = null,
    val filamentWeightTotal: Double? = null,
    val thumbnailUrl: String? = null,
    val apiKey: String = "",
    val bedMesh: BedMesh? = null,
    val bedLevel: BedLevel? = null,
    val powerDevices: List<String> = emptyList(),
    val cameras: List<String> = emptyList(),
) {
    val isPrinting: Boolean get() = printState == "printing" || printState == "paused"
    val isPaused: Boolean get() = printState == "paused"
    val connected: Boolean get() = connection == ConnectionStatus.CONNECTED
    val extruder: Heater? get() = heaters.firstOrNull { it.kind == HeaterKind.EXTRUDER }
    val bed: Heater? get() = heaters.firstOrNull { it.kind == HeaterKind.BED }

    val timeLeft: Double
        get() = when {
            printState == "complete" -> 0.0
            progress > 0.01 && printDuration > 0 -> printDuration * (1 - progress) / progress
            else -> 0.0
        }

    fun heater(id: String): Heater? = heaters.firstOrNull { it.id == id }
}

fun Double.round1(): String {
    val r = kotlin.math.round(this * 10.0) / 10.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else String.format("%.1f", r)
}

fun Double.roundInt(): String = kotlin.math.round(this).toInt().toString()

/** File name without the gcode extension, as shown in KlipperScreen panels. */
fun String.gcodeDisplayName(): String {
    val dot = lastIndexOf('.')
    return if (dot > 0 &&
        substring(dot).lowercase() in setOf(".gcode", ".gco", ".g")
    ) {
        substring(0, dot)
    } else {
        this
    }
}

fun formatDuration(seconds: Double): String {
    if (seconds <= 0) return "--"
    val total = seconds.toLong()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return when {
        h > 0 -> "%dh %02dm".format(h, m)
        m > 0 -> "%dm %02ds".format(m, s)
        else -> "%ds".format(s)
    }
}
