package com.islambasics.app.core

/** One short chunk of a dua, used for line-by-line memorisation. */
data class DuaLine(
    val arabic: String,
    val translit: String,
    val urdu: String,
)

data class Dua(
    val id: String,
    val titleUr: String,
    val titleEn: String,
    /** namaz | janaza | eid | wudu | ghusl | kalima | daily */
    val category: String,
    val arabic: String,
    val translit: String,
    val urdu: String,
    val english: String,
    val whenUr: String,
    val source: String,
    val lines: List<DuaLine>,
    /** Virtue / fazilat in Urdu (mainly for tasbeeh). */
    val virtueUr: String = "",
    /** Suggested tasbeeh count (0 = not a tasbeeh). */
    val count: Int = 0,
) {
    /** Some entries (e.g. niyyah) are only Urdu wording with no Arabic text. */
    val hasArabic: Boolean get() = arabic.isNotBlank()
}

data class Step(
    val titleUr: String,
    val titleEn: String,
    /** One of [Poses.ALL]. Drives the animated figure. */
    val pose: String,
    val instructionUr: String,
    val instructionEn: String,
    val duaIds: List<String>,
    val repeatUr: String,
)

data class InfoTable(
    val headersUr: List<String>,
    val rows: List<List<String>>,
)

data class Topic(
    val id: String,
    val order: Int,
    val titleUr: String,
    val titleEn: String,
    val subtitleUr: String,
    val introUr: String,
    val steps: List<Step>,
    val notesUr: List<String>,
    val table: InfoTable?,
    val source: String,
)

object Categories {
    val ORDER = listOf("tasbeeh", "namaz", "janaza", "eid", "wudu", "ghusl", "roza", "hajj", "kalima", "daily")
    fun titleUr(category: String): String = when (category) {
        "namaz" -> "نماز"
        "janaza" -> "نمازِ جنازہ"
        "eid" -> "عید"
        "wudu" -> "وضو"
        "ghusl" -> "غسل"
        "kalima" -> "کلمے"
        "daily" -> "روزمرہ دعائیں"
        "tasbeeh" -> "تسبیحات"
        "roza" -> "روزہ"
        "hajj" -> "حج و عمرہ"
        else -> category
    }
}
