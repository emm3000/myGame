package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.numberOf
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.SpokenFrame
import com.emm.mygame.core.ui.voice.VoiceControlsState

internal data class LessonRead(val learner: LearnerSnapshot, val readFirst: List<LessonId>) {

    fun stateOf(walk: LessonWalk, taps: LessonWordsTaps, voice: VoiceControlsState): LessonWordsUiState {
        val lesson: LearnerSnapshot.Lesson = learner.lessons.firstOrNull { held: LearnerSnapshot.Lesson ->
            held.id == walk.lesson
        } ?: return LessonWordsUiState.NothingToRead
        if (lesson.readings.isEmpty()) return LessonWordsUiState.NothingToRead
        return LessonWordsUiState.Reading(
            number = learner.numberOf(walk.lesson),
            theme = lesson.theme,
            words = lesson.readings,
            index = minOf(taps.wordIndex, lesson.readings.lastIndex),
            wayOn = wayOnOf(readFirst, walk.opened),
            shownSupport = taps.shownSupport,
            voice = voice,
            ownSentence = taps.ownSentence,
        )
    }
}

internal fun LearnerSnapshot.WordReading.toSpokenFrame(): SpokenFrame =
    SpokenFrame(wordBefore = word, text = frame.frameText())

internal fun wayOnOf(readFirst: List<LessonId>, opened: List<LessonId>): LessonWordsUiState.WayOn {
    val next: LessonId = readFirst.firstOrNull { unread: LessonId -> unread !in opened }
        ?: return LessonWordsUiState.WayOn.Reviews
    return LessonWordsUiState.WayOn.Lesson(next)
}
