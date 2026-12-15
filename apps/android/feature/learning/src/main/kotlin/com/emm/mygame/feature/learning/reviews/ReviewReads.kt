package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.ReviewsReadResult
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
