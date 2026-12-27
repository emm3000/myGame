package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.feature.learning.words.LearnedWord
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface ReviewUiState {

    data object Loading : ReviewUiState

    data object Failed : ReviewUiState

    data object NoCards : ReviewUiState

    data class NothingDue(
        val dueAt: Instant,
        val isReviewDue: Boolean,
        val sitting: SittingEnd?,
        val wayOn: EndWayOn,
        val isTalkOffered: Boolean,
    ) : ReviewUiState {

        val canStartReviews: Boolean
            get() = isReviewDue || wayOn == EndWayOn.StartReviews

        val lessonToStart: LessonId?
            get() = (wayOn as? EndWayOn.StudyLesson)
                ?.takeUnless { step: EndWayOn.StudyLesson -> step.start == LessonStart.Waiting }
                ?.lesson
    }

    data class LessonReady(val lesson: LessonId, val number: Int?) : ReviewUiState

    data class Reviewing(
        val walked: Int,
        val dueCount: Int,
        val card: ReviewCard,
        val step: ReviewStep,
        val isDealtFromStack: Boolean,
        val isBackInDoubt: Boolean = false,
    ) : ReviewUiState {

        val isBusy: Boolean
            get() = step == ReviewStep.Checking || step == ReviewStep.Hinting

        val isRated: Boolean
            get() = step is ReviewStep.Correct || step == ReviewStep.Close || step is ReviewStep.Wrong

        val isWritable: Boolean
            get() = step != ReviewStep.Checking && !isRated

        val verdictFrame: String?
            get() = when (step) {
                is ReviewStep.Correct -> step.frame
                is ReviewStep.Wrong -> step.frame
                ReviewStep.Answering,
                ReviewStep.Checking,
                ReviewStep.Hinting,
                ReviewStep.NearMiss,
                is ReviewStep.Refused,
                ReviewStep.Unreachable,
                ReviewStep.Close,
                -> null
            }

        val isHeardFirst: Boolean
            get() = !isRated && (card as? ReviewCard.Recognition)?.isShown == false
    }

    sealed interface ReviewCard {

        val wordId: WordId

        val shownAnswer: String?

        val openSpan: Int?

        val hint: ReviewHint?

        val isHintable: Boolean

        data class Recognition(
            override val wordId: WordId,
            val word: String,
            val frame: List<FrameSpan>,
            val choices: List<ReviewChoice>,
            val chosen: ChoiceId?,
            override val openSpan: Int?,
            val isShown: Boolean,
            val listen: ListenState,
        ) : ReviewCard {

            override val shownAnswer: String?
                get() = choices.firstOrNull { choice: ReviewChoice -> choice.id == chosen }?.gloss

            override val hint: ReviewHint?
                get() = null

            override val isHintable: Boolean
                get() = false
        }

        data class Recall(
            override val wordId: WordId,
            val gloss: String,
            val gappedFrame: List<FrameSpan>,
            val typed: String,
            override val hint: ReviewHint?,
            override val openSpan: Int?,
            val listen: ListenState,
        ) : ReviewCard {

            override val shownAnswer: String
                get() = typed

            override val isHintable: Boolean
                get() = true
        }

        data class Sentence(
            override val wordId: WordId,
            val gloss: String,
            val gappedFrame: List<FrameSpan>,
            val typed: String,
            override val hint: ReviewHint?,
            override val openSpan: Int?,
            val stage: SentenceStage,
            val listen: ListenState,
        ) : ReviewCard {

            override val shownAnswer: String?
                get() = null

            override val isHintable: Boolean
                get() = stage !is SentenceStage.Compared
        }
    }

    sealed interface SentenceStage {

        data object Reading : SentenceStage

        data object Writing : SentenceStage

        data class Compared(val comparison: SentenceComparison) : SentenceStage
    }

    data class ListenState(val canListen: Boolean, val isSounding: Boolean)

    sealed interface ReviewStep {

        data object Answering : ReviewStep

        data object Checking : ReviewStep

        data object Hinting : ReviewStep

        data object NearMiss : ReviewStep

        data class Refused(val refusal: ReviewRefusal) : ReviewStep

        data object Unreachable : ReviewStep

        data class Correct(val retainedLesson: RetainedLesson?, val frame: String? = null) : ReviewStep

        data object Close : ReviewStep

        data class Wrong(val correct: String, val frame: String? = null) : ReviewStep
    }

    data class RetainedLesson(val number: Int?, val words: List<String>)

    data class SittingEnd(
        val firstTryCount: Int,
        val answeredCount: Int,
        val missed: List<MissedWord>,
        val learned: List<LearnedWord>,
    )

    data class MissedWord(
        val id: WordId,
        val word: String?,
        val gloss: String,
        val shown: ShownWord?,
        val remaining: Duration,
        val dueAt: Instant,
    )

    data class ShownWord(val meaning: LearnerWords.Meaning, val sentence: List<KeepGoingSpan>)

    enum class LessonStart {
        Idle,
        Waiting,
        LessonNotFound,
        LessonAlreadyStudied,
        Unreachable,
    }

    sealed interface EndWayOn {

        data object Reading : EndWayOn

        data class Practice(val words: List<WordId>) : EndWayOn

        data class GoOn(val lesson: LessonId) : EndWayOn

        data object StartReviews : EndWayOn

        data class StudyLesson(val lesson: LessonId, val number: Int, val start: LessonStart) : EndWayOn

        data object Home : EndWayOn
    }
}
