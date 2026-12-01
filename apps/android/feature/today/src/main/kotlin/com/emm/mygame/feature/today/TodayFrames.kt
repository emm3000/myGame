package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.KeepGoingRepository
import com.emm.mygame.core.model.learning.KeepGoingResult
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.KeepGoingWord
import com.emm.mygame.core.model.town.guidance.NextStep
import com.emm.mygame.core.model.town.guidance.NextStepText
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.afterTapOn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class TodayFrames(
    private val frames: KeepGoingRepository,
    private val scope: CoroutineScope,
    private val onChange: () -> Unit,
    private val onNoTown: suspend () -> Unit,
) {

    private var isFresh: Boolean = false

    private var held: List<List<KeepGoingSpan>> = emptyList()

    private var tapped: ReadingSpan? = null

    private var reading: Job? = null

    fun read(step: NextStep) {
        if (isFresh || !step.offersFrames() || reading?.isActive == true) return
        reading = scope.launch {
            when (val answer: KeepGoingResult = frames.readFrames()) {
                is KeepGoingResult.Read -> hold(answer.words)
                KeepGoingResult.NoTown -> onNoTown()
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

    fun offeredOn(step: NextStep): TodayUiState.KeepGoing? {
        val caughtUp: NextStep.CaughtUp = step as? NextStep.CaughtUp ?: return null
        caughtUp.text?.let { text: NextStepText -> return TodayUiState.KeepGoing.Text(text.id, text.title) }
        if (held.isEmpty()) return null
        return TodayUiState.KeepGoing.Frames(
            sentences = held.map { frame: List<KeepGoingSpan> -> frame.map(KeepGoingSpan::span) },
            readWordSpans = readWordSpansOf(held),
            tapped = tapped,
        )
    }

    private fun hold(words: List<KeepGoingWord>) {
        isFresh = true
        held = words.flatMap(KeepGoingWord::frames)
        tapped = null
    }

    private fun readWordSpansOf(frames: List<List<KeepGoingSpan>>): Set<ReadingSpan> =
        frames.flatMapIndexed { sentence: Int, frame: List<KeepGoingSpan> ->
            frame.indices
                .filter { span: Int -> frame[span].isReadWord }
                .map { span: Int -> ReadingSpan(sentence, span) }
        }.toSet()

    private fun NextStep.offersFrames(): Boolean = this is NextStep.CaughtUp && text == null
}
