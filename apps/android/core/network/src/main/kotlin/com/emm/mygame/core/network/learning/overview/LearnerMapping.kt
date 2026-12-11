package com.emm.mygame.core.network.learning.overview

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.network.generated.models.LearnerBandLine
import com.emm.mygame.core.network.generated.models.LearnerLesson
import com.emm.mygame.core.network.generated.models.LearnerLessonToStudyStepText
import com.emm.mygame.core.network.generated.models.LearnerNextStep as WireLearnerNextStep
import com.emm.mygame.core.network.generated.models.LearnerOverview
import com.emm.mygame.core.network.generated.models.LearnerRetainedWords
import com.emm.mygame.core.network.generated.models.TownOverviewLessonsInnerWordsInner as WireLessonWord
import com.emm.mygame.core.network.generated.models.TownOverviewLessonsInnerWordsInnerReading as WireWordReading
import com.emm.mygame.core.network.generated.models.TownOverviewTextsInner
import com.emm.mygame.core.network.learning.toFrameSpans
import com.emm.mygame.core.network.learning.toWordSupport
import com.emm.mygame.core.network.placement.toBand
import com.emm.mygame.core.network.platform.toKotlinInstant

internal fun LearnerOverview.toLearnerSnapshot(): LearnerSnapshot = LearnerSnapshot(
    lessons = lessons.map(::toLesson),
    texts = texts.map(::toTextTitle),
    hasBandStarted = hasBandStarted,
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
    isStudied = lesson.isStudied,
    isRetained = lesson.isRetained,
    wordCount = lesson.words.size,
    enteringWordCount = lesson.enteringWordCount,
    readings = lesson.words.mapNotNull(::toWordReading),
    standings = lesson.words.mapNotNull { word: WireLessonWord -> word.standing.toWordStanding() },
)

private fun toWordReading(word: WireLessonWord): LearnerSnapshot.WordReading? {
    val shown: WireWordReading = word.reading ?: return null
    return LearnerSnapshot.WordReading(
        id = WordId(word.wordId),
        word = shown.word,
        frame = shown.frame.toFrameSpans(),
        support = word.support?.toWordSupport(),
    )
}

private fun WireLessonWord.Standing.toWordStanding(): LearnerSnapshot.WordStanding? = when (this) {
    WireLessonWord.Standing.notStarted -> LearnerSnapshot.WordStanding.NotStarted
    WireLessonWord.Standing.recognize -> LearnerSnapshot.WordStanding.Recognize
    WireLessonWord.Standing.recall -> LearnerSnapshot.WordStanding.Recall
    WireLessonWord.Standing.hold -> LearnerSnapshot.WordStanding.Hold
    WireLessonWord.Standing.retained -> LearnerSnapshot.WordStanding.Retained
    WireLessonWord.Standing.unknown_default_open_api -> null
}

private fun toTextTitle(text: TownOverviewTextsInner): LearnerSnapshot.TextTitle =
    LearnerSnapshot.TextTitle(id = TextId(text.id), title = text.title)

private fun toStepText(text: LearnerLessonToStudyStepText): LearnerSnapshot.TextTitle =
    LearnerSnapshot.TextTitle(id = TextId(text.id), title = text.title)

private fun toBandLine(line: LearnerBandLine): LearnerSnapshot.BandLine? {
    val band: PlacementBand = line.band.toBand() ?: return null
    return LearnerSnapshot.BandLine(band = band, count = line.count, total = line.total)
}

private fun toRetainedWords(words: LearnerRetainedWords): LearnerSnapshot.RetainedWords =
    LearnerSnapshot.RetainedWords(count = words.count, total = words.total)

private fun WireLearnerNextStep.toLearnerNextStep(): LearnerNextStep = when (this) {
    is WireLearnerNextStep.ReviewsWrapper ->
        LearnerNextStep.Reviews(count = value.count, readFirst = value.readFirst.map(::LessonId))
    is WireLearnerNextStep.LessontostudyWrapper ->
        LearnerNextStep.LessonToStudy(lesson = LessonId(value.lessonId), text = value.text?.let(::toStepText))
    is WireLearnerNextStep.CaughtupWrapper -> LearnerNextStep.CaughtUp(text = value.text?.let(::toStepText))
}
