package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import com.emm.mygame.feature.lessons.readInstant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime

internal fun lessonAnswerOf(vararg words: LearnerSnapshot.WordReading, keptCount: Int = 0): LessonReadingResult =
    LessonReadingResult.Read(LessonReading(words = words.toList(), keptCount = keptCount))

internal fun TestScope.learnerAnswerOf(
    nextDueIn: Duration?,
    kept: List<LearnerSnapshot.WordReading> = emptyList(),
): LearnerReadResult {
    val readAt: Instant = readInstant + currentTime.milliseconds
    val keptWords: List<LearnerSnapshot.Word> = kept.map { reading: LearnerSnapshot.WordReading ->
        LearnerSnapshot.Word(reading.id, word = null, standing = LearnerSnapshot.WordStanding.Recall)
    }
    return LearnerReadResult.Read(
        learnerOf(
            lessons = listOf(learnerLessonOf().copy(words = keptWords)),
            nextDueAt = nextDueIn?.let(readAt::plus),
            readAt = readAt,
        ),
    )
}
