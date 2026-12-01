package io.github.kost0806.taskdispenser.app.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/** core 의 @Serializable 문서(DrawState 등) ↔ Firestore(Android) 지도 사이를 오간다. */
fun JsonElement.toFirestore(): Any? = when (this) {
    is JsonNull -> null
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null -> longOrNull
        else -> content.toDoubleOrNull()
    }
    is JsonObject -> mapValues { it.value.toFirestore() }
    is JsonArray -> map { it.toFirestore() }
}

fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is String -> JsonPrimitive(this)
    is Boolean -> JsonPrimitive(this)
    is Int -> JsonPrimitive(toLong())
    is Long -> JsonPrimitive(this)
    is Double -> if (this % 1.0 == 0.0) JsonPrimitive(toLong()) else JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is Map<*, *> -> JsonObject(entries.associate { it.key.toString() to it.value.toJsonElement() })
    is List<*> -> JsonArray(map { it.toJsonElement() })
    else -> JsonPrimitive(toString())
}
