package com.myschedule.app.domain

import com.myschedule.app.data.Lesson

private val rules: List<Pair<List<String>, String>> = listOf(
    listOf("алгебр", "математ") to "➗",
    listOf("геометр") to "📐",
    listOf("русск") to "📝",
    listOf("литератур", "чтени") to "📖",
    listOf("англ", "english") to "🇬🇧",
    listOf("немец") to "🇩🇪",
    listOf("француз") to "🇫🇷",
    listOf("физик") to "⚛️",
    listOf("хими") to "🧪",
    listOf("биолог") to "🧬",
    listOf("географ") to "🌍",
    listOf("истори") to "🏛️",
    listOf("общество", "право") to "⚖️",
    listOf("информат") to "💻",
    listOf("физкульт", "физ-ра", "спорт") to "🏃",
    listOf("музык") to "🎵",
    listOf("изо", "рисован", "искусств") to "🎨",
    listOf("технолог", "труд") to "🛠️",
    listOf("обж") to "🛟",
    listOf("астроном") to "🔭",
    listOf("эконом") to "💰",
    listOf("классный", "кураторск") to "💬",
)

/** Подбирает эмодзи по названию предмета. */
fun iconFor(subject: String): String {
    val s = subject.lowercase()
    return rules.firstOrNull { (keys, _) -> keys.any { s.contains(it) } }?.second ?: "📚"
}

fun Lesson.displayIcon(): String = icon.ifBlank { iconFor(subject) }

val IconChoices: List<String> = listOf(
    "📚", "➗", "📐", "📝", "📖", "🇬🇧", "🇩🇪", "🇫🇷", "⚛️", "🧪", "🧬", "🌍",
    "🏛️", "⚖️", "💻", "🏃", "🎵", "🎨", "🛠️", "🛟", "🔭", "💰", "💬", "🧠",
    "🎭", "🍎", "✏️", "🧮", "🗺️", "🔬", "🏆", "⭐",
)
