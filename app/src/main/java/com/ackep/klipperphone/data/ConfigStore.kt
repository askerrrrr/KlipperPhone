package com.ackep.klipperphone.data

import android.content.Context
import android.os.Build
import android.os.Environment
import java.io.File
import java.util.Locale

data class PrinterProfile(
    val name: String,
    val host: String,
    val port: Int = 7125,
    val apiKey: String = "",
)

data class PreheatPreset(
    val name: String,
    val bed: Int,
    val extruder: Int,
)

data class MenuEntry(
    val key: String,
    val path: String,
    val parent: String,
    val name: String,
    val icon: String?,
    val panel: String?,
    val method: String?,
    val params: String,
    val enable: String,
    val confirm: String?,
    val style: String?,
    val order: Int,
) {
    val isEnabled: Boolean
        get() = when (enable.trim().lowercase(Locale.US)) {
            "false", "0", "no", "off" -> false
            else -> true
        }

    val colorIndex: Int?
        get() = style?.trim()?.lowercase(Locale.US)?.removePrefix("color")?.toIntOrNull()
            ?.takeIf { it in 1..4 }
}

data class AppConfig(
    val main: Map<String, String> = emptyMap(),
    val printers: List<PrinterProfile> = emptyList(),
    val preheat: List<PreheatPreset> = emptyList(),
    val menus: List<MenuEntry> = emptyList(),
    val revision: Int = 0,
) {
    val theme: String
        get() = main["theme"]?.trim()?.lowercase(Locale.US)
            ?.takeIf { it.isNotEmpty() }
            ?: "material-dark"

    val language: String
        get() = main["language"]?.trim()?.takeIf { it.isNotEmpty() } ?: "system_lang"

    val fontSize: String
        get() {
            val value = main["font_size"]?.trim()?.lowercase(Locale.US) ?: "medium"
            // "max" was removed from the UI; keep old configs compatible.
            return if (value == "max") "extralarge" else value
        }

    val fontScale: Float
        get() = when (fontSize) {
            "small" -> 0.91f
            "large" -> 1.025f
            "extralarge" -> 1.06f
            "max" -> 1.06f
            else -> 1f
        }

    val use24h: Boolean
        get() = when (main["24htime"]?.trim()?.lowercase(Locale.US)) {
            "false", "0", "no", "off" -> false
            else -> true
        }

    /** `auto_open_extrude`, enabled by KlipperScreen by default. */
    val autoOpenExtrude: Boolean
        get() = mainBool("auto_open_extrude", true)

    /** `confirm_estop`, disabled by KlipperScreen by default. */
    val confirmEstop: Boolean
        get() = mainBool("confirm_estop", false)

    /**
     * Old KlipperScreen option `side_macro_shortcut`, still honoured by the
     * current releases through `side_shortcut_target=gcode_macros`.
     */
    val macroShortcutOnSidebar: Boolean
        get() {
            if (main.containsKey("side_macro_shortcut")) {
                return mainBool("side_macro_shortcut", false)
            }
            return main["side_shortcut_target"]
                ?.trim()
                ?.equals("gcode_macros", ignoreCase = true) == true
        }

    /** Screen blanking timeout in seconds, 0 means never. */
    val screenPowerOffSeconds: Int
        get() = parseTimeout(main["screen_blanking"], 3600)

    /** Screen blanking timeout while printing in seconds, 0 means never. */
    val screenPowerOffPrintingSeconds: Int
        get() = parseTimeout(main["screen_blanking_printing"], 3600)

    val configuredPrinterName: String?
        get() = (main["printer"] ?: main["default_printer"])
            ?.trim()
            ?.trim('"', '\'')
            ?.takeIf { it.isNotEmpty() }

    private fun mainBool(key: String, default: Boolean): Boolean {
        val value = main[key]?.trim()?.lowercase(Locale.US) ?: return default
        return when (value) {
            "", "default" -> default
            "false", "0", "no", "off" -> false
            "true", "1", "yes", "on" -> true
            else -> default
        }
    }

    private fun parseTimeout(value: String?, default: Int): Int {
        val text = value?.trim()?.lowercase(Locale.US) ?: return default
        if (text == "off" || text == "never") return 0
        return text.toDoubleOrNull()?.toInt()?.coerceAtLeast(0) ?: default
    }

    fun childrenOf(path: String): List<MenuEntry> =
        menus.filter { it.parent == path }.sortedBy { it.order }

    fun menuAt(path: String): MenuEntry? = menus.firstOrNull { it.path == path }

    fun hasChildren(entry: MenuEntry): Boolean = menus.any { it.parent == entry.path }

    fun mainMenuItems(): List<MenuEntry> = childrenOf("__main")

    fun moreMenuItems(): List<MenuEntry> = childrenOf("__main more")
}

