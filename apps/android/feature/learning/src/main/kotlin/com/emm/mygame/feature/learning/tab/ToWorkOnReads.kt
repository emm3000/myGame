package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.readUntilReached
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

internal class ToWorkOnReads(
    private val words: LearnerWordsRepository,
    private val clock: Clock,
    private val onAnswer: () -> Unit,
) {

    var shown: ReviewTabUiState.ToWorkOn? = null
        private set

    private var reading: Job? = null

    private var sentAt: Instant = Instant.DISTANT_PAST

    private var isRetrying: Boolean = false

    fun readIn(scope: CoroutineScope) {
        val isRetryAhead: Boolean = isRetrying && reading?.isActive == true
        if (!isRetryAhead) startIn(scope)
    }

    fun readAtOnceIn(scope: CoroutineScope) {
        shown = ReviewTabUiState.ToWorkOn.Reading
        startIn(scope)
    }

    fun withdrawIfDueSinceSent(dueAt: Instant) {
        val isDueSinceSent: Boolean = dueAt > sentAt && dueAt <= clock.now()
        if (!isDueSinceSent) return
        isRetrying = false
        if (shown is ReviewTabUiState.ToWorkOn.Listed) shown = ReviewTabUiState.ToWorkOn.Reading
    }

    fun stop() {
        reading?.cancel()
    }

    fun forget() {
        stop()
        shown = null
    }

    private fun startIn(scope: CoroutineScope) {
        reading?.cancel()
        isRetrying = false
        reading = scope.launch {
            val read: LearnerWords = readUntilReached(::readWords, onUnreachable = ::fail) ?: return@launch
            isRetrying = false
            shown = read.toWorkOnShown()
            onAnswer()
        }
    }

    private fun fail() {
        isRetrying = true
        shown = ReviewTabUiState.ToWorkOn.Unreachable
        onAnswer()
    }

    private suspend fun readWords(): ReadAnswer<LearnerWords> {
        sentAt = clock.now()
        return when (val answer: LearnerWordsResult = words.readWords()) {
            is LearnerWordsResult.Read -> ReadAnswer.Read(answer.words)
            LearnerWordsResult.Unreachable -> ReadAnswer.Unreachable
        }
    }
}
