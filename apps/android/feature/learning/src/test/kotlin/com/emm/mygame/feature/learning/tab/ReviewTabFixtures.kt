package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Instant

internal val readInstant: Instant = Instant.parse("2026-12-17T10:00:00Z")

internal val unreadLesson: LessonId = LessonId("lesson-68")

internal val newestText: LearnerSnapshot.TextTitle = LearnerSnapshot.TextTitle(
    id = TextId("text-72"),
    title = "A Bug Before the Deadline",
    fromLesson = LessonId("lesson-72"),
)

internal val oldestText: LearnerSnapshot.TextTitle = LearnerSnapshot.TextTitle(
    id = TextId("text-31"),
    title = "A New Course",
    fromLesson = LessonId("lesson-31"),
)

internal fun learnerOf(
    nextStep: LearnerNextStep,
    nextDueAt: Instant? = null,
    texts: List<LearnerSnapshot.TextTitle> = emptyList(),
): LearnerSnapshot = LearnerSnapshot(
    lessons = emptyList(),
    texts = texts,
    retainedWords = null,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = readInstant,
)
