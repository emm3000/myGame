package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.placement.PlacementBand
import kotlin.time.Instant

data class LearnerSnapshot(
    val lessons: List<Lesson>,
    val texts: List<TextTitle>,
    val bandLines: List<BandLine>,
    val retainedWords: RetainedWords?,
    val stableWordCount: Int,
    val retainedWordCount: Int,
    val nextStep: LearnerNextStep,
    val nextDueAt: Instant?,
    val readAt: Instant,
) {

    data class Lesson(
        val id: LessonId,
        val theme: String,
        val topic: Topic?,
        val isStudied: Boolean,
        val isRetained: Boolean,
        val enteringWordCount: Int,
        val readings: List<WordReading>,
        val words: List<Word>,
    )

    enum class Topic {
        Work,
        DayToDay,
    }

    data class Word(val id: WordId, val word: String?, val standing: WordStanding?)

    data class WordReading(
        val id: WordId,
        val word: String,
        val frame: List<KeepGoingSpan>,
        val support: WordSupport?,
    )

    enum class WordStanding {
        NotStarted,
        Recognize,
        Recall,
        Hold,
        Retained,
    }

    data class TextTitle(val id: TextId, val title: String, val fromLesson: LessonId)

    data class BandLine(val band: PlacementBand, val count: Int, val total: Int)

    data class RetainedWords(val count: Int, val total: Int)
}
