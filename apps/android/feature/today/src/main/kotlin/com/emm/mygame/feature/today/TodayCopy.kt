package com.emm.mygame.feature.today

import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.finishLabelOf
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.titledFinishLabelOf

internal val todayDurationCopy: DurationCopy = DurationCopy(
    minutesSeconds = R.string.today_duration_minutes_seconds,
    hours = R.string.today_duration_hours,
    hoursMinutes = R.string.today_duration_hours_minutes,
    minutes = R.string.today_duration_minutes,
    finishWithClock = R.string.today_finish_with_clock,
    finishTomorrow = R.string.today_finish_tomorrow,
    finishDay = R.string.today_finish_day,
)

internal fun PlayerCopy.eyebrowOf(eyebrow: TodayUiState.Eyebrow): MyGameLabel = when (eyebrow) {
    TodayUiState.Eyebrow.StartHere -> fixedLabel(fixedCopy(R.string.today_start_here))
    TodayUiState.Eyebrow.WhatIsNext -> chrome(R.string.today_what_is_next)
}

internal fun PlayerCopy.lineOf(card: TodayUiState.FirstCard): MyGameLabel = when (card) {
    is TodayUiState.FirstCard.Study -> chrome(R.string.today_lesson_title, "number" to card.number.toString())
    is TodayUiState.FirstCard.Reviews ->
        chrome(R.string.today_reviews_due, "count" to formatQuantity(card.count.toLong()))
    is TodayUiState.FirstCard.CaughtUp -> chrome(R.string.today_no_reviews_due)
}

internal fun PlayerCopy.actionOf(card: TodayUiState.FirstCard): MyGameLabel? = when (card) {
    is TodayUiState.FirstCard.Study -> chrome(R.string.today_study, "number" to card.number.toString())
    is TodayUiState.FirstCard.Reviews ->
        if (card.readFirst == null) chrome(R.string.today_start_reviews) else chrome(R.string.today_read_words)
    is TodayUiState.FirstCard.CaughtUp -> null
}

internal fun PlayerCopy.nextReviewOf(time: TodayUiState.TimeAt): MyGameLabel = chrome {
    titledFinishLabelOf(R.string.today_next_review, time.remaining, time.at, todayDurationCopy)
}

internal fun PlayerCopy.workTitleOf(work: TodayUiState.RunningWork): MyGameLabel = chrome {
    text(R.string.today_work_ready_in, "place" to text(placeNameOf(work.building)), "level" to work.level.toString())
}

internal fun PlayerCopy.workTimeOf(work: TodayUiState.RunningWork): MyGameLabel =
    chrome { finishLabelOf(work.remaining, work.finishesAt, todayDurationCopy) }

internal fun PlayerCopy.jobTitleOf(job: TodayUiState.JobOut): MyGameLabel = when (job.phase) {
    TownSnapshot.JobPhase.Outbound -> chrome(R.string.today_job_on_the_way)
    TownSnapshot.JobPhase.Working -> chrome(R.string.today_job_working)
    TownSnapshot.JobPhase.Returning -> chrome(R.string.today_job_coming_back)
}

internal fun PlayerCopy.jobTimeOf(job: TodayUiState.JobOut): MyGameLabel =
    chrome { finishLabelOf(job.remaining, job.finishesAt, todayDurationCopy) }

internal fun placeNameOf(kind: TownBuildingKind): Int = when (kind) {
    TownBuildingKind.Homes -> R.string.today_place_homes
    TownBuildingKind.Farm -> R.string.today_place_farm
    TownBuildingKind.Factory -> R.string.today_place_factory
    TownBuildingKind.PowerStation -> R.string.today_place_power_station
    TownBuildingKind.Storage -> R.string.today_place_storage
    TownBuildingKind.School -> R.string.today_place_school
    TownBuildingKind.Office -> R.string.today_place_office
}

internal fun PlayerCopy.startRefusalOf(start: TodayUiState.LessonStart): String? = when (start) {
    TodayUiState.LessonStart.Idle, TodayUiState.LessonStart.Starting -> null
    TodayUiState.LessonStart.Unreachable -> fixedCopy(R.string.today_refusal_unexpected)
    TodayUiState.LessonStart.LessonNotFound -> fixedCopy(R.string.today_refusal_lesson_not_found)
    TodayUiState.LessonStart.LessonAlreadyStudied -> fixedCopy(R.string.today_refusal_lesson_already_studied)
}
