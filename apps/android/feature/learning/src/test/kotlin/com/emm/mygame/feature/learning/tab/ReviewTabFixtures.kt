package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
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

internal val deadline: LearnerWords.WordToWorkOn = toWorkOnOf("deadline", missedCount = 4, reviewCount = 6)

internal val reason: LearnerWords.WordToWorkOn = toWorkOnOf("reason", missedCount = 3, reviewCount = 5)

internal val bug: LearnerWords.WordToWorkOn = toWorkOnOf("bug", missedCount = 2, reviewCount = 6)

internal val schedule: LearnerWords.WordToWorkOn = toWorkOnOf("schedule", missedCount = 2, reviewCount = 4)

private fun toWorkOnOf(word: String, missedCount: Int, reviewCount: Int): LearnerWords.WordToWorkOn =
    LearnerWords.WordToWorkOn(
        word = LearnerWords.Word(
            id = WordId("word-$word"),
            standing = LearnerSnapshot.WordStanding.Recall,
            word = word,
            meaning = LearnerWords.Meaning(text = "significado", language = WordSupport.Language.Spanish),
            sentence = emptyList(),
        ),
        missedCount = missedCount,
        reviewCount = reviewCount,
    )

internal fun learnerWordsOf(
    vararg toWorkOn: LearnerWords.WordToWorkOn,
    keptCount: Int = 0,
): LearnerWords = LearnerWords(
    words = toWorkOn.map(LearnerWords.WordToWorkOn::word),
    toWorkOn = toWorkOn.toList(),
    toWorkOnKeptCount = keptCount,
    learnedLast = emptyList(),
    keptCounts = LearnerWords.KeptCounts(recall = keptCount, hold = 0, retained = 0),
)

internal fun learnerOf(
    nextStep: LearnerNextStep,
    nextDueAt: Instant? = null,
    texts: List<LearnerSnapshot.TextTitle> = emptyList(),
): LearnerSnapshot = LearnerSnapshot(
    lessons = emptyList(),
    texts = texts,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = readInstant,
)
