package com.signkorean.adapters

import android.content.Context
import com.signkorean.core.*
import org.json.JSONArray
import org.json.JSONObject

class BundleCatalog(private val context: Context) : ContentCatalog {
    private val raw =
        JSONObject(context.assets.open("catalog.json").bufferedReader().use { it.readText() })
    private val locales = raw.getJSONObject("locales")
    override val languages =
        locales.keys().asSequence().sorted().associateWith {
            locales.getJSONObject(it).getString("languageName")
        }

    private fun JSONArray.strings() = (0 until length()).map { getString(it) }

    private fun JSONArray.floats() = (0 until length()).map { getDouble(it).toFloat() }

    override val cards =
        (0 until raw.getJSONArray("cards").length()).map { i ->
            val c = raw.getJSONArray("cards").getJSONObject(i)
            Card(
                c.getString("id"),
                c.getString("cat"),
                c.getString("korean"),
                c.getString("roman"),
                c.getString("level"),
                c.getString("photo"),
                c.getString("location"),
                c.getJSONArray("box").floats(),
                c.getInt("width"),
                c.getInt("height"),
            )
        }
    private val sourceQuestions = raw.getJSONArray("questions")
    override val questions =
        (0 until sourceQuestions.length()).map { parse(sourceQuestions.getJSONObject(it)) }

    private fun parse(q: JSONObject) =
        Question(
            q.getString("id"),
            q.getString("cardId"),
            q.getString("prompt"),
            q.getJSONArray("choices").let { a ->
                (0 until a.length()).map { i ->
                    a.getJSONObject(i).let { Choice(it.getString("id"), it.getString("text")) }
                }
            },
            q.getString("correctChoiceId"),
            q.getString("explanation"),
            q.getJSONObject("evidence").getJSONArray("region").floats(),
        )

    override fun cardText(id: String, locale: String): CardText {
        val text =
            locales
                .getJSONObject(locale.takeIf { locales.has(it) } ?: "en")
                .getJSONObject("cards")
                .getJSONObject(id)
        return CardText(text.getString("gloss"), text.getString("tip"), text.getString("location"))
    }

    override fun question(id: String, locale: String): Question {
        val original = questions.single { it.id == id }
        val translated =
            locales
                .getJSONObject(locale.takeIf { locales.has(it) } ?: "en")
                .getJSONObject("quiz")
                .getJSONObject(id)
        return original.copy(
            prompt = translated.getString("prompt"),
            explanation = translated.getString("explanation"),
            choices =
                original.choices.map {
                    it.copy(text = translated.getJSONObject("choices").getString(it.id))
                },
        )
    }

    override fun audio(korean: String) =
        raw.getJSONObject("audio").optString(korean).takeIf { it.isNotBlank() }

    @android.annotation.SuppressLint("DiscouragedApi")
    override fun text(key: String, locale: String): String {
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(java.util.Locale.forLanguageTag(locale))
        val localized = context.createConfigurationContext(config)
        val id = localized.resources.getIdentifier("ui_" + key, "string", context.packageName)
        check(id != 0) { "Missing UI key: $key" }
        return localized.getString(id)
    }

    init {
        require(cards.size == 180 && cards.map { it.id }.distinct().size == 180)
        require(questions.size == 50)
    }
}
