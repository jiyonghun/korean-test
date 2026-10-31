package com.signkorean.adapters

import com.signkorean.core.*
import kotlin.test.*
import org.junit.Test

class TransferTest {
    private val catalog =
        object : ContentCatalog {
            override val languages = mapOf("en" to "English", "ja" to "日本語", "ko" to "한국어")
            override val cards =
                listOf(
                    Card(
                        "a",
                        "public",
                        "안내",
                        "",
                        "low",
                        "a.jpg",
                        "AI",
                        listOf(0f, 0f, 1f, 1f),
                        100,
                        100,
                    )
                )
            override val questions = emptyList<Question>()

            override fun cardText(id: String, locale: String) = CardText("Information", "Tip")

            override fun question(id: String, locale: String): Question = error("unused")

            override fun audio(korean: String): String? = null

            override fun text(key: String, locale: String) = key
        }

    @Test
    fun fullReviewRoundTripsBeyondThirtyButLearningLimitRemainsBounded() {
        val cards = (1..35).map { catalog.cards.first().copy(id = "verified_$it") }
        val content = object : ContentCatalog by catalog { override val cards = cards }
        val session = LearningSession(ids = cards.map { it.id }, source = "review")
        val state = AppState(learning = session)
        val preview = WebProgressCodec.inspect(WebProgressCodec.export(state).toByteArray(), content, 0)
        assertEquals(session, preview.state.learning)
        assertFails { WebProgressCodec.validate(state.copy(learning = session.copy(source = "home")), content) }
        assertFails { WebProgressCodec.validate(state.copy(learning = session.copy(ids = session.ids + "unknown")), content) }
    }

    @Test
    fun appLanguageIsExportedAndRecoveryRestoresPreviousLocale() {
        val bytes = WebProgressCodec.export(AppState(), "ja").toByteArray()
        val preview = WebProgressCodec.inspect(bytes, catalog, 0)
        assertEquals("ja", preview.state.pendingLocale)
        val imported = Transfer.apply(AppState(), preview, "en")
        assertEquals("en", Transfer.restore(imported).pendingLocale)
    }

    @Test
    fun nativeRoundTripIsAtomicAndRecoverable() {
        val imported =
            AppState(
                progress = mapOf("a" to Progress(status = "practice", practice = 1)),
                settings = Settings(onboard = true, roman = true),
            )
        val before = AppState(revision = 9)
        val preview =
            WebProgressCodec.inspect(WebProgressCodec.export(imported).toByteArray(), catalog, 9)
        val after = Transfer.apply(before, preview)
        assertEquals(imported.progress, after.progress)
        assertNotNull(after.recovery)
        assertEquals(before.progress, Transfer.restore(after).progress)
        assertFailsWith<IllegalArgumentException> { Transfer.apply(after, preview) }
        assertFailsWith<RevisionConflict> { Transfer.apply(before.copy(revision = 10), preview) }
    }

    @Test
    fun rejectsDuplicateKeysOversizeMalformedAndUnknownCards() {
        for (s in listOf("{\"x\":1,\"x\":2}", "{", "null")) assertFails {
            WebProgressCodec.inspect(s.toByteArray(), catalog, 0)
        }
        assertFails { WebProgressCodec.inspect(ByteArray(1048577), catalog, 0) }
        assertFails {
            WebProgressCodec.inspect(
                WebProgressCodec.export(AppState(progress = mapOf("unknown" to Progress())))
                    .toByteArray(),
                catalog,
                0,
            )
        }
    }
}
