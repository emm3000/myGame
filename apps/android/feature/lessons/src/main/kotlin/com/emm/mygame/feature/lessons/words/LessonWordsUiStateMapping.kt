package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.numberOf
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.VoiceControlsState

private const val GAP: String = "____"

internal fun LearnerSnapshot.firstPartOf(lesson: LessonId, voice: VoiceControlsState): LessonWordsUiState {
    val shown: LearnerSnapshot.Lesson = lessons.firstOrNull { held: LearnerSnapshot.Lesson -> held.id == lesson }
        ?: return LessonWordsUiState.NothingToRead
    if (shown.readings.isEmpty()) return LessonWordsUiState.NothingToRead
    return LessonWordsUiState.Reading(
        number = numberOf(lesson),
        theme = shown.theme,
        words = shown.readings,
        index = 0,
        shownSupport = null,
        voice = voice,
    )
}

internal fun LessonWordsUiState.Reading.outLoud(): LessonWordsUiState.OutLoud = LessonWordsUiState.OutLoud(
    words = words,
    index = 0,
    isSaid = false,
    isQuiet = false,
    shownSupport = null,
    voice = voice,
    ownSentence = null,
)

internal fun LearnerSnapshot.WordReading.sentence(): String = frame.map(KeepGoingSpan::span).frameText()

internal fun LearnerSnapshot.WordReading.gappedSentence(): String =
    frame.joinToString(separator = "") { marked: KeepGoingSpan -> if (marked.isReadWord) GAP else marked.span.text }
