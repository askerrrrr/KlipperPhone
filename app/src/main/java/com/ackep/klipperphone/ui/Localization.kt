package com.ackep.klipperphone.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Runtime localization based on the gettext catalogues shipped by the original
 * KlipperScreen project. Strings that have no translation fall back to English.
 */
object L10n {
    data class Language(val code: String, val name: String)

    private val nativeNames = mapOf(
        "ar" to "العربية",
        "bg" to "Български",
        "cs" to "Čeština",
        "da" to "Dansk",
        "de" to "Deutsch",
        "de_formal" to "Deutsch (höflich)",
        "en" to "English",
        "es" to "Español",
        "et" to "Eesti",
        "fa" to "فارسی",
        "fr" to "Français",
        "he" to "עברית",
        "hr" to "Hrvatski",
        "hu" to "Magyar",
        "it" to "Italiano",
        "ja" to "日本語",
        "ko" to "한국어",
        "lt" to "Lietuvių",
        "nl" to "Nederlands",
        "pl" to "Polski",
        "pt" to "Português",
        "pt_BR" to "Português (Brasil)",
        "sr" to "Srpski",
        "ru" to "Русский",
        "sk" to "Slovenčina",
        "sl" to "Slovenščina",
        "sv" to "Svenska",
        "tr" to "Türkçe",
        "uk" to "Українська",
        "vi" to "Tiếng Việt",
        "zh_CN" to "简体中文",
        "zh_TW" to "繁體中文",
    )

    val languageCodes = listOf(
        "en", "ar", "bg", "cs", "da", "de", "de_formal", "es", "et", "fa", "fr",
        "he", "hr", "hu", "it", "ja", "ko", "lt", "nl", "pl", "pt", "pt_BR",
        "sr", "ru", "sk", "sl", "sv", "tr", "uk", "vi", "zh_CN", "zh_TW",
    )

    private var loadedCode: String? = null
    private val overrides: Map<String, Map<String, String>> = mapOf(
        "ru" to mapOf(
            "Appearance" to "Внешний вид",
            "Display" to "Экран",
            "Behaviour" to "Поведение",
            "Printing" to "Печать",
            "Connection" to "Подключение",
            "Configuration" to "Конфигурация",
            "Mode" to "Режим",
            "About" to "О программе",
            "Theme" to "Тема",
            "Moonraker host" to "Хост Moonraker",
            "Configuration file" to "Файл конфигурации",
            "Demo mode" to "Демо-режим",
            "System language" to "Системный язык",
            "Close application" to "Закрыть приложение",
            "Close app" to "Закрыть приложение",
            "Edit" to "Изменить",
            "On" to "Вкл.",
            "Off" to "Выкл.",
            "Enable" to "Включить",
            "Disable" to "Отключить",
            "Switch" to "Сменить",
            "Close KlipperPhone? The printer will keep printing." to
                "Закрыть KlipperPhone? Принтер продолжит печать.",
            "Never" to "Никогда",
            "1 minute" to "1 минута",
            "2 minutes" to "2 минуты",
            "5 minutes" to "5 минут",
            "15 minutes" to "15 минут",
            "30 minutes" to "30 минут",
            "1 hour" to "1 час",
            "2 hours" to "2 часа",
            "4 hours" to "4 часа",
            "Print Status" to "Статус печати",
            "Multiprint" to "Мультипечать",
            "Preheat" to "Предварительный нагрев",
            "More" to "Ещё",
            "Thumbnail" to "Миниатюра",
            "Temp (°C)" to "Темп. (°C)",
            "Demo Printer" to "Демо-принтер",
            "Print Time" to "Время печати",
            "No fans found" to "Вентиляторы не найдены",
            "No LEDs found" to "LED-устройства не найдены",
            "No pins found" to "Пины не найдены",
            "No macros found" to "Макросы не найдены",
            "No gcode files found" to "Файлы G-code не найдены",
            "No notifications" to "Уведомлений нет",
            "No printers configured" to "Принтеры не настроены",
            "No update information available" to "Нет данных об обновлениях",
            "No bed mesh data" to "Нет данных карты стола",
            "Checking for updates, please wait..." to "Проверка обновлений, подождите...",
            "Not working or not configured" to "Не работает или не настроено",
            "Up To Date" to "Обновлено",
            "Invalid" to "Некорректно",
            "Recover" to "Восстановить",
            "Recover Hard" to "Жёсткое восстановление",
            "Recover Soft" to "Мягкое восстановление",
            "Full Update" to "Обновить всё",
            "Refresh" to "Обновить",
            "Set Velocity Limit" to "Ограничения скорости",
            "Max Acceleration" to "Макс. ускорение",
            "Minimum Cruise Ratio" to "Мин. крейсерское соотношение",
            "Max Velocity" to "Макс. скорость",
            "Square Corner Velocity" to "Скорость в углах",
            "No active print" to "Нет активной печати",
            "Uploaded" to "Загружен",
            "Klipper message" to "Сообщение Klipper",
            "Klipper state" to "Состояние Klipper",
            "Print" to "Печать",
            "attempt" to "попытка",
            "of" to "из",
            "connecting" to "подключение",
            "disconnected" to "отключено",
            "startup" to "запуск",
            "ready" to "готов",
            "shutdown" to "выключен",
            "error" to "ошибка",
        ),
    )

    private var translations by mutableStateOf<Map<String, String>>(emptyMap())

    fun apply(context: Context, requested: String) {
        val code = resolve(requested)
        if (loadedCode == code) return
        loadedCode = code
        translations = load(context, code)
    }