/**
 * The configuration lives in a user-visible folder at the root of the storage
 * volume used by the app:
 *
 *   /storage/emulated/0/KlipperPhone/KlipperPhone.conf
 *   /storage/XXXX-XXXX/KlipperPhone/KlipperPhone.conf
 *
 * Configuration from the former KlipperScreen folder/file name is migrated on
 * first start. If storage permission is not available yet, the app keeps a
 * fallback copy in its external files directory and migrates it as soon as
 * access is granted.
 */
class ConfigStore(private val context: Context) {
    companion object {
        private const val CONFIG_DIRECTORY = "KlipperPhone"
        private const val CONFIG_FILENAME = "KlipperPhone.conf"
        private const val LEGACY_DIRECTORY = "KlipperScreen"
        private const val LEGACY_FILENAME = "KlipperScreen.conf"
    }

    private fun storageRoot(): File {
        val external = context.getExternalFilesDir(null)?.absolutePath
        if (external != null) {
            val marker = "/Android/data/"
            val index = external.indexOf(marker)
            if (index > 0) return File(external.substring(0, index))
        }
        return Environment.getExternalStorageDirectory()
    }

    private fun rootDirectory(): File = File(storageRoot(), CONFIG_DIRECTORY)

    private fun rootFile(): File = File(rootDirectory(), CONFIG_FILENAME)

    private fun legacyRootDirectory(): File = File(storageRoot(), LEGACY_DIRECTORY)

    private fun legacyRootFile(): File = File(legacyRootDirectory(), LEGACY_FILENAME)

