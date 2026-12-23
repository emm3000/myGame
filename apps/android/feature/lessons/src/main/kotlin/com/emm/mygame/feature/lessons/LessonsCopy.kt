package com.emm.mygame.feature.lessons

import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.CopyReader
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.keptCountLineOf

private fun CopyReader.refusalLineOf(refusal: LessonsUiState.StartRefusal): String = when (refusal) {
    LessonsUiState.StartRefusal.LessonNotFound -> text(R.string.lessons_refusal_lesson_not_found)
    LessonsUiState.StartRefusal.LessonAlreadyStudied -> text(R.string.lessons_refusal_lesson_already_studied)
}

internal fun PlayerCopy.requestAnswerOf(request: LessonsUiState.LessonRequestStatus): String? = when (request) {
    is LessonsUiState.LessonRequestStatus.Refused -> fixedCopy { refusalLineOf(request.refusal) }
    is LessonsUiState.LessonRequestStatus.Unreachable -> fixedCopy(R.string.lessons_refusal_unexpected)
    LessonsUiState.LessonRequestStatus.Idle, LessonsUiState.LessonRequestStatus.Waiting -> null
}

internal fun PlayerCopy.lessonTitleOf(number: Int): MyGameLabel =
    chrome(R.string.lessons_lesson_title, "number" to number.toString())

internal fun PlayerCopy.actionLabelOf(action: LessonAction, number: Int): MyGameLabel = when (action) {
    LessonAction.Study -> chrome(R.string.lessons_lesson_study, "number" to number.toString())
    LessonAction.GoOn -> chrome(R.string.lessons_go_on)
    LessonAction.StudyAgain -> chrome(R.string.lessons_study_again)
}

internal fun PlayerCopy.topicLabelOf(topic: LearnerSnapshot.Topic): MyGameLabel = when (topic) {
    LearnerSnapshot.Topic.Work -> chrome(R.string.lessons_topic_work)
    LearnerSnapshot.Topic.DayToDay -> chrome(R.string.lessons_topic_day_to_day)
}

internal fun PlayerCopy.keptWordsLineOf(node: PathNode.Lesson): MyGameLabel? = when {
    node.keptWordCount == 0 -> null
    node.words.isEmpty() -> chrome(R.string.lessons_kept_every_word)
    else -> keptCountLineOf(node.keptWordCount)
}

internal val lessonsDurationCopy: DurationCopy = DurationCopy(
    minutesSeconds = R.string.lessons_duration_minutes_seconds,
    hours = R.string.lessons_duration_hours,
    days = R.string.lessons_duration_days,
    hoursMinutes = R.string.lessons_duration_hours_minutes,
    minutes = R.string.lessons_duration_minutes,
    finishWithClock = R.string.lessons_finish_with_clock,
    finishTomorrow = R.string.lessons_finish_tomorrow,
    finishDay = R.string.lessons_finish_day,
)
