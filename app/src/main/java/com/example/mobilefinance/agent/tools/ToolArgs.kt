package com.example.mobilefinance.agent.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.text.SimpleDateFormat
import java.util.Locale

internal object ToolArgs {
    val CATEGORIES = listOf("FOOD", "TRANSPORT", "BILLS", "SHOPPING", "FUN", "HEALTH", "TRAVEL", "GOALS", "MORE")
    val TYPES = listOf("EXPENSE", "INCOME")

    private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun JsonObject.optString(key: String): String? {
        val value = this[key] ?: return null
        if (value is JsonNull) return null
        val content = (value as? JsonPrimitive)?.contentOrNull?.trim()
        return content?.takeIf { it.isNotEmpty() }
    }

    fun JsonObject.requireString(key: String): String =
        optString(key) ?: throw ToolArgumentException("'$key' is required.")

    fun JsonObject.optDouble(key: String): Double? {
        val value = this[key] ?: return null
        if (value is JsonNull) return null
        val primitive = value as? JsonPrimitive
            ?: throw ToolArgumentException("'$key' must be a number.")
        return primitive.doubleOrNull ?: primitive.contentOrNull?.toDoubleOrNull()
            ?: throw ToolArgumentException("'$key' must be a number.")
    }

    fun JsonObject.requirePositiveAmount(key: String): Double {
        val amount = optDouble(key) ?: throw ToolArgumentException("'$key' is required.")
        return positive(key, amount)
    }

    fun positive(key: String, amount: Double): Double {
        if (amount.isNaN() || amount <= 0.0) throw ToolArgumentException("'$key' must be greater than 0.")
        return amount
    }

    fun JsonObject.optLong(key: String): Long? {
        val value = this[key] ?: return null
        if (value is JsonNull) return null
        val primitive = value as? JsonPrimitive
            ?: throw ToolArgumentException("'$key' must be a whole number.")
        return primitive.longOrNull
            ?: primitive.doubleOrNull?.takeIf { it % 1.0 == 0.0 }?.toLong()
            ?: primitive.contentOrNull?.toLongOrNull()
            ?: throw ToolArgumentException("'$key' must be a whole number.")
    }

    fun JsonObject.requireLong(key: String): Long =
        optLong(key) ?: throw ToolArgumentException("'$key' is required.")

    fun JsonObject.optEnum(key: String, allowed: List<String>): String? {
        val raw = optString(key) ?: return null
        val upper = raw.uppercase(Locale.US)
        if (upper !in allowed) {
            throw ToolArgumentException("'$key' must be one of ${allowed.joinToString()}, got '$raw'.")
        }
        return upper
    }

    fun JsonObject.requireEnum(key: String, allowed: List<String>): String =
        optEnum(key, allowed) ?: throw ToolArgumentException("'$key' is required (one of ${allowed.joinToString()}).")

    fun JsonObject.optDate(key: String): String? {
        val raw = optString(key) ?: return null
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val ok = raw.length == 10 && runCatching { format.parse(raw) }.getOrNull() != null
        if (!ok) throw ToolArgumentException("'$key' must be a date in YYYY-MM-DD format, got '$raw'.")
        return raw
    }

    fun JsonObject.optTime(key: String): String? {
        val raw = optString(key) ?: return null
        if (!TIME_REGEX.matches(raw)) throw ToolArgumentException("'$key' must be a time in HH:mm format, got '$raw'.")
        return raw
    }

    fun money(amount: Double): String = String.format(Locale.US, "%.2f", amount)

    fun schema(required: List<String> = emptyList(), properties: JsonObjectBuilder.() -> Unit): JsonObject =
        buildJsonObject {
            put("type", "object")
            putJsonObject("properties", properties)
            if (required.isNotEmpty()) putJsonArray("required") { required.forEach { add(JsonPrimitive(it)) } }
        }

    fun JsonObjectBuilder.prop(name: String, type: String, description: String, enum: List<String>? = null) {
        putJsonObject(name) {
            put("type", type)
            put("description", description)
            if (enum != null) put("enum", JsonArray(enum.map(::JsonPrimitive)))
        }
    }
}
