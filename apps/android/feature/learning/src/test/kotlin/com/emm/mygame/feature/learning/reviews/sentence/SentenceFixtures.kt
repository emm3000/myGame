package com.emm.mygame.feature.learning.reviews.sentence

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.plainFrame
import com.emm.mygame.feature.learning.reviews.quietListen

internal const val GAPPED_FRAME: String = "When do you go ____?"

internal const val TYPED_SENTENCE: String = "When you go to home?"

internal val homeSentence: DueReview.Sentence = DueReview.Sentence(
    wordId = WordId("lesson-1-1"),
    lesson = LessonId("lesson-1"),
    dueAt = firstReadAt,
    gloss = "casa",
    gappedFrame = plainFrame(GAPPED_FRAME),
    comparison = null,
)

internal val homeComparison: SentenceComparison = SentenceComparison(
    word = "home",
    frame = listOf(
        SentenceComparison.FrameSpan(text = "When ", isMissed = false),
        SentenceComparison.FrameSpan(text = "do", isMissed = true),
        SentenceComparison.FrameSpan(text = " you go home?", isMissed = false),
    ),
    typed = listOf(
        SentenceComparison.TypedSpan(text = "When you go ", isExtra = false),
        SentenceComparison.TypedSpan(text = "to", isExtra = true),
        SentenceComparison.TypedSpan(text = " home?", isExtra = false),
    ),
)

internal val comparedStage: ReviewUiState.SentenceStage = ReviewUiState.SentenceStage.Compared(homeComparison)

internal val longComparedStage: ReviewUiState.SentenceStage = ReviewUiState.SentenceStage.Compared(
    SentenceComparison(
        word = "such as",
        frame = listOf(
            SentenceComparison.FrameSpan(text = "The town needs workers for places ", isMissed = false),
            SentenceComparison.FrameSpan(text = "such as", isMissed = true),
            SentenceComparison.FrameSpan(text = " the farm and the factory.", isMissed = false),
        ),
        typed = listOf(
            SentenceComparison.TypedSpan(text = "The town needs workers for places ", isExtra = false),
            SentenceComparison.TypedSpan(text = "like", isExtra = true),
            SentenceComparison.TypedSpan(text = " the farm and the factory.", isExtra = false),
        ),
    ),
)

internal fun recallingSentence(
    stage: ReviewUiState.SentenceStage,
    typed: String = "",
    step: ReviewUiState.ReviewStep = ReviewUiState.ReviewStep.Answering,
    listen: ReviewUiState.ListenState = quietListen,
): ReviewUiState.Reviewing = ReviewUiState.Reviewing(
    walked = 0,
    dueCount = 1,
    card = ReviewUiState.ReviewCard.Sentence(
        wordId = homeSentence.wordId,
        gloss = homeSentence.gloss,
        gappedFrame = homeSentence.gappedFrame,
        typed = typed,
        hint = null,
        openSpan = null,
        stage = stage,
        listen = listen,
    ),
    step = step,
    isDealtFromStack = false,
)
