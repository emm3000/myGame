package com.emm.mygame.core.network.learning.overview

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.network.generated.models.LearnerBandLine
import com.emm.mygame.core.network.generated.models.LearnerLesson
import com.emm.mygame.core.network.generated.models.LearnerNextStep as WireLearnerNextStep
import com.emm.mygame.core.network.generated.models.LearnerOverview
import com.emm.mygame.core.network.generated.models.LearnerRetainedWords
import com.emm.mygame.core.network.generated.models.LessonWord
import com.emm.mygame.core.network.generated.models.LessonWordReading
import com.emm.mygame.core.network.generated.models.TextTitle
import com.emm.mygame.core.network.learning.toKeepGoingSpan
import com.emm.mygame.core.network.learning.toWordSupport
import com.emm.mygame.core.network.placement.toBand
import com.emm.mygame.core.network.platform.toKotlinInstant

internal fun LearnerOverview.toLearnerSnapshot(): LearnerSnapshot = LearnerSnapshot(
    lessons = lessons.map(::toLesson),
    texts = texts.map(::toTextTitle),
    bandLines = bandLines.mapNotNull(::toBandLine),
    retainedWords = learning.retainedWords?.let(::toRetainedWords),
    stableWordCount = stableWordCount,
    retainedWordCount = retainedWordCount,
    nextStep = nextStep.toLearnerNextStep(),
    nextDueAt = nextDueAt?.toKotlinInstant(),
    readAt = readAt.toKotlinInstant(),
)

private fun toLesson(lesson: LearnerLesson): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = LessonId(lesson.id),
    theme = lesson.theme,
    topic = lesson.topic.toTopic(),
    isStudied = lesson.isStudied,
    isRetained = lesson.isRetained,
    enteringWordCount = lesson.enteringWordCount,
    readings = lesson.words.mapNotNull(::toWordReading),
    words = lesson.words.map(::toWord),
)

private fun LearnerLesson.Topic.toTopic(): LearnerSnapshot.Topic? = when (this) {
    LearnerLesson.Topic.work -> LearnerSnapshot.Topic.Work
    LearnerLesson.Topic.dayToDay -> LearnerSnapshot.Topic.DayToDay
    LearnerLesson.Topic.unknown_default_open_api -> null
}

private fun toWord(word: LessonWord): LearnerSnapshot.Word =
    LearnerSnapshot.Word(id = WordId(word.wordId), word = word.word, standing = word.standing.toWordStanding())

private fun toWordReading(word: LessonWord): LearnerSnapshot.WordReading? {
    val shown: LessonWordReading = word.reading ?: return null
    return LearnerSnapshot.WordReading(
        id = WordId(word.wordId),
        word = shown.word,
        frame = shown.frame.map(::toKeepGoingSpan),
        support = word.support?.toWordSupport(),
    )
}

private fun LessonWord.Standing.toWordStanding(): LearnerSnapshot.WordStanding? = when (this) {
    LessonWord.Standing.notStarted -> LearnerSnapshot.WordStanding.NotStarted
    LessonWord.Standing.recognize -> LearnerSnapshot.WordStanding.Recognize
    LessonWord.Standing.recall -> LearnerSnapshot.WordStanding.Recall
    LessonWord.Standing.hold -> LearnerSnapshot.WordStanding.Hold
    LessonWord.Standing.retained -> LearnerSnapshot.WordStanding.Retained
    LessonWord.Standing.unknown_default_open_api -> null
}

private fun toTextTitle(text: TextTitle): LearnerSnapshot.TextTitle =
    LearnerSnapshot.TextTitle(id = TextId(text.id), title = text.title, fromLesson = LessonId(text.fromLessonId))

private fun toBandLine(line: LearnerBandLine): LearnerSnapshot.BandLine? {
    val band: PlacementBand = line.band.toBand() ?: return null
    return LearnerSnapshot.BandLine(band = band, count = line.count, total = line.total)
}

private fun toRetainedWords(words: LearnerRetainedWords): LearnerSnapshot.RetainedWords =
    LearnerSnapshot.RetainedWords(count = words.count, total = words.total)

private fun WireLearnerNextStep.toLearnerNextStep(): LearnerNextStep = when (this) {
    is WireLearnerNextStep.ReviewsWrapper ->
        LearnerNextStep.Reviews(
            count = value.count,
            readFirst = value.readFirst.map(::LessonId),
            nextLesson = value.lessonId?.let(::LessonId),
        )
    is WireLearnerNextStep.LessontostudyWrapper ->
        LearnerNextStep.LessonToStudy(lesson = LessonId(value.lessonId), text = value.text?.let(::toTextTitle))
    is WireLearnerNextStep.CaughtupWrapper -> LearnerNextStep.CaughtUp(text = value.text?.let(::toTextTitle))
}
