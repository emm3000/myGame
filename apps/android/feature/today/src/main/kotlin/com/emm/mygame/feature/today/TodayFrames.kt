package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.KeepGoingRepository
import com.emm.mygame.core.model.learning.KeepGoingResult
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.KeepGoingWord
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.afterTapOn
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.FrameVoice
import com.emm.mygame.core.ui.voice.OpenSentence
import com.emm.mygame.core.ui.voice.SpokenFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class TodayFrames(
    private val frames: KeepGoingRepository,
    private val voice: FrameVoice,
    private val scope: CoroutineScope,
    private val onChange: () -> Unit,
) {

    private var isFresh: Boolean = false

    private var held: List<List<KeepGoingSpan>> = emptyList()

    private var tapped: ReadingSpan? = null

    private var reading: Job? = null

    fun follow(step: LearnerNextStep) {
        if (!step.offersFrames()) return voice.moveTo(null)
        if (isFresh || reading?.isActive == true) return
        reading = scope.launch {
            when (val answer: KeepGoingResult = frames.readFrames()) {
                is KeepGoingResult.Read -> hold(answer.words)
                KeepGoingResult.Unreachable -> Unit
            }
            onChange()
        }
    }

    fun expire() {
        isFresh = false
    }

    fun tap(at: ReadingSpan) {
        tapped = tapped.afterTapOn(at)
        onChange()
    }

    fun say(sentence: String) {
        val isOpen: Boolean = voice.frame?.text == sentence
        voice.moveTo(if (isOpen) null else SpokenFrame(wordBefore = null, text = sentence))
        onChange()
    }

    fun offeredOn(step: LearnerNextStep): TodayUiState.KeepGoing? = when (step) {
        is LearnerNextStep.Reviews -> null
        is LearnerNextStep.LessonToStudy -> step.text?.offered() ?: framesOffered()
        is LearnerNextStep.CaughtUp -> step.text?.offered() ?: framesOffered()
    }

    private fun framesOffered(): TodayUiState.KeepGoing.Frames? {
        if (held.isEmpty()) return null
        return TodayUiState.KeepGoing.Frames(
            sentences = held.map { frame: List<KeepGoingSpan> -> frame.map(KeepGoingSpan::span) },
            readWordSpans = readWordSpansOf(held),
            tapped = tapped,
            open = voice.frame?.let { frame: SpokenFrame -> OpenSentence(frame.text, voice.state) },
        )
    }

    private fun hold(words: List<KeepGoingWord>) {
        isFresh = true
        held = words.flatMap(KeepGoingWord::frames)
        tapped = null
        if (!lists(voice.frame)) voice.moveTo(null)
    }

    private fun lists(open: SpokenFrame?): Boolean =
        held.any { frame: List<KeepGoingSpan> -> frame.map(KeepGoingSpan::span).frameText() == open?.text }

    private fun readWordSpansOf(frames: List<List<KeepGoingSpan>>): Set<ReadingSpan> =
        frames.flatMapIndexed { sentence: Int, frame: List<KeepGoingSpan> ->
            frame.indices
                .filter { span: Int -> frame[span].isReadWord }
                .map { span: Int -> ReadingSpan(sentence, span) }
        }.toSet()

    private fun LearnerNextStep.offersFrames(): Boolean = when (this) {
        is LearnerNextStep.Reviews -> false
        is LearnerNextStep.LessonToStudy -> text == null
        is LearnerNextStep.CaughtUp -> text == null
    }
}

private fun LearnerSnapshot.TextTitle.offered(): TodayUiState.KeepGoing.Text = TodayUiState.KeepGoing.Text(id, title)
