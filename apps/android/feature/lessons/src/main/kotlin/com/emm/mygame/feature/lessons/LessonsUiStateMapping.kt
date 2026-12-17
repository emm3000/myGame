package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import kotlin.time.Duration
import kotlin.time.Instant

internal fun LearnerSnapshot.contentAt(now: Instant, gap: Duration, taps: LessonsTaps): LessonsUiState.Content =
    LessonsUiState.Content(
        paths = topicPaths(),
        now = nowOnPath(),
        place = taps.place ?: openingPlace(),
        start = taps.start,
        caughtUp = caughtUpAt(now, gap),
    )

private fun LearnerSnapshot.openingPlace(): LessonsUiState.PathPlace {
    val now: PathNodeId? = nowOnPath()
    val opened: TopicPath? = topicPaths().firstOrNull { path: TopicPath -> path.holds(now) }
    return LessonsUiState.PathPlace(
        openedOn = now,
        topic = opened?.topic ?: lastTopic(),
        card = now,
    )
}

private fun LearnerSnapshot.caughtUpAt(now: Instant, gap: Duration): LessonsUiState.CaughtUp? {
    val step: LearnerNextStep.CaughtUp = nextStep as? LearnerNextStep.CaughtUp ?: return null
    return LessonsUiState.CaughtUp(
        nextReview = nextReviewAt(now, gap),
        newestText = step.text?.let(::textNodeOf),
    )
}

private fun LearnerSnapshot.nextReviewAt(now: Instant, gap: Duration): LessonsUiState.NextReview? {
    val dueAt: Instant = nextDueAfter(now) ?: return null
    return LessonsUiState.NextReview(remaining = dueAt - now, at = dueAt - gap)
}
