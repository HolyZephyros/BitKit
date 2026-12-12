package com.bitkit.app.core

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale

data class LocaleOption(
    val code: String,
    val nativeName: String
)

/**
 * Loads BitKit's shared 11-language flat JSON files synced directly from src/locales/*.json
 */
class BitKitI18n(private val context: Context) {
    companion object {
        val SUPPORTED_LOCALES = listOf(
            LocaleOption("tr", "Türkçe"),
            LocaleOption("en", "English"),
            LocaleOption("de", "Deutsch"),
            LocaleOption("es", "Español"),
            LocaleOption("fr", "Français"),
            LocaleOption("it", "Italiano"),
            LocaleOption("ja", "日本語"),
            LocaleOption("pl", "Polski"),
            LocaleOption("pt", "Português"),
            LocaleOption("ru", "Русский"),
            LocaleOption("zh", "中文")
        )

        fun defaultSystemLocale(): String {
            val sys = Locale.getDefault().language.lowercase(Locale.ROOT)
            return if (SUPPORTED_LOCALES.any { it.code == sys }) sys else "en"
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = mutableMapOf<String, Map<String, String>>()
    private var currentCode: String = "en"
    private var fallbackMap: Map<String, String> = emptyMap()
    private var currentMap: Map<String, String> = emptyMap()

    fun init(langCode: String) {
        fallbackMap = loadLocale("en")
        setLocale(langCode)
    }

    fun setLocale(langCode: String) {
        val code = if (SUPPORTED_LOCALES.any { it.code == langCode }) langCode else "en"
        currentCode = code
        currentMap = loadLocale(code)
    }

    fun currentLocale(): String = currentCode

    private fun loadLocale(code: String): Map<String, String> {
        cache[code]?.let { return it }
        return try {
            val raw = context.assets.open("locales/$code.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            val parsed = json.parseToJsonElement(raw) as? JsonObject ?: return emptyMap()
            val map = buildMap {
                for ((k, v) in parsed) {
                    val str = (v as? JsonPrimitive)?.contentOrNull
                    if (str != null) put(k, str)
                }
            }
            cache[code] = map
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun t(key: String, params: Map<String, Any?> = emptyMap()): String {
        var text = currentMap[key] ?: fallbackMap[key] ?: key
        if (params.isNotEmpty()) {
            for ((k, v) in params) {
                text = text.replace("{{$k}}", v?.toString().orEmpty())
            }
        }
        return text
    }
}