    fun tr(text: String): String {
        if (text.isBlank()) return text
        overrides[loadedCode]?.get(text)?.let { return it }
        translations[text]?.let { return it }
        if (text.startsWith("Connecting to ")) {
            val destination = text.removePrefix("Connecting to ")
            if (loadedCode == "ru") return "Подключение к $destination"
            val template = translations["Connecting to %s"]
            if (template != null) return template.replace("%s", destination)
        }
        if (loadedCode == "ru") {
            Regex("""^Unable to connect after (\d+) attempts\.$""").find(text)?.let {
                return "Не удалось подключиться после ${it.groupValues[1]} попыток."
            }
        }
        // Some KlipperScreen labels are built by concatenating two translated
        // pieces, for example "Screen Power Off Time" + " (Printing)".
        val group = Regex("""^(.*) \(([^()]*)\)$""").find(text)
        if (group != null) {
            val base = translations[group.groupValues[1]] ?: group.groupValues[1]
            val suffix = translations[group.groupValues[2]] ?: group.groupValues[2]
            if (base != group.groupValues[1] || suffix != group.groupValues[2]) {
                return "$base ($suffix)"
            }
        }
        return text
    }

    fun resolvedCode(requested: String): String = resolve(requested)

    fun options(): List<Pair<String, String>> {
        val list = mutableListOf("system_lang" to tr("System language"))
        for (code in languageCodes.sorted()) {
            val name = nativeNames[code] ?: code
            list += code to "$name ($code)"
        }
        return list
    }

    fun label(code: String): String {
        if (code == "system_lang") return tr("System language")
        val name = nativeNames[code] ?: code
        return "$name ($code)"
    }

    private fun resolve(requested: String): String {
        val normalized = requested.trim()
        if (normalized.isEmpty() || normalized == "system_lang") {
            return resolveSystemLanguage()
        }
        val alias = when (normalized) {
            "jp" -> "ja"
            "rs" -> "sr"
            else -> normalized
        }
        return alias.takeIf { it in languageCodes } ?: "en"
    }

    private fun resolveSystemLanguage(): String {
        val locale = Locale.getDefault()
        val language = locale.language.lowercase(Locale.US)
        val country = locale.country.uppercase(Locale.US)
        return when {
            language == "pt" && country == "BR" && "pt_BR" in languageCodes -> "pt_BR"
            language == "zh" && country in setOf("TW", "HK", "MO") -> "zh_TW"
            language == "zh" -> "zh_CN"
            language == "ja" -> "ja"
            language == "sr" -> "sr"
            language in languageCodes -> language
            else -> "en"
        }
    }

    private fun codeToTag(code: String): String = when (code) {
        "de_formal" -> "de"
        "pt_BR" -> "pt-BR"
        "zh_CN" -> "zh-CN"
        "zh_TW" -> "zh-TW"
        "ja" -> "ja"
        "sr" -> "sr"
        else -> code
    }

    private fun load(context: Context, code: String): Map<String, String> {
        if (code == "en") return emptyMap()
        return runCatching {
            context.assets.open("locales/$code.mo").use { stream ->
                parseMo(stream.readBytes())
            }
        }.getOrDefault(emptyMap())
    }

    /** Minimal reader for the GNU gettext binary MO format. */
    private fun parseMo(data: ByteArray): Map<String, String> {
        if (data.size < 20) return emptyMap()
        val magic = readInt(data, 0)
        val littleEndian = when (magic) {
            0x950412de.toInt() -> true
            0xde120495.toInt() -> false
            else -> return emptyMap()
        }
        fun intAt(offset: Int): Int {
            if (offset < 0 || offset + 4 > data.size) return 0
            return if (littleEndian) {
                (data[offset].toInt() and 0xff) or
                    ((data[offset + 1].toInt() and 0xff) shl 8) or
                    ((data[offset + 2].toInt() and 0xff) shl 16) or
                    ((data[offset + 3].toInt() and 0xff) shl 24)
            } else {
                (data[offset + 3].toInt() and 0xff) or
                    ((data[offset + 2].toInt() and 0xff) shl 8) or
                    ((data[offset + 1].toInt() and 0xff) shl 16) or
                    ((data[offset].toInt() and 0xff) shl 24)
            }
        }
        val count = intAt(8)
        val originalTable = intAt(12)
        val translationTable = intAt(16)
        if (count <= 0 || originalTable <= 0 || translationTable <= 0) return emptyMap()

        val result = HashMap<String, String>()
        for (index in 0 until count) {
            val idLength = intAt(originalTable + index * 8)
            val idOffset = intAt(originalTable + index * 8 + 4)
            val strLength = intAt(translationTable + index * 8)
            val strOffset = intAt(translationTable + index * 8 + 4)
            if (idLength <= 0 || strLength <= 0 ||
                idOffset < 0 || strOffset < 0 ||
                idOffset + idLength > data.size || strOffset + strLength > data.size
            ) {
                continue
            }
            val id = String(data, idOffset, idLength, Charsets.UTF_8)
            val value = String(data, strOffset, strLength, Charsets.UTF_8)
            // Skip the metadata header and plural/context variants.
            if (id.isEmpty() || "\u0004" in id) continue
            val singularId = id.substringBefore('\u0000')
            val singularValue = value.substringBefore('\u0000')
            if (singularId.isNotEmpty() && singularValue.isNotEmpty()) {
                result[singularId] = stripMarkup(singularValue)
            }
        }
        return result
    }

    private fun readInt(data: ByteArray, offset: Int): Int {
        if (offset + 4 > data.size) return 0
        return (data[offset].toInt() and 0xff) or
            ((data[offset + 1].toInt() and 0xff) shl 8) or
            ((data[offset + 2].toInt() and 0xff) shl 16) or
            ((data[offset + 3].toInt() and 0xff) shl 24)
    }

    private fun stripMarkup(value: String): String =
        value.replace(Regex("</?(?:b|i|u|big|small|span)[^>]*>"), "").trim()
}
