package com.emm.mygame.feature.school

import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.CopyReader
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.PlayerCopy

private fun CopyReader.refusalLineOf(refusal: SchoolUiState.StartRefusal): String = when (refusal) {
    SchoolUiState.StartRefusal.LessonNotFound -> text(R.string.school_refusal_lesson_not_found)
    SchoolUiState.StartRefusal.LessonAlreadyStudied -> text(R.string.school_refusal_lesson_already_studied)
}

internal fun PlayerCopy.requestAnswerOf(request: SchoolUiState.LessonRequestStatus): String? = when (request) {
    is SchoolUiState.LessonRequestStatus.Refused -> fixedCopy { refusalLineOf(request.refusal) }
    is SchoolUiState.LessonRequestStatus.Unreachable -> fixedCopy(R.string.school_refusal_unexpected)
    SchoolUiState.LessonRequestStatus.Idle, SchoolUiState.LessonRequestStatus.Waiting -> null
}

internal fun PlayerCopy.wordsLineOf(card: SchoolUiState.LessonCard): MyGameLabel =
    chrome(R.string.school_lesson_words, "count" to card.wordCount)

internal fun PlayerCopy.lessonTitleOf(number: Int): MyGameLabel =
    chrome(R.string.school_lesson_title, "number" to number.toString())

internal fun PlayerCopy.studyLabelOf(card: SchoolUiState.LessonCard): MyGameLabel =
    chrome(R.string.school_lesson_study, "number" to card.number.toString())

internal val schoolDurationCopy: DurationCopy = DurationCopy(
    minutesSeconds = R.string.school_duration_minutes_seconds,
    hours = R.string.school_duration_hours,
    hoursMinutes = R.string.school_duration_hours_minutes,
    minutes = R.string.school_duration_minutes,
    finishWithClock = R.string.school_finish_with_clock,
    finishTomorrow = R.string.school_finish_tomorrow,
    finishDay = R.string.school_finish_day,
)
