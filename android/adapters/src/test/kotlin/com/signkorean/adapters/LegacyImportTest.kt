package com.signkorean.adapters

import com.signkorean.core.*
import kotlin.test.*
import kotlinx.serialization.json.*
import org.junit.Test

class LegacyImportTest {
    private val ids =
        Json.parseToJsonElement(javaClass.getResource("/content-ids.json")!!.readText()).jsonObject
    private val catalog =
        object : ContentCatalog {
            override val languages = mapOf("en" to "English", "ja" to "日本語", "ko" to "한국어")
            override val cards =
                ids.getValue("cards").jsonArray.map {
                    Card(
                        it.jsonPrimitive.content,
                        "public",
                        "안내",
                        "",
                        "low",
                        "x.jpg",
                        "AI",
                        listOf(0f, 0f, 1f, 1f),
                        100,
                        100,
                    )
                }
            override val questions =
                ids.getValue("questions").jsonArray.map {
                    it.jsonObject.let { q ->
                        Question(
                            q.getValue("id").jsonPrimitive.content,
                            q.getValue("cardId").jsonPrimitive.content,
                            "Question",
                            q.getValue("choices").jsonArray.map {
                                it.jsonObject.let { a ->
                                    Choice(
                                        a.getValue("id").jsonPrimitive.content,
                                        a.getValue("text").jsonPrimitive.content,
                                    )
                                }
                            },
                            q.getValue("correct").jsonPrimitive.content,
                            "Explanation",
                            listOf(0f, 0f, 1f, 1f),
                        )
                    }
                }

            override fun cardText(id: String, locale: String) = CardText("Information", "Tip")

            override fun question(id: String, locale: String) = questions.single { it.id == id }

            override fun audio(korean: String): String? = null

            override fun text(key: String, locale: String) = key
        }

    @Test
    fun legacyObjectKeyOrderCannotBypassSemanticDuplicateDetection() {
        val raw = Json.parseToJsonElement(javaClass.getResource("/web-progress.json")!!.readText())
        fun reversed(element: JsonElement): JsonElement =
            when (element) {
                is JsonObject ->
                    JsonObject(
                        element.entries.reversed().associate { it.key to reversed(it.value) }
                    )
                is JsonArray -> JsonArray(element.map { reversed(it) })
                else -> element
            }
        assertEquals(
            WebProgressCodec.inspect(raw.toString().toByteArray(), catalog, 0).digest,
            WebProgressCodec.inspect(reversed(raw).toString().toByteArray(), catalog, 0).digest,
        )
    }

    @Test
    fun realJavascriptExportResumesLearningQuizAndUndo() {
        val file = javaClass.getResource("/web-progress.json")!!.readBytes()
        val p = WebProgressCodec.inspect(file, catalog, 0)
        val s = Transfer.apply(AppState(), p)
        assertEquals(2, s.learning!!.index)
        assertEquals(10, s.quizCount)
        assertEquals("ko", s.pendingLocale)
        assertEquals(2, s.legacyHints.size)
        assertNotNull(s.legacyEntitlement)
        assertTrue(s.settings.roman)
        assertEquals(1, s.quiz!!.index)
        assertEquals(
            listOf("choice_4", "choice_3", "choice_2", "choice_1"),
            s.quiz!!.choiceOrders.getValue("sq_1"),
        )
        val undone = Rules.undo(s)
        assertEquals(1, undone.learning!!.index)
        assertEquals("new", undone.progress.getValue("verified_8").status)
        assertEquals(s.quiz, undone.quiz)
    }

    @Test
    fun whitespaceAndExportTimeDoNotBypassRepeatImportDetection() {
        val file = javaClass.getResource("/web-progress.json")!!.readText()
        val a = WebProgressCodec.inspect(file.toByteArray(), catalog, 0)
        val b =
            WebProgressCodec.inspect(
                file.replace("2026-10-20T00:00:00Z", "2026-10-21T00:00:00Z").toByteArray(),
                catalog,
                0,
            )
        assertEquals(a.digest, b.digest)
    }

    @Test
    fun malformedNumbersUnknownIdsInvalidDatesAndDeepDataAreRejected() {
        val raw = javaClass.getResource("/web-progress.json")!!.readText()
        val bad =
            listOf(
                raw.replace("2026-10-21", "2026-02-30"),
                raw.replace("verified_8", "unknown"),
                raw.replace("\"known\": 1", "\"known\": -1"),
                raw.replace("\"choice_4\"", "\"choice_99\""),
                "[".repeat(34) + "0" + "]".repeat(34),
            )
        bad.forEach { assertFails { WebProgressCodec.inspect(it.toByteArray(), catalog, 0) } }
        assertFails { WebProgressCodec.inspect(byteArrayOf(0xc3.toByte(), 0x28), catalog, 0) }
    }
}
