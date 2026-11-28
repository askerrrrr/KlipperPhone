package com.ackep.klipperphone.data

import android.content.Context

data class PrinterSettings(
    val host: String = "",
    val port: Int = 7125,
    val apiKey: String = "",
    val demo: Boolean = false,
    val autoConnect: Boolean = true,
) {
    val baseUrl: String
        get() {
            val h = host.trim().trimEnd('/')
            if (h.startsWith("http://") || h.startsWith("https://")) return h
            return "http://$h:$port"
        }

    val isConfigured: Boolean get() = demo || host.isNotBlank()
    val display: String get() = if (demo) "Demo printer" else baseUrl
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("klipperphone", Context.MODE_PRIVATE)

    var settings: PrinterSettings
        get() = PrinterSettings(
            host = prefs.getString("host", "") ?: "",
            port = prefs.getInt("port", 7125),
            apiKey = prefs.getString("api_key", "") ?: "",
            demo = prefs.getBoolean("demo", false),
            autoConnect = prefs.getBoolean("auto_connect", true),
        )
        set(value) {
            prefs.edit()
                .putString("host", value.host)
                .putInt("port", value.port)
                .putString("api_key", value.apiKey)
                .putBoolean("demo", value.demo)
                .putBoolean("auto_connect", value.autoConnect)
                .apply()
        }

    var firstRun: Boolean
        get() = prefs.getBoolean("first_run", true)
        set(value) = prefs.edit().putBoolean("first_run", value).apply()

    var activePrinter: String
        get() = prefs.getString("active_printer", "") ?: ""
        set(value) = prefs.edit().putString("active_printer", value).apply()

    /** Print file browser sort key: "name" or "date". */
    var filesSort: String
        get() = prefs.getString("files_sort", "name") ?: "name"
        set(value) = prefs.edit().putString("files_sort", value).apply()

    /** Print file browser mode: true = list, false = tiles. */
    var filesListMode: Boolean
        get() = prefs.getBoolean("files_list_mode", true)
        set(value) = prefs.edit().putBoolean("files_list_mode", value).apply()
}
