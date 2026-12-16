package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.reads.failedReadRetry
import com.emm.mygame.core.projection.repaintDelay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

internal data class ReviewReads(val reading: Job?, val rereading: Job?) {

    fun cancel() {
        reading?.cancel()
        rereading?.cancel()
    }

    companion object {
        val none: ReviewReads = ReviewReads(reading = null, rereading = null)
    }
}

internal suspend fun LearningRepository.reviewsOnceReached(): DueReviews {
    var answer: ReviewsReadResult = reviews()
    while (answer !is ReviewsReadResult.Read) {
        delay(repaintDelay(null))
        answer = reviews()
    }
    return answer.reviews
}

internal suspend fun LearnerRepository.readTriedTwice(): LearnerSnapshot? {
    val first: LearnerReadResult = read()
    if (first is LearnerReadResult.Read) return first.learner
    delay(failedReadRetry)
    return (read() as? LearnerReadResult.Read)?.learner
}
