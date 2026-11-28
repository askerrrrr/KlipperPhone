package com.ackep.klipperphone

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.ackep.klipperphone.data.AppConfig
import com.ackep.klipperphone.data.ConfigStore
import com.ackep.klipperphone.data.MenuEntry
import com.ackep.klipperphone.data.PrinterProfile
import com.ackep.klipperphone.data.PrinterRepository
import com.ackep.klipperphone.data.PrinterSettings
import com.ackep.klipperphone.data.SettingsStore
import com.ackep.klipperphone.data.str
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

data class Screen(
    val id: String,
    val title: String = "",
    val arg: String? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val configStore = ConfigStore(application)

    private val initialConfig = configStore.load()
    private val _config = MutableStateFlow(initialConfig)
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    val repository = PrinterRepository(application)
    val state = repository.state

    private val initialSettings = resolveSettings(initialConfig)
    private val startupShowsPrinterSelect =
        !initialSettings.demo && initialConfig.printers.size > 1
    private val _stack = MutableStateFlow(
        when {
            startupShowsPrinterSelect -> listOf(Screen("printers"))
            initialSettings.isConfigured -> listOf(Screen("main"))
            else -> listOf(Screen("connect"))
        }
    )
    val stack: StateFlow<List<Screen>> = _stack.asStateFlow()

    private val _keypadHeater = MutableStateFlow<String?>(null)
    val keypadHeater: StateFlow<String?> = _keypadHeater.asStateFlow()

    private val _hiddenGraphHeaters = MutableStateFlow<Set<String>>(emptySet())
    val hiddenGraphHeaters: StateFlow<Set<String>> = _hiddenGraphHeaters.asStateFlow()

    private val _filesListMode = MutableStateFlow(settingsStore.filesListMode)
    val filesListMode: StateFlow<Boolean> = _filesListMode.asStateFlow()

    private val _filesSort = MutableStateFlow(settingsStore.filesSort)
    val filesSort: StateFlow<String> = _filesSort.asStateFlow()

    init {
        if (initialSettings.isConfigured && !startupShowsPrinterSelect) {
            repository.connect(initialSettings)
        }
    }

    val currentSettings: PrinterSettings get() = repository.currentSettings
    val currentScreen: Screen get() = _stack.value.last()
    val configPath: String get() = configStore.displayPath()
    val printers: List<PrinterProfile> get() = _config.value.printers
    val hasMultiplePrinters: Boolean get() = _config.value.printers.size > 1

    val activePrinterName: String
        get() {
            val settings = repository.currentSettings
            if (settings.demo) return "Demo printer"
            return _config.value.printers.firstOrNull {
                it.host == settings.host && it.port == settings.port
            }?.name ?: settings.host
        }

    private fun resolveSettings(config: AppConfig): PrinterSettings {
        val prefs = settingsStore.settings
        if (prefs.demo) return prefs.copy(demo = true)
        if (config.printers.isNotEmpty()) {
            val saved = settingsStore.activePrinter
            val configured = config.configuredPrinterName
            val selected = listOf(saved, configured)
                .firstOrNull { candidate ->
                    candidate != null && config.printers.any { it.name == candidate }
                }
                ?: config.printers.first().name
            settingsStore.activePrinter = selected
            val profile = config.printers.first { it.name == selected }
            return prefs.copy(
                host = profile.host,
                port = profile.port,
                apiKey = profile.apiKey,
                demo = false,
            )
        }
        return prefs
    }

    fun connect(settings: PrinterSettings) {
        _keypadHeater.value = null
        repository.connect(settings)
        _stack.value = listOf(Screen("main"))
    }

    fun connectToPrinter(name: String) {
        val profile = _config.value.printers.firstOrNull { it.name == name } ?: return
        settingsStore.activePrinter = name
        val settings = settingsStore.settings.copy(
            host = profile.host,
            port = profile.port,
            apiKey = profile.apiKey,
            demo = false,
        )
        connect(settings)
    }

    fun reconnect() {
        repository.connect(repository.currentSettings)
    }

    fun configText(): String = configStore.read()

    fun defaultConfigText(): String = configStore.defaultText()

    fun configEditUri(): Uri? = configStore.editUri()

    fun reloadConfig(): String? = applyParsed(configStore.load())

    fun resetConfig(): String? {
        val text = configStore.reset()
        return applyParsed(configStore.parse(text))
    }

    fun importConfig(text: String): String? = applyConfig(text)

    /**
     * Persists one or more `[main]` options from the Settings panel. Only the
     * affected keys are rewritten, so comments and printer sections are kept.
     */
    fun updateMain(values: Map<String, String>): String? = runCatching {
        val text = configStore.updateMain(values)
        applyParsed(configStore.parse(text))
    }.getOrElse { it.message ?: "Unable to save configuration" }

    /**
     * Parses and applies the configuration text. Returns an error message, or
     * null on success. Printer connection is restarted only if the active
     * endpoint changed.
     */
    fun applyConfig(text: String): String? {
        val result = configStore.save(text)
        result.onFailure { return it.message ?: "Unable to save configuration" }
        return applyParsed(result.getOrThrow())
    }

    private fun applyParsed(newConfig: AppConfig): String? {
        val previous = repository.currentSettings
        _config.value = newConfig.copy(revision = _config.value.revision + 1)
        val newSettings = resolveSettings(newConfig)
        if (newSettings.isConfigured &&
            (newSettings.host != previous.host ||
                newSettings.port != previous.port ||
                newSettings.apiKey != previous.apiKey ||
                newSettings.demo != previous.demo)
        ) {
            repository.connect(newSettings)
            _stack.value = listOf(Screen("main"))
        } else if (!newSettings.isConfigured && previous.isConfigured) {
            repository.disconnect()
            _stack.value = listOf(Screen("connect"))
        }
        return null
    }

    fun navigate(id: String, title: String = "", arg: String? = null) {
        _stack.value = _stack.value + Screen(id, title, arg)
    }

    fun replace(id: String, title: String = "", arg: String? = null) {
        _stack.value = _stack.value.dropLast(1) + Screen(id, title, arg)
    }

    /** Returns true when the back event was consumed. */
    fun back(): Boolean {
        if (_keypadHeater.value != null) {
            _keypadHeater.value = null
            return true
        }
        if (_stack.value.size > 1) {
            _stack.value = _stack.value.dropLast(1)
            return true
        }
        return false
    }

    fun home() {
        _keypadHeater.value = null
        // KlipperScreen's Home closes every panel above the first one. During
        // printing the first panel is Print Status; after returning to the
        // main menu it is Main Menu again.
        val root = _stack.value.firstOrNull() ?: Screen("main")
        _stack.value = listOf(root)
    }

    /** Print Status becomes the root panel when a print starts, as in KlipperScreen. */
    fun showPrintStatus() {
        _keypadHeater.value = null
        _stack.value = listOf(Screen("job_status"))
    }

    /** The explicit Main Menu button must leave the completed job screen. */
    fun mainMenu() {
        _keypadHeater.value = null
        _stack.value = listOf(Screen("main"))
    }

    fun openKeypad(heaterId: String) {
        _keypadHeater.value = heaterId
    }

    fun closeKeypad() {
        _keypadHeater.value = null
    }

    /** Toggles whether a heater/sensor is drawn on the temperature graph. */
    fun toggleGraphHeater(id: String) {
        val current = _hiddenGraphHeaters.value
        _hiddenGraphHeaters.value = if (id in current) current - id else current + id
    }

    /** Switches the Print panel between list and tile views. */
    fun toggleFilesListMode() {
        val next = !_filesListMode.value
        _filesListMode.value = next
        settingsStore.filesListMode = next
    }

    /** Changes and persists the Print panel sort order. */
    fun setFilesSort(sort: String) {
        _filesSort.value = sort
        settingsStore.filesSort = sort
    }

    fun requestFiles() = repository.requestFiles()

    fun clearMessage() = repository.clearDisplayMessage()

    fun runMenuEntry(entry: MenuEntry) {
        val method = entry.method ?: return
        if (method.equals("ks_confirm_save", ignoreCase = true)) {
            repository.sendScript("SAVE_CONFIG")
            return
        }
        val params = runCatching {
            Json.parseToJsonElement(entry.params) as? JsonObject
        }.getOrNull()
        if (method == "printer.gcode.script") {
            val script = params?.str("script")
                ?: entry.params.takeIf { it.isNotBlank() && it != "{}" }
            if (!script.isNullOrBlank()) repository.sendScript(script)
        } else {
            repository.callMethod(method, params)
        }
    }

    override fun onCleared() {
        repository.shutdown()
        super.onCleared()
    }
}
