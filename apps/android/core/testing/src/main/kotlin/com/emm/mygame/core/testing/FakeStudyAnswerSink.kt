package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.reminder.StudyAnswerSink
import java.util.concurrent.CopyOnWriteArrayList

class FakeStudyAnswerSink : StudyAnswerSink {

    private val _answers: MutableList<StudyAnswer> = CopyOnWriteArrayList()

    val answers: List<StudyAnswer>
        get() = _answers.toList()

    override fun learnerAnswered(learner: LearnerSnapshot, areCardsFresh: Boolean) {
        _answers += StudyAnswer.Learner(learner, areCardsFresh)
    }

    override fun reviewsAnswered(reviews: DueReviews) {
        _answers += StudyAnswer.Reviews(reviews)
    }

    override fun sessionChanged() {
        _answers += StudyAnswer.SessionChanged
    }
}