    private fun fallbackDirectory(): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, CONFIG_DIRECTORY)
    }

    private fun fallbackFile(): File = File(fallbackDirectory(), CONFIG_FILENAME)

    private fun legacyFallbackFile(): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(File(base, LEGACY_DIRECTORY), LEGACY_FILENAME)
    }

    private fun internalFile(): File = File(context.filesDir, CONFIG_FILENAME)

    private fun legacyInternalFile(): File = File(context.filesDir, LEGACY_FILENAME)

    private fun rootIsUsable(): Boolean {
        if (!StorageAccess.hasAccess(context)) return false
        val directory = rootDirectory()
        if (!directory.exists() && !directory.mkdirs()) return false
        return directory.isDirectory && directory.canWrite()
    }

    private fun activeDirectory(): File =
        if (rootIsUsable()) rootDirectory() else fallbackDirectory()

    private fun activeFile(): File =
        if (rootIsUsable()) rootFile() else fallbackFile()

    /**
     * Renames the former KlipperScreen folder/file when possible, otherwise
     * copies the old configuration into the new location. The old file is kept
     * as a backup if a straight rename is not possible.
     */
    private fun migrateLegacyRoot() {
        if (!StorageAccess.hasAccess(context)) return
        val newFile = rootFile()
        if (newFile.isFile) return

        val oldDirectory = legacyRootDirectory()
        val newDirectory = rootDirectory()
        if (!newDirectory.exists() && oldDirectory.isDirectory) {
            if (oldDirectory.renameTo(newDirectory)) {
                val renamedFile = File(newDirectory, LEGACY_FILENAME)
                if (renamedFile.isFile && !newFile.exists()) {
                    renamedFile.renameTo(newFile)
                }
                if (newFile.isFile) return
            }
        }

        val oldFile = legacyRootFile()
        if (oldFile.isFile) {
            runCatching {
                newDirectory.mkdirs()
                oldFile.copyTo(newFile, overwrite = false)
            }
        }
    }

    private fun migrateLegacyFallback() {
        val newFile = fallbackFile()
        if (newFile.isFile) return
        val oldFile = legacyFallbackFile()
        if (oldFile.isFile) {
            runCatching {
                fallbackDirectory().mkdirs()
                oldFile.copyTo(newFile, overwrite = false)
            }
        }
    }

    private fun seedText(): String {
        for (file in listOf(
            fallbackFile(),
            legacyFallbackFile(),
            internalFile(),
            legacyInternalFile(),
        )) {
            if (!file.isFile) continue
            runCatching { file.readText() }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }
        }
        return defaultText()
    }

    fun ensureExists() {
        migrateLegacyRoot()
        if (rootIsUsable()) {
            val root = rootFile()
            if (!root.isFile) {
                runCatching {
                    rootDirectory().mkdirs()
                    root.writeText(seedText())
                }
            }
            return
        }
        migrateLegacyFallback()
        val fallbackDir = fallbackDirectory()
        fallbackDir.mkdirs()
        val fallback = fallbackFile()
        if (!fallback.isFile) {
            runCatching { fallback.writeText(seedText()) }
        }
    }

    fun read(): String {
        ensureExists()
        val file = activeFile()
        return runCatching { file.readText() }.getOrDefault(defaultText())
    }

    /**
     * Reads the file for a mutation. Unlike [read], a failed read must not be
     * replaced with the default template, otherwise an interrupted read could
     * overwrite the user's printers and custom menus.
     */
    private fun readForUpdate(): String {
        ensureExists()
        return activeFile().readText()
    }

    fun load(): AppConfig = parse(read())

    fun write(text: String) {
        ensureExists()
        val file = activeFile()
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        try {
            tmp.writeText(text)
            if (!tmp.renameTo(file)) {
                // Some Android volumes dislike replacing an existing file with rename.
                file.writeText(text)
                tmp.delete()
            }
        } catch (error: Exception) {
            tmp.delete()
            throw error
        }
    }

    fun save(text: String): Result<AppConfig> = runCatching {
        write(text)
        parse(text)
    }

    /**
     * Changes only the given keys in the user's `[main]` section. Comments,
     * ordering, printer sections and every other line stay exactly as they were.
     */
    fun updateMain(values: Map<String, String>): String {
        if (values.isEmpty()) return read()
        val current = readForUpdate()
        val eol = if (current.contains("\r\n")) "\r\n" else "\n"
        val lines = current.split("\n").map { it.trimEnd('\r') }.toMutableList()
        if (lines.isNotEmpty() && lines.last().isEmpty()) lines.removeAt(lines.lastIndex)

        fun isSaved(line: String): Boolean = line.trimStart().startsWith("#~#")

        fun content(line: String): String {
            val text = line.trimStart()
            return if (text.startsWith("#~#")) text.removePrefix("#~#").trimStart() else text
        }

        fun headerName(line: String): String? {
            val text = content(line).trim()
            if (!text.startsWith("[") || !text.endsWith("]")) return null
            return text.substring(1, text.length - 1).trim()
                .takeIf { it.equals("main", ignoreCase = true) }
        }

        // Prefer the generated block: it is applied last and therefore wins.
        var mainStart = lines.indexOfFirst { isSaved(it) && headerName(it) != null }
        if (mainStart < 0) {
            mainStart = lines.indexOfFirst { headerName(it) != null }
        }
        if (mainStart < 0) {
            val lastSaved = lines.indexOfLast { isSaved(it) }
            if (lastSaved >= 0) {
                lines.add(lastSaved + 1, "#~# [main]")
                mainStart = lastSaved + 1
            } else {
                if (lines.isNotEmpty() && lines.last().isNotBlank()) lines += ""
                lines += "[main]"
                mainStart = lines.lastIndex
            }
        }
        val savedMain = isSaved(lines[mainStart])
        val prefix = if (savedMain) "#~# " else ""

        var mainEnd = lines.size
        for (i in mainStart + 1 until lines.size) {
            val text = content(lines[i]).trim()
            if (text.startsWith("[") && text.endsWith("]")) {
                mainEnd = i
                break
            }
        }

        for ((rawKey, rawValue) in values) {
            val key = rawKey.trim().lowercase(Locale.US)
            if (key.isEmpty()) continue
            val value = rawValue.trim()
            var first = -1
            var i = mainStart + 1
            while (i < mainEnd) {
                val text = content(lines[i]).trim()
                if (text.isEmpty() || text.startsWith("#") || text.startsWith(";")) {
                    i++
                    continue
                }
                val separator = text.indexOf('=').takeIf { it >= 0 }
                    ?: text.indexOf(':')
                if (separator <= 0) {
                    i++
                    continue
                }
                val existing = text.substring(0, separator).trim().lowercase(Locale.US)
                if (existing == key) {
                    if (first < 0) {
                        first = i
                        i++
                    } else {
                        // Duplicate keys make configparser's strict mode fail.
                        lines.removeAt(i)
                        mainEnd--
                    }
                } else {
                    i++
                }
            }
            if (first >= 0) {
                lines[first] = "$prefix$key = $value"
            } else {
                lines.add(mainEnd, "$prefix$key = $value")
                mainEnd++
            }
        }

        val result = lines.joinToString(eol) + eol
        write(result)
        return result
    }

    fun reset(): String {
        val text = defaultText()
        write(text)
        return text
    }

    fun displayPath(): String = activeFile().absolutePath

    fun editUri(): android.net.Uri? =
        android.net.Uri.parse("content://${context.packageName}.config/KlipperPhone.conf")

    /** The plain file exposed through [ConfigFileProvider]. */
    fun configFileForEdit(): File? {
        ensureExists()
        return activeFile().takeIf { it.isFile }
    }

    fun parse(text: String): AppConfig {
        // KlipperScreen stores options changed in its UI in a generated block
        // that is commented out with "#~#". It is applied after the normal user
        // configuration, matching the original application's merge order.
        val sections = buildList {
            addAll(collectSections(text, 0, mutableSetOf(currentDocumentKey())))
            addAll(parseSections(savedConfigText(text)))
        }
        val main = LinkedHashMap<String, String>()
        val printers = LinkedHashMap<String, PrinterProfile>()
        val preheat = LinkedHashMap<String, PreheatPreset>()
        val menus = LinkedHashMap<String, MenuEntry>()

        for ((index, section) in sections.withIndex()) {
            val name = section.name.trim()
            when {
                name.equals("main", ignoreCase = true) -> main.putAll(section.values)
                name.startsWith("printer ", ignoreCase = true) -> {
                    val printerName = name.substringAfter(' ').trim()
                    if (printerName.isEmpty()) continue
                    val previous = printers[printerName]
                    val host = section.values["host"]
                        ?: section.values["moonraker_host"]
                        ?: previous?.host
                        ?: ""
                    printers[printerName] = PrinterProfile(
                        name = printerName,
                        host = host,
                        port = section.values["port"]?.toIntOrNull()
                            ?: section.values["moonraker_port"]?.toIntOrNull()
                            ?: previous?.port
                            ?: 7125,
                        apiKey = section.values["api_key"]
                            ?: section.values["moonraker_api_key"]
                            ?: previous?.apiKey
                            ?: "",
                    )
                }
                name.startsWith("preheat ", ignoreCase = true) -> {
                    val presetName = name.substringAfter(' ').trim()
                    if (presetName.isEmpty()) continue
                    val previous = preheat[presetName]
                    preheat[presetName] = PreheatPreset(
                        name = presetName,
                        bed = section.values["bed"]?.toDoubleOrNull()?.toInt()
                            ?: previous?.bed
                            ?: 0,
                        extruder = section.values["extruder"]?.toDoubleOrNull()?.toInt()
                            ?: previous?.extruder
                            ?: 0,
                    )
                }
                name.startsWith("menu ", ignoreCase = true) -> {
                    val entry = parseMenu(section, index) ?: continue
                    menus[entry.path] = entry
                }
            }
        }

        return AppConfig(
            main = main,
            printers = printers.values.toList(),
            preheat = preheat.values.toList(),
            menus = menus.values.toList(),
        )
    }

    private data class Section(
        val name: String,
        val values: LinkedHashMap<String, String>,
    )

    private fun currentDocumentKey(): String =
        runCatching { activeFile().canonicalPath }.getOrDefault(activeFile().absolutePath)

    private fun savedConfigText(text: String): String =
        text.lineSequence()
            .map { it.trimStart() }
            .filter { it.startsWith("#~#") }
            .map { it.removePrefix("#~#").trimStart() }
            .joinToString("\n")

    private fun collectSections(
        text: String,
        depth: Int,
        seen: MutableSet<String>,
    ): List<Section> {
        if (depth > 6) return emptyList()
        val local = parseSections(text)
        val result = mutableListOf<Section>()

        for (section in local) {
            if (!section.name.startsWith("include", ignoreCase = true)) continue
            val includeName = section.name.substringAfter(' ', "").trim()
            if (includeName.isEmpty()) continue
            val includeFile = File(activeDirectory(), includeName)
            if (!includeFile.isFile) continue
            val key = runCatching { includeFile.canonicalPath }
                .getOrDefault(includeFile.absolutePath)
            if (!seen.add(key)) continue
            val includeText = runCatching { includeFile.readText() }.getOrNull() ?: continue
            result += collectSections(includeText, depth + 1, seen)
        }
        result += local.filterNot { it.name.startsWith("include", ignoreCase = true) }
        return result
    }

    private fun parseSections(text: String): List<Section> {
        val sections = mutableListOf<Section>()
        var current: Section? = null
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) continue
            if (line.startsWith("[") && line.endsWith("]")) {
                val name = line.substring(1, line.length - 1).trim()
                current = Section(name, LinkedHashMap())
                sections += current
                continue
            }
            val section = current ?: continue
            val separator = line.indexOf('=').takeIf { it >= 0 } ?: line.indexOf(':')
            if (separator <= 0) continue
            val key = line.substring(0, separator).trim().lowercase(Locale.US)
            val value = line.substring(separator + 1).trim()
            if (key.isNotEmpty()) section.values[key] = value
        }
        return sections
    }

    private fun parseMenu(section: Section, order: Int): MenuEntry? {
        val path = section.name.substringAfter(' ', "").trim()
        val parts = path.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size < 2) return null
        if (!parts.first().equals("__main", ignoreCase = true)) return null
        val key = parts.last()
        val parent = parts.dropLast(1).joinToString(" ")
        val values = section.values
        val rawName = values["name"]?.trim().orEmpty()
        val name = cleanName(rawName).ifBlank { prettify(key) }
        val panel = values["panel"]?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("false", true) }
        val method = values["method"]?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("false", true) }
        return MenuEntry(
            key = key,
            path = parts.joinToString(" "),
            parent = parent,
            name = name,
            icon = values["icon"]?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("false", true) && !it.equals("none", true) },
            panel = panel,
            method = method,
            params = values["params"]?.trim().orEmpty().ifBlank { "{}" },
            enable = values["enable"]?.trim().orEmpty().ifBlank { "True" },
            confirm = values["confirm"]?.trim()?.takeIf { it.isNotEmpty() },
            style = values["style"]?.trim()?.takeIf { it.isNotEmpty() },
            order = order,
        )
    }

    private fun cleanName(value: String): String {
        if (value.isBlank()) return ""
        val gettext = Regex("""gettext\(\s*['"]([^'"]+)['"]\s*\)""")
            .find(value)
        if (gettext != null) return gettext.groupValues[1]
        return value.replace(Regex("""\{\{.*?\}\}"""), "").trim()
    }

    private fun prettify(value: String): String =
        value.replace('_', ' ').split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }

    fun defaultText(): String = """
        # KlipperPhone configuration
        # Syntax and options are compatible with KlipperPhone.conf:
        # https://github.com/KlipperScreen/KlipperScreen/blob/master/docs/Configuration.md
        #
        # [main]
        # printer: My Printer
        # font_size: medium        # small | medium | large | extralarge
        # 24htime: True
        # theme: material-dark    # material-dark | material-darker | material-light | z-bolt
        # language: en
        #
        # [printer My Printer]
        # moonraker_host: 192.168.1.100
        # moonraker_port: 7125
        # moonraker_api_key:
        #
        # [preheat PLA]
        # bed: 60
        # extruder: 195
        #
        # [menu __main my_macro]
        # name: My Macro
        # icon: custom-script
        # method: printer.gcode.script
        # params: {"script": "MY_MACRO"}
        #
        # [menu __main more tools]
        # name: Tools
        # icon: settings
        #
        # [menu __main more tools clean]
        # name: Clean Nozzle
        # icon: custom-script
        # method: printer.gcode.script
        # params: {"script": "CLEAN_NOZZLE"}
        #
        # [include extra.conf]
        [main]
    """.trimIndent() + "\n"
}

object StorageAccess {
    fun hasAccess(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Environment.isExternalStorageManager()
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
            context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        else -> true
    }

    fun needsRuntimePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT in Build.VERSION_CODES.M until Build.VERSION_CODES.R &&
            !hasAccess(context)
}
