package com.emm.mygame.core.model.learning

import kotlin.time.Instant

sealed interface ReviewVerdict {

    data object NearMiss : ReviewVerdict

    data class Correct(
        val word: String,
        val gloss: String,
        val dueAt: Instant,
        val retainedLesson: RetainedLesson?,
        val frame: String? = null,
    ) : ReviewVerdict

    data class Wrong(
        val word: String,
        val gloss: String,
        val dueAt: Instant,
        val frame: String? = null,
    ) : ReviewVerdict

    data class Comparison(val comparison: SentenceComparison) : ReviewVerdict

    data class Close(val word: String, val gloss: String, val dueAt: Instant) : ReviewVerdict
}
