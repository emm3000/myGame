package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.feature.learning.reviews.ReviewServerView
import com.emm.mygame.feature.learning.reviews.readTriedTwice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class EndReads(
    private val learner: LearnerRepository,
    private val words: LearnerWordsRepository,
    private val scope: CoroutineScope,
    private val onAnswer: ((ReviewServerView) -> ReviewServerView) -> Unit,
) {

    private var learnerReading: Job? = null

    private var wordsReading: Job? = null

    fun readLearner() {
        learnerReading?.cancel()
        learnerReading = scope.launch {
            val read: LearnerSnapshot = learner.readTriedTwice() ?: return@launch
            onAnswer { server: ReviewServerView -> server.copy(learner = read) }
        }
    }

    fun readWordsAfter(sitting: Sitting) {
        if (sitting.ratedCount == 0) return
        wordsReading?.cancel()
        wordsReading = scope.launch {
            val answer: EndAnswer<LearnerWords> = words.readWords().toEndAnswer()
            onAnswer { server: ReviewServerView -> server.copy(words = answer) }
        }
    }
}

private fun LearnerWordsResult.toEndAnswer(): EndAnswer<LearnerWords> = when (this) {
    is LearnerWordsResult.Read -> EndAnswer.Arrived(words)
    LearnerWordsResult.Unreachable -> EndAnswer.Lost
}
