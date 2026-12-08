package com.hiago.desempenho.data

import kotlin.math.max
import kotlin.math.roundToInt

/** Contas do Estudo: repetição espaçada, horas por curso e idiomas. Sem Android, para testar. */
object Study {
    /** Respostas na revisão. */
    enum class Grade(val label: String, val q: Int) { Again("Errei", 1), Hard("Difícil", 3), Good("Bom", 4), Easy("Fácil", 5) }

    /** SM-2: próximo estado do cartão depois da resposta de [today]. */
    fun review(card: Card, grade: Grade, today: Long): Card {
        val q = grade.q
        val ease = max(1.3, card.ease + 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))
        return if (q < 3) {
            card.copy(ease = ease, interval = 1, reps = 0, lapses = card.lapses + 1, dueDay = today + 1)
        } else {
            var interval = when (card.reps) {
                0 -> if (grade == Grade.Easy) 4 else 1
                1 -> if (grade == Grade.Hard) 3 else 6
                else -> (card.interval * ease).roundToInt()
            }
            if (grade == Grade.Hard && card.reps > 1) interval = max(card.interval + 1, (card.interval * 1.2).roundToInt())
            if (grade == Grade.Easy && card.reps > 0) interval = (interval * 1.3).roundToInt()
            interval = interval.coerceIn(1, 3650)
            card.copy(ease = ease, interval = interval, reps = card.reps + 1, dueDay = today + interval)
        }
    }

    /** Quando o cartão volta se responder [grade] ("1 dia", "6 dias", "2 meses"). */
    fun preview(card: Card, grade: Grade, today: Long): String = span(review(card, grade, today).interval)

    fun span(days: Int): String = when {
        days < 30 -> if (days == 1) "1 dia" else "$days dias"
        days < 365 -> "${(days / 30.0).roundToInt()} m"
        else -> "${"%.1f".format(java.util.Locale.ROOT, days / 365.0).replace('.', ',')} a"
    }

    fun due(cards: List<Card>, today: Long, deckId: Long? = null): List<Card> =
        cards.filter { it.dueDay <= today && (deckId == null || it.deckId == deckId) }.sortedWith(compareBy({ it.dueDay }, { it.id }))

    /** Cartão "aprendido": já com intervalo de 21 dias ou mais. */
    fun mature(cards: List<Card>): Int = cards.count { it.interval >= 21 }

    /** Minutos estudados no curso. */
    fun courseMinutes(sessions: List<StudySession>, courseId: Long): Int = sessions.filter { it.courseId == courseId }.sumOf { it.minutes }

    /** Fração das horas previstas já feitas (null sem total). */
    fun courseProgress(course: Course, sessions: List<StudySession>): Float? =
        if (course.totalHours <= 0) null else (courseMinutes(sessions, course.id) / 60.0 / course.totalHours).toFloat().coerceIn(0f, 1f)

    /** Minutos de estudo (cursos + idiomas) de [from] até [to]. */
    fun minutes(sessions: List<StudySession>, languages: List<LanguageEntry>, from: Long, to: Long): Int =
        sessions.filter { it.day in from..to }.sumOf { it.minutes } + languages.filter { it.day in from..to }.sumOf { it.minutes }

    /** Dias seguidos (até hoje ou ontem) com algum estudo, revisão ou idioma. */
    fun streak(days: Set<Long>, today: Long): Int {
        var d = if (today in days) today else today - 1
        var n = 0
        while (d in days) { n++; d-- }
        return n
    }

    /** Idiomas já usados, do mais recente para o mais antigo. */
    fun languages(entries: List<LanguageEntry>): List<String> =
        entries.sortedByDescending { it.day }.map { it.language }.distinct()
}
