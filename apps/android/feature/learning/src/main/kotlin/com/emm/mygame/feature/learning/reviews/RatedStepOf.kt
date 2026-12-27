package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.RetainedLesson
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal fun ratedStepOf(
    card: ReviewUiState.ReviewCard,
    verdict: ReviewVerdict,
    learner: LearnerSnapshot?,
): ReviewUiState.ReviewStep = when (verdict) {
    ReviewVerdict.NearMiss -> ReviewUiState.ReviewStep.NearMiss
    is ReviewVerdict.Comparison -> ReviewUiState.ReviewStep.Answering
    is ReviewVerdict.Close -> ReviewUiState.ReviewStep.Close
    is ReviewVerdict.Correct -> ReviewUiState.ReviewStep.Correct(
        retainedLesson = verdict.retainedLesson?.let { retained: RetainedLesson ->
            ReviewUiState.RetainedLesson(number = shownNumberOf(learner, retained.lesson), words = retained.words)
        },
        frame = verdict.frame,
    )
    is ReviewVerdict.Wrong -> ReviewUiState.ReviewStep.Wrong(
        correct = correctFormOf(card, verdict),
        frame = verdict.frame,
    )
}
