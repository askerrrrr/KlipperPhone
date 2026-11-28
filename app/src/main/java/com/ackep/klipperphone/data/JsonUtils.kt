package com.ackep.klipperphone.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

fun JsonObject.numOr(key: String, default: Double = 0.0): Double =
    this[key]?.let { (it as? JsonPrimitive)?.doubleOrNull } ?: default

fun JsonObject.num(key: String): Double? = this[key]?.let { (it as? JsonPrimitive)?.doubleOrNull }

fun JsonObject.intOr(key: String, default: Int = 0): Int =
    this[key]?.let { (it as? JsonPrimitive)?.intOrNull } ?: default

fun JsonObject.int(key: String): Int? = this[key]?.let { (it as? JsonPrimitive)?.intOrNull }

fun JsonObject.str(key: String, default: String = ""): String =
    this[key]?.let { (it as? JsonPrimitive)?.content } ?: default

fun JsonObject.strOrNull(key: String): String? =
    this[key]?.let { (it as? JsonPrimitive)?.content }

fun JsonObject.boolOr(key: String, default: Boolean = false): Boolean =
    this[key]?.let { (it as? JsonPrimitive)?.booleanOrNull } ?: default

fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray

fun JsonArray?.doubles(): List<Double> =
    this?.mapNotNull { (it as? JsonPrimitive)?.doubleOrNull } ?: emptyList()

fun JsonElement?.asObj(): JsonObject? = this as? JsonObject

fun JsonElement?.asArr(): JsonArray? = this as? JsonArray

fun JsonObject.mergeWith(update: JsonObject): JsonObject {
    val result = LinkedHashMap<String, JsonElement>(this)
    for ((key, value) in update) {
        val old = result[key]
        result[key] = if (old is JsonObject && value is JsonObject) old.mergeWith(value) else value
    }
    return JsonObject(result)
}
