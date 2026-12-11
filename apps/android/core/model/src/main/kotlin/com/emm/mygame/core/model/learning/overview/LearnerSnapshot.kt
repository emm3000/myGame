package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.placement.PlacementBand
import kotlin.time.Instant

data class LearnerSnapshot(
    val lessons: List<Lesson>,
    val texts: List<TextTitle>,
    val hasBandStarted: Boolean,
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
        val isStudied: Boolean,
        val isRetained: Boolean,
        val wordCount: Int,
        val enteringWordCount: Int,
        val readings: List<WordReading>,
        val standings: List<WordStanding>,
    )

    data class WordReading(
        val id: WordId,
        val word: String,
        val frame: List<FrameSpan>,
        val support: WordSupport?,
    )

    enum class WordStanding {
        NotStarted,
        Recognize,
        Recall,
        Hold,
        Retained,
    }

    data class TextTitle(val id: TextId, val title: String)

    data class BandLine(val band: PlacementBand, val count: Int, val total: Int)

    data class RetainedWords(val count: Int, val total: Int)
}
