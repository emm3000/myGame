package com.emm.mygame.core.network.reminder

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.reminder.StudyAnswerSink
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.network.platform.TokenStore
import java.util.concurrent.atomic.AtomicLong

class StudyAnswers(tokenStore: TokenStore, private val sink: StudyAnswerSink) {

    private val holding: Any = Any()

    private val sentRequests: AtomicLong = AtomicLong()

    private var lastForgottenOrder: Long = 0L

    private var lastLearnerSend: Long = 0L

    private var lastCardsSend: Long = 0L

    init {
        tokenStore.onSessionChange(::forget)
    }

    internal fun sending(): StudyRequest = StudyRequest(order = sentRequests.incrementAndGet())

    internal fun isNewest(request: StudyRequest): Boolean = request.order == sentRequests.get()

    internal fun learnerAnswered(request: StudyRequest, learner: LearnerSnapshot) {
        synchronized(holding) {
            if (request.isForgotten() || request.wasSentBefore(lastLearnerSend)) return
            lastLearnerSend = request.order
            val areCardsFresh: Boolean = request.wasSentAfter(lastCardsSend)
            lastCardsSend = maxOf(lastCardsSend, request.order)
            sink.learnerAnswered(learner, areCardsFresh)
        }
    }

    internal fun reviewsAnswered(request: StudyRequest, reviews: DueReviews) {
        synchronized(holding) {
            if (request.isForgotten() || request.wasSentBefore(lastCardsSend)) return
            lastCardsSend = request.order
            sink.reviewsAnswered(reviews)
        }
    }

    internal fun reportAnswered(request: StudyRequest, report: TownReport) {
        synchronized(holding) {
            if (request.isForgotten() || request.wasSentBefore(lastCardsSend)) return
            lastCardsSend = request.order
            sink.reportAnswered(report)
        }
    }

    private fun StudyRequest.isForgotten(): Boolean = !wasSentAfter(lastForgottenOrder)

    private fun forget() {
        synchronized(holding) {
            lastForgottenOrder = sentRequests.get()
            sink.sessionChanged()
        }
    }
}

@JvmInline
internal value class StudyRequest(val order: Long) {

    fun wasSentBefore(sendOrder: Long): Boolean = order < sendOrder

    fun wasSentAfter(sendOrder: Long): Boolean = order > sendOrder
}
