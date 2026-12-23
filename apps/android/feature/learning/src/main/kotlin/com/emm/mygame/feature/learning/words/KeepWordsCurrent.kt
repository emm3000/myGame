package com.emm.mygame.feature.learning.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.withIndex
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val longestBetweenReads: Duration = 1.hours

internal suspend fun keepWordsCurrent(
    learner: StateFlow<LearnerSnapshot?>,
    clock: Clock,
    readWords: suspend () -> Unit,
) {
    learner.withIndex().collectLatest { (index: Int, held: LearnerSnapshot?) ->
        val wasReadAtUnknownPhoneTime: Boolean = index == 0
        val gap: Duration =
            if (wasReadAtUnknownPhoneTime || held == null) Duration.ZERO else gapOf(held.readAt, clock)
        while (true) {
            readWords()
            delay(held.nextWordsReadIn(serverNow(clock, gap)))
        }
    }
}

private fun LearnerSnapshot?.nextWordsReadIn(now: Instant): Duration {
    val dueAt: Instant = this?.nextDueAfter(now) ?: return longestBetweenReads
    return minOf(dueAt - now, longestBetweenReads)
}
