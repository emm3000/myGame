package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.CopyReader
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.keptCountLineOf
import com.emm.mygame.core.ui.titledFinishLabelOf
import com.emm.mygame.feature.learning.R

private val reviewTabDurationCopy: DurationCopy = DurationCopy(
    minutesSeconds = R.string.review_tab_duration_minutes_seconds,
    hours = R.string.review_tab_duration_hours,
    days = R.string.review_tab_duration_days,
    hoursMinutes = R.string.review_tab_duration_hours_minutes,
    minutes = R.string.review_tab_duration_minutes,
    finishWithClock = R.string.review_tab_finish_with_clock,
    finishTomorrow = R.string.review_tab_finish_tomorrow,
    finishDay = R.string.review_tab_finish_day,
)

internal fun PlayerCopy.nextReviewOf(next: ReviewTabUiState.NextReview): MyGameLabel = chrome {
    titledFinishLabelOf(R.string.review_tab_next, next.remaining, next.at, reviewTabDurationCopy)
}

internal fun PlayerCopy.formatsLineOf(formats: List<ReviewTabUiState.FormatCount>): String = fixedCopy {
    text(R.string.review_tab_formats, "formats" to listOfPhrases(formats.map { counted -> phraseOf(counted) }))
}

internal fun PlayerCopy.missedLineOf(missed: ReviewTabUiState.MissedWord): String =
    fixedCopy(R.string.review_tab_missed, "missed" to missed.missedCount, "reviews" to missed.reviewCount)

internal fun PlayerCopy.keptLineOf(listed: ReviewTabUiState.ToWorkOn.Listed): MyGameLabel =
    if (listed.words.isEmpty()) {
        chrome(R.string.review_tab_kept_to_work_on, "count" to listed.keptCount)
    } else {
        keptCountLineOf(listed.keptCount)
    }

private fun CopyReader.phraseOf(counted: ReviewTabUiState.FormatCount): String = when (counted.format) {
    ReviewTabUiState.Format.Heard -> text(R.string.review_tab_heard, "count" to counted.count)
    ReviewTabUiState.Format.Typed -> text(R.string.review_tab_typed, "count" to counted.count)
    ReviewTabUiState.Format.WholeSentence -> text(R.string.review_tab_sentences, "count" to counted.count)
}
