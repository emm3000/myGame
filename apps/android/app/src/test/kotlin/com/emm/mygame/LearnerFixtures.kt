package com.emm.mygame

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Instant

internal fun learnerOf(
    readAt: Instant,
    lessons: List<LearnerSnapshot.Lesson> = emptyList(),
    nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
    texts: List<LearnerSnapshot.TextTitle> = emptyList(),
    retainedWords: LearnerSnapshot.RetainedWords? = null,
    nextDueAt: Instant? = null,
): LearnerSnapshot = LearnerSnapshot(
    lessons = lessons,
    texts = texts,
    hasBandStarted = false,
    bandLines = emptyList(),
    retainedWords = retainedWords,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = readAt,
)

internal fun learnerLessonOf(
    id: LessonId,
    readings: List<LearnerSnapshot.WordReading> = emptyList(),
): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = id,
    theme = "A day at work",
    isStudied = false,
    isRetained = false,
    wordCount = 5,
    enteringWordCount = 5,
    readings = readings,
    standings = emptyList(),
)

internal fun learnerWordOf(word: String, gloss: String, frame: String): LearnerSnapshot.WordReading =
    LearnerSnapshot.WordReading(
        id = WordId("word-$word"),
        word = word,
        frame = listOf(FrameSpan(text = frame, support = null)),
        support = WordSupport(
            shown = WordSupport.Shown.Beside,
            text = gloss,
            language = WordSupport.Language.Spanish,
        ),
    )
