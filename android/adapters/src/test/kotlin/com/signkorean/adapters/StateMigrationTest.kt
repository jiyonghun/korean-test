package com.signkorean.adapters

import com.signkorean.core.*
import kotlin.test.*
import kotlinx.serialization.json.*
import org.junit.Test

class StateMigrationTest {
    @Test
    fun oldStringRecoveryIsUpgradedWithoutLosingProgress() {
        val json = Json { encodeDefaults = true }
        val oldBackup =
            json.encodeToJsonElement(
                AppState(
                    schemaVersion = 1,
                    progress = mapOf("a" to Progress(status = "practice", practice = 2)),
                )
            )
        val old =
            JsonObject(
                json.encodeToJsonElement(AppState(schemaVersion = 1, revision = 8)).jsonObject +
                    mapOf("recovery" to JsonPrimitive(oldBackup.toString()))
            )
        val upgraded = StateJsonCodec.decode(old.toString())
        assertEquals(4, upgraded.schemaVersion)
        assertEquals(8, upgraded.revision)
        assertEquals(4, upgraded.recovery!!.state.schemaVersion)
        assertEquals(SpeedReadingSettings(), upgraded.speedReadingSettings)
        assertNull(upgraded.speedReading)
        assertEquals(2, upgraded.recovery!!.state.progress.getValue("a").practice)
    }

    @Test
    fun unknownSchemaAndNestedBackupsAreRejected() {
        assertFails { StateJsonCodec.decode("{\"schemaVersion\":99}") }
        var nested = "{}"
        repeat(5) {
            nested = "{\"schemaVersion\":1,\"recovery\":" + JsonPrimitive(nested).toString() + "}"
        }
        assertFails { StateJsonCodec.decode(nested) }
    }
}
