package com.signkorean.adapters

import com.signkorean.core.AppState
import kotlinx.serialization.json.*

/** v1 prototype string backups are upgraded without deleting or overwriting the source row. */
internal object StateJsonCodec {
    private val json = Json { encodeDefaults = true }

    fun decode(payload: String) = decodeElement(json.parseToJsonElement(payload))

    fun decodeElement(element: JsonElement): AppState =
        json.decodeFromJsonElement(migrate(element, 0))

    private fun migrate(element: JsonElement, depth: Int): JsonObject {
        require(depth <= 2)
        val raw = element.jsonObject
        val version = raw["schemaVersion"]?.jsonPrimitive?.int ?: 1
        require(version in 1..2) { "Unsupported saved state schema" }
        val recovery = raw["recovery"]
        val fixed =
            when {
                recovery == null || recovery is JsonNull -> JsonNull
                version == 1 && recovery is JsonPrimitive ->
                    buildJsonObject {
                        put("state", migrate(json.parseToJsonElement(recovery.content), depth + 1))
                    }
                recovery is JsonObject ->
                    buildJsonObject { put("state", migrate(recovery.getValue("state"), depth + 1)) }
                else -> error("Unsupported recovery snapshot")
            }
        return JsonObject(raw + mapOf("schemaVersion" to JsonPrimitive(2), "recovery" to fixed))
    }
}
