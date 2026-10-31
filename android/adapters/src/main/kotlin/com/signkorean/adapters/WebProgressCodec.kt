package com.signkorean.adapters

import com.signkorean.core.*
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.time.LocalDate
import kotlinx.serialization.json.*

object WebProgressCodec {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = false
    }
    private const val MAX = 1048576

    fun export(state: AppState, locale: String? = null): String =
        json.encodeToString(
            buildJsonObject {
                put("format", "sign-korean-progress-export")
                put("schemaVersion", 1)
                put("source", "android")
                put(
                    "nativeState",
                    json.encodeToJsonElement(
                        state.copy(
                            pendingLocale = locale ?: state.pendingLocale,
                            revision = 0,
                            receipts = emptyList(),
                            importDigests = emptyList(),
                            recovery = null,
                        )
                    ),
                )
            }
        )

    fun inspect(
        bytes: ByteArray,
        catalog: ContentCatalog,
        expectedRevision: Long,
    ): TransferPreview {
        require(bytes.size <= MAX)
        val raw =
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        StrictJsonKeys(raw).check()
        val root = json.parseToJsonElement(raw).jsonObject
        require(root["format"]?.jsonPrimitive?.content == "sign-korean-progress-export")
        require(root["schemaVersion"]?.jsonPrimitive?.int == 1)
        val native = root["nativeState"]
        val state =
            if (native != null) {
                require(root["source"]?.jsonPrimitive?.content == "android")
                StateJsonCodec.decodeElement(native)
            } else fromWeb(root)
        validate(state, catalog)
        val cleaned =
            state.copy(
                revision = 0,
                receipts = emptyList(),
                importDigests = emptyList(),
                recovery = null,
            )
        // Legacy compatibility fields contain JSON text; normalize their object keys as well.
        // Keep original imported metadata intact, using normalization only for the semantic digest.
        fun normalizedLegacy(value: String?): String? =
            value?.let { raw ->
                try {
                    StrictJsonKeys(raw).check()
                    json.parseToJsonElement(raw).canonical()
                } catch (_: Exception) {
                    raw
                }
            }
        val semantic =
            cleaned.copy(
                legacyEntitlement = normalizedLegacy(cleaned.legacyEntitlement),
                legacyLastResult = normalizedLegacy(cleaned.legacyLastResult),
            )
        val canonical = json.encodeToJsonElement(semantic).canonical()
        val digest =
            MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray()).joinToString("") {
                "%02x".format(it)
            }
        return TransferPreview(cleaned, digest, expectedRevision)
    }

    private fun JsonElement.canonical(): String =
        when (this) {
            is JsonObject ->
                entries
                    .sortedBy { it.key }
                    .joinToString(",", "{", "}") {
                        json.encodeToString(JsonPrimitive(it.key)) + ":" + it.value.canonical()
                    }
            is JsonArray -> joinToString(",", "[", "]") { it.canonical() }
            else -> toString()
        }

    private fun JsonObject.obj(key: String) = get(key)?.takeUnless { it is JsonNull }?.jsonObject

    private fun JsonObject.str(key: String, default: String = "") =
        get(key)?.takeUnless { it is JsonNull }?.jsonPrimitive?.content ?: default

    private fun JsonObject.int(key: String, default: Int = 0) =
        get(key)?.jsonPrimitive?.int ?: default

    private fun JsonObject.bool(key: String, default: Boolean = false) =
        get(key)?.jsonPrimitive?.boolean ?: default

    private fun JsonObject.strings(key: String) =
        get(key)?.jsonArray?.map { it.jsonPrimitive.content }

    private fun progress(p: JsonObject) =
        Progress(
            p.str("status", "new"),
            p.int("known"),
            p.int("practice"),
            p.int("streak"),
            p["date"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content,
            p["last"]?.jsonPrimitive?.long ?: 0,
        )

    private fun options(o: JsonObject?) =
        o?.let {
            SessionOptions(
                it.str("level", "low"),
                it.int("count", 10),
                it.strings("categories") ?: CATEGORIES,
            )
        } ?: SessionOptions()

    private fun fromWeb(root: JsonObject): AppState {
        val l = root.obj("learning") ?: JsonObject(emptyMap())
        val q = root.obj("quiz")
        require(q == null || q.int("schemaVersion") == 1)
        val session = l.obj("session")
        val learning =
            session?.let { s ->
                LearningSession(
                    ids = s.strings("ids") ?: error("ids missing"),
                    index = s.int("index"),
                    name = s.str("name", "Mixed signs"),
                    source = s.str("source", "home"),
                    actions =
                        s["actions"]?.jsonArray?.map { a ->
                            a.jsonObject.let {
                                LearningAction(
                                    it.str("id"),
                                    it.str("j"),
                                    it.obj("before")?.let(::progress),
                                )
                            }
                        } ?: emptyList(),
                    undo = s.bool("undo"),
                    options = options(s.obj("options")),
                )
            }
        val quiz =
            q?.obj("session")?.let { s ->
                QuizSession(
                    s.strings("questionIds") ?: error("questions missing"),
                    s.obj("choiceOrders")?.mapValues {
                        it.value.jsonArray.map { c -> c.jsonPrimitive.content }
                    } ?: emptyMap(),
                    s.int("index"),
                    s.obj("answers")?.mapValues { it.value.jsonObject.str("selectedChoiceId") }
                        ?: emptyMap(),
                    s.str("contentVersion", "1.0.0"),
                )
            }
        return AppState(
            quizCount = q?.int("count", 5) ?: 5,
            settings =
                Settings(
                    l.bool("onboard"),
                    l.strings("interests") ?: CATEGORIES,
                    l.bool("roman"),
                    options(l.obj("sessionOptions")),
                ),
            progress = l.obj("progress")?.mapValues { progress(it.value.jsonObject) } ?: emptyMap(),
            learning = learning,
            quiz = quiz,
            pendingLocale =
                root["uiLanguage"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content,
            legacyEntitlement = l["entitlement"]?.takeUnless { it is JsonNull }?.toString(),
            legacyLastResult = l["lastResult"]?.takeUnless { it is JsonNull }?.toString(),
            legacyHints = l.strings("hints") ?: emptyList(),
        )
    }

    fun validate(s: AppState, catalog: ContentCatalog) {
        require(s.schemaVersion == 4 && s.revision >= 0)
        val cards = catalog.cards.associateBy { it.id }
        val questions = catalog.questions.associateBy { it.id }
        require(s.quizCount in listOf(5, 10))
        require(
            s.settings.interests.isNotEmpty() &&
                s.settings.interests.distinct() == s.settings.interests &&
                s.settings.interests.all { it in CATEGORIES }
        )
        fun validOptions(o: SessionOptions) {
            require(
                o.count in listOf(10, 20, 30) &&
                    o.level in listOf("low", "medium", "high") &&
                    o.categories.isNotEmpty() &&
                    o.categories.distinct() == o.categories &&
                    o.categories.all { it in CATEGORIES }
            )
        }
        validOptions(s.settings.recent)
        fun validProgress(p: Progress) {
            require(
                p.status in listOf("new", "practice", "learned") &&
                    listOf(p.known, p.practice, p.streak).all { it in 0..1000000 } &&
                    p.last >= 0
            )
            p.date?.let { require(LocalDate.parse(it).toString() == it) }
        }
        require(s.progress.keys.all { it in cards })
        s.progress.values.forEach(::validProgress)
        listOfNotNull(s.learning, s.lastResult).forEach { l ->
            require(
                l.ids.isNotEmpty() &&
                    l.ids.size <=
                        (if (l.source in listOf("review", "record_review")) cards.size else 30) &&
                    l.ids.distinct() == l.ids &&
                    l.ids.all { it in cards } &&
                    l.index in 0..l.ids.size &&
                    l.actions.size == l.index
            )
            validOptions(l.options)
            require(l.actions.map { it.id } == l.ids.take(l.index))
            l.actions.forEach {
                require(it.j in listOf("known", "practice"))
                it.before?.let(::validProgress)
            }
            require(!l.undo || l.actions.isNotEmpty())
        }
        s.quiz?.let { q ->
            require(
                q.contentVersion == "1.0.0" &&
                    q.questionIds.size in listOf(5, 10) &&
                    q.questionIds.distinct() == q.questionIds &&
                    q.questionIds.all { it in questions } &&
                    q.index in 0..q.questionIds.size
            )
            require(
                q.choiceOrders.keys == q.questionIds.toSet() &&
                    q.answers.keys.all { it in q.questionIds }
            )
            q.questionIds.forEachIndexed { i, id ->
                val choices = questions.getValue(id).choices.map { it.id }.toSet()
                require(q.choiceOrders[id]?.toSet() == choices && q.choiceOrders[id]?.size == 4)
                require((i >= q.index || id in q.answers) && (i <= q.index || id !in q.answers))
                q.answers[id]?.let { require(it in choices) }
            }
        }
        require(
            s.speedReadingSettings.count in listOf(5, 10) &&
                s.speedReadingSettings.exposureMs in listOf(1000, 3000, 5000)
        )
        s.speedReading?.let { speed ->
            require(
                speed.cardIds.size in listOf(5, 10) &&
                    speed.cardIds.distinct() == speed.cardIds &&
                    speed.cardIds.all { it in cards } &&
                    speed.index in 0..speed.cardIds.size &&
                    speed.exposureMs in listOf(1000, 3000, 5000) &&
                    speed.choiceOrders.keys == speed.cardIds.toSet() &&
                    speed.answers.keys.all { it in speed.cardIds }
            )
            speed.cardIds.forEachIndexed { index, id ->
                val choices = speed.choiceOrders.getValue(id)
                require(
                    choices.size == 4 &&
                        choices.distinct() == choices &&
                        id in choices &&
                        choices.all { it in cards } &&
                        choices.map { cards.getValue(it).korean }.distinct().size == 4
                )
                require((index >= speed.index || id in speed.answers) && (index <= speed.index || id !in speed.answers))
                speed.answers[id]?.let { answer ->
                    require(answer.selectedCardId in choices && answer.responseMs >= 0)
                }
            }
        }
        require(s.pendingLocale == null || s.pendingLocale in catalog.languages.keys)
    }
}

/** Detect duplicate keys and cap recursion before parsing untrusted imported JSON. */
private class StrictJsonKeys(private val source: String) {
    private var i = 0

    fun check() {
        value(0)
        space()
        require(i == source.length)
    }

    private fun space() {
        while (i < source.length && source[i] in " \t\n\r") i++
    }

    private fun take(c: Char) {
        space()
        require(i < source.length && source[i++] == c)
    }

    private fun string(): String {
        space()
        val start = i
        take('"')
        while (i < source.length) {
            val c = source[i++]
            if (c == '\\') {
                require(i < source.length)
                i++
            } else if (c == '"')
                return Json.parseToJsonElement(source.substring(start, i)).jsonPrimitive.content
        }
        error("Unterminated string")
    }

    private fun value(depth: Int) {
        require(depth <= 32)
        space()
        require(i < source.length)
        when (source[i]) {
            '{' -> {
                i++
                space()
                val keys = mutableSetOf<String>()
                if (i < source.length && source[i] == '}') {
                    i++
                    return
                }
                while (true) {
                    val key = string()
                    require(keys.add(key))
                    take(':')
                    value(depth + 1)
                    space()
                    if (i < source.length && source[i] == '}') {
                        i++
                        break
                    }
                    take(',')
                }
            }
            '[' -> {
                i++
                space()
                var count = 0
                if (i < source.length && source[i] == ']') {
                    i++
                    return
                }
                while (true) {
                    require(++count <= 10000)
                    value(depth + 1)
                    space()
                    if (i < source.length && source[i] == ']') {
                        i++
                        break
                    }
                    take(',')
                }
            }
            '"' -> string()
            else -> {
                val start = i
                while (i < source.length && source[i] !in ",]} \t\n\r") i++
                require(i > start)
            }
        }
    }
}
