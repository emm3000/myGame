package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.failedReadRetry
import com.emm.mygame.core.projection.repaintDelay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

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

internal fun LearnerRepository.readTriedTwice(): Flow<LearnerReadResult> = flow {
    val first: LearnerReadResult = read()
    emit(first)
    if (first is LearnerReadResult.Read) return@flow
    delay(failedReadRetry)
    emit(read())
}
