package com.islambasics.app.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads app content from assets/content/duas.json and assets/content/topics.json.
 * Call [load] once (MainActivity does this); afterwards everything is in memory.
 */
object ContentRepository {

    var duas: List<Dua> = emptyList()
        private set
    var topics: List<Topic> = emptyList()
        private set
    private var duaMap: Map<String, Dua> = emptyMap()

    fun load(context: Context) {
        if (topics.isNotEmpty()) return
        val am = context.assets
        val duaJson = JSONObject(am.open("content/duas.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        val topicJson = JSONObject(am.open("content/topics.json").bufferedReader(Charsets.UTF_8).use { it.readText() })

        duas = duaJson.getJSONArray("duas").objects().map { parseDua(it) }
        duaMap = duas.associateBy { it.id }
        topics = topicJson.getJSONArray("topics").objects().map { parseTopic(it) }.sortedBy { it.order }
    }

    fun dua(id: String): Dua? = duaMap[id]
    fun topic(id: String): Topic? = topics.firstOrNull { it.id == id }
    fun duasFor(step: Step): List<Dua> = step.duaIds.mapNotNull { duaMap[it] }
    fun duasInCategory(category: String): List<Dua> = duas.filter { it.category == category }
    fun categories(): List<String> {
        val present = duas.map { it.category }.toSet()
        return Categories.ORDER.filter { it in present } + (present - Categories.ORDER.toSet()).sorted()
    }

    // ---------- parsing ----------

    private fun parseDua(o: JSONObject): Dua {
        val arabic = o.optString("arabic")
        val lines = o.optJSONArray("lines")?.objects()?.map {
            DuaLine(it.optString("arabic"), it.optString("translit"), it.optString("urdu"))
        }.orEmpty().ifEmpty {
            if (arabic.isNotBlank()) listOf(DuaLine(arabic, o.optString("translit"), o.optString("urdu"))) else emptyList()
        }
        return Dua(
            id = o.getString("id"),
            titleUr = o.optString("titleUr"),
            titleEn = o.optString("titleEn"),
            category = o.optString("category", "daily"),
            arabic = arabic,
            translit = o.optString("translit"),
            urdu = o.optString("urdu"),
            english = o.optString("english"),
            whenUr = o.optString("whenUr"),
            source = o.optString("source"),
            lines = lines,
            virtueUr = o.optString("virtueUr"),
            count = o.optInt("count", 0),
        )
    }

    private fun parseTopic(o: JSONObject): Topic {
        val steps = o.optJSONArray("steps")?.objects()?.map { s ->
            Step(
                titleUr = s.optString("titleUr"),
                titleEn = s.optString("titleEn"),
                pose = s.optString("pose", Poses.NONE),
                instructionUr = s.optString("instructionUr"),
                instructionEn = s.optString("instructionEn"),
                duaIds = s.optJSONArray("duaIds")?.strings().orEmpty(),
                repeatUr = s.optString("repeatUr"),
            )
        }.orEmpty()
        val table = o.optJSONObject("table")?.let { t ->
            InfoTable(
                headersUr = t.optJSONArray("headersUr")?.strings().orEmpty(),
                rows = t.optJSONArray("rows")?.let { rows ->
                    (0 until rows.length()).map { i -> rows.getJSONArray(i).strings() }
                }.orEmpty(),
            )
        }
        return Topic(
            id = o.getString("id"),
            order = o.optInt("order", 99),
            titleUr = o.optString("titleUr"),
            titleEn = o.optString("titleEn"),
            subtitleUr = o.optString("subtitleUr"),
            introUr = o.optString("introUr"),
            steps = steps,
            notesUr = o.optJSONArray("notesUr")?.strings().orEmpty(),
            table = table,
            source = o.optString("source"),
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }
}
