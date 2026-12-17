package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.numberOf
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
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
        keptCount = 0,
        shownSupport = null,
        voice = voice,
    )
}

internal fun LessonVisit.Again.firstPartOf(answer: LessonReadingResult, voice: VoiceControlsState): LessonWordsUiState =
    when (answer) {
        is LessonReadingResult.Read -> firstPartOf(answer.reading, voice)
        LessonReadingResult.LessonNotFound -> LessonWordsUiState.NothingToRead
        LessonReadingResult.Unreachable -> LessonWordsUiState.Failed
    }

private fun LessonVisit.Again.firstPartOf(reading: LessonReading, voice: VoiceControlsState): LessonWordsUiState {
    if (reading.words.isEmpty()) return LessonWordsUiState.EveryWordKept(number = number, theme = theme)
    return LessonWordsUiState.Reading(
        number = number,
        theme = theme,
        words = reading.words,
        index = 0,
        keptCount = reading.keptCount,
        shownSupport = null,
        voice = voice,
    )
}

internal fun LearnerWordsResult.firstPartToPractice(voice: VoiceControlsState): LessonWordsUiState = when (this) {
    is LearnerWordsResult.Read -> words.firstPartToPractice(voice)
    LearnerWordsResult.Unreachable -> LessonWordsUiState.Failed
}

private fun LearnerWords.firstPartToPractice(voice: VoiceControlsState): LessonWordsUiState {
    if (toWorkOn.isEmpty()) return LessonWordsUiState.NothingToPractice(keptCount = toWorkOnKeptCount)
    val readings: List<LearnerSnapshot.WordReading> =
        toWorkOn.map { listed: LearnerWords.WordToWorkOn -> listed.word.toWordReading() }
    return outLoudOver(words = readings, voice = voice, offersOwnSentence = false)
}

private fun LearnerWords.Word.toWordReading(): LearnerSnapshot.WordReading = LearnerSnapshot.WordReading(
    id = id,
    word = word,
    frame = sentence,
    support = WordSupport(shown = WordSupport.Shown.Beside, text = meaning.text, language = meaning.language),
)

internal fun LessonWordsUiState.Reading.outLoud(): LessonWordsUiState.OutLoud =
    outLoudOver(words = words, voice = voice, offersOwnSentence = true)

private fun outLoudOver(
    words: List<LearnerSnapshot.WordReading>,
    voice: VoiceControlsState,
    offersOwnSentence: Boolean,
): LessonWordsUiState.OutLoud = LessonWordsUiState.OutLoud(
    words = words,
    index = 0,
    isSaid = false,
    isQuiet = false,
    shownSupport = null,
    voice = voice,
    ownSentence = null,
    offersOwnSentence = offersOwnSentence,
)

internal fun LearnerSnapshot.WordReading.sentence(): String = frame.map(KeepGoingSpan::span).frameText()

internal fun LearnerSnapshot.WordReading.gappedSentence(): String =
    frame.joinToString(separator = "") { marked: KeepGoingSpan -> if (marked.isReadWord) GAP else marked.span.text }
