package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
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
        outLoudWords = shown.readings,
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
        outLoudWords = reading.words,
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
    return practiceOver(toWorkOn.map(LearnerWords.WordToWorkOn::word), voice)
}

internal fun LessonVisit.PracticeMissed.firstPartOf(
    answer: LearnerWordsResult,
    voice: VoiceControlsState,
): LessonWordsUiState = when (answer) {
    is LearnerWordsResult.Read -> firstPartOf(answer.words, voice)
    LearnerWordsResult.Unreachable -> LessonWordsUiState.Failed
}

private fun LessonVisit.PracticeMissed.firstPartOf(read: LearnerWords, voice: VoiceControlsState): LessonWordsUiState {
    val sent: List<LearnerWords.Word> =
        words.mapNotNull { id: WordId -> read.words.firstOrNull { word: LearnerWords.Word -> word.id == id } }
    if (sent.isEmpty()) return LessonWordsUiState.NothingToPractice(keptCount = words.size)
    return practiceOver(sent, voice)
}

private fun practiceOver(words: List<LearnerWords.Word>, voice: VoiceControlsState): LessonWordsUiState.OutLoud =
    outLoudOver(words = words.map { word: LearnerWords.Word -> word.toWordReading() }, voice, offersOwnSentence = false)

private fun LearnerWords.Word.toWordReading(): LearnerSnapshot.WordReading = LearnerSnapshot.WordReading(
    id = id,
    word = word,
    frame = sentence,
    support = WordSupport(shown = WordSupport.Shown.Beside, text = meaning.text, language = meaning.language),
)

internal fun LessonWordsUiState.Reading.outLoud(): LessonWordsUiState.OutLoud =
    outLoudOver(words = outLoudWords, voice = voice, offersOwnSentence = true)

internal fun LessonWordsUiState.Open.resumedFrom(left: LessonWordsUiState.Open): LessonWordsUiState.Open = when (left) {
    is LessonWordsUiState.Reading -> resumedInFirstPart(left)
    is LessonWordsUiState.OutLoud -> resumedOutLoud(left)
}

private fun LessonWordsUiState.Open.resumedInFirstPart(left: LessonWordsUiState.Reading): LessonWordsUiState.Open =
    when (this) {
        is LessonWordsUiState.Reading -> copy(index = indexResumedFrom(left))
        is LessonWordsUiState.OutLoud -> this
    }

private fun LessonWordsUiState.Open.resumedOutLoud(left: LessonWordsUiState.OutLoud): LessonWordsUiState.OutLoud =
    when (this) {
        is LessonWordsUiState.Reading -> outLoud().resumedFrom(left)
        is LessonWordsUiState.OutLoud -> resumedFrom(left)
    }

internal fun LessonWordsUiState.shownWordIds(): Set<WordId>? = when (this) {
    is LessonWordsUiState.Open -> wordIds
    is LessonWordsUiState.EveryWordKept, is LessonWordsUiState.NothingToPractice -> emptySet()
    LessonWordsUiState.Loading, LessonWordsUiState.Failed, LessonWordsUiState.NothingToRead -> null
}

internal fun LearnerSnapshot.keptWordIds(): Set<WordId> = lessons
    .flatMap(LearnerSnapshot.Lesson::words)
    .filter { held: LearnerSnapshot.Word -> held.word == null }
    .map(LearnerSnapshot.Word::id)
    .toSet()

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
