package com.emm.mygame.reminder

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.reminder.StudyAnswerSink
import com.emm.mygame.core.projection.StudyReminderFacts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class StudyReminderSink(
    private val store: Lazy<StudyReminderStore>,
    private val learner: () -> LearnerRepository,
    private val scope: CoroutineScope,
) : StudyAnswerSink {

    override fun learnerAnswered(learner: LearnerSnapshot, areCardsFresh: Boolean) {
        store.value.fold { facts: StudyReminderFacts ->
            val cards: StudyReminderFacts = if (areCardsFresh) facts.afterCardsOf(learner) else facts
            cards.copy(isLessonReady = learner.nextStep is LearnerNextStep.LessonToStudy)
        }
    }

    override fun reviewsAnswered(reviews: DueReviews) {
        val hasDueCard: Boolean = reviews.due.isNotEmpty()
        store.value.fold { facts: StudyReminderFacts ->
            facts.afterCardsAnswer(reviews.readAt, hasDueCard, reviews.nextDueAt)
        }
        if (!hasDueCard) askLearnerWhileOn()
    }

    override fun sessionChanged() {
        store.value.clear()
    }

    private fun askLearnerWhileOn() {
        if (!store.value.choice.value.isOn) return
        scope.launch { learner().read() }
    }
}

private fun StudyReminderFacts.afterCardsOf(learner: LearnerSnapshot): StudyReminderFacts = afterCardsAnswer(
    readAt = learner.readAt,
    hasDueCard = learner.nextStep is LearnerNextStep.Reviews,
    nextDueAt = learner.nextDueAt,
)
