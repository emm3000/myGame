package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.feature.learning.reviews.sitting.EndPorts
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertTrue
import kotlin.time.Instant

internal val nowhere: ReviewNavigation = ReviewNavigation(
    onPracticeOpen = {},
    onLessonOpen = {},
    onReviewsOpen = {},
    onTalkOpen = {},
    onHomeOpen = {},
    onClose = {},
)

internal val isPlaced: SemanticsMatcher = SemanticsMatcher("is placed") { node -> node.layoutInfo.isPlaced }

internal fun wayOn(label: String): SemanticsMatcher = hasTestTag(INK_PILL) and hasText(label)

internal val inScroll: SemanticsMatcher = hasAnyAncestor(hasScrollAction())

internal const val CUT_LINE: String =
    "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento."

internal fun ComposeContentTestRule.assertWhollyInView(line: String) {
    val screen: Rect = onAllNodes(isRoot()).onFirst().fetchSemanticsNode().boundsInRoot
    val drawn: SemanticsNode = onNodeWithText(line).fetchSemanticsNode()
    val top: Float = drawn.positionInRoot.y
    val bottom: Float = top + drawn.size.height
    assertTrue("$line is drawn from $top to $bottom of $screen", top >= screen.top && bottom <= screen.bottom)
}

internal const val PAST_A_DOUBLE_TAP: Long = 400

internal fun ComposeContentTestRule.waitPastADoubleTap() {
    mainClock.advanceTimeBy(PAST_A_DOUBLE_TAP)
    waitForIdle()
}

internal fun TestScope.openReview(
    learning: FakeLearningRepository,
    deviceNow: Instant = firstReadAt,
    learner: FakeLearnerRepository = FakeLearnerRepository(),
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    dealt: DealtReviews = DealtReviews.AllDue,
    words: FakeLearnerWordsRepository = FakeLearnerWordsRepository(),
    talks: FakeFinishedTalks = FakeFinishedTalks(),
    zone: ZoneId = ZoneOffset.UTC,
): ReviewViewModel {
    val endPorts = EndPorts(learner, words, talks)
    val viewModel: ReviewViewModel =
        ReviewViewModel(dealt, learning, endPorts, voice, TestClock(testScheduler, deviceNow), { zone })
    backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
    return viewModel
}

internal suspend fun ReceiveTurbine<ReviewUiState>.awaitReviewing(): ReviewUiState.Reviewing {
    var item: ReviewUiState = awaitItem()
    while (item !is ReviewUiState.Reviewing) item = awaitItem()
    return item
}

internal suspend fun ReceiveTurbine<ReviewUiState>.awaitStep(
    isWanted: (ReviewUiState.ReviewStep) -> Boolean,
): ReviewUiState.Reviewing {
    var reviewing: ReviewUiState.Reviewing = awaitReviewing()
    while (!isWanted(reviewing.step)) reviewing = awaitReviewing()
    return reviewing
}

internal fun dueNow(vararg due: DueReview): ReviewsReadResult = dueReading(due.toList(), readFirst = emptyList())

internal fun dueReading(due: List<DueReview>, readFirst: List<LessonId>): ReviewsReadResult =
    ReviewsReadResult.Read(DueReviews(due = due, readFirst = readFirst, nextDueAt = null, readAt = firstReadAt))

internal fun nothingDueUntil(nextDueAt: Instant): ReviewsReadResult = ReviewsReadResult.Read(
    DueReviews(due = emptyList(), readFirst = emptyList(), nextDueAt = nextDueAt, readAt = firstReadAt),
)

internal val firstReadAt: Instant = Instant.fromEpochMilliseconds(1_000_000)

internal val lessonTwo: LessonId = LessonId("lesson-2")

internal val coffeeRecall: DueReview.Recall = DueReview.Recall(
    wordId = WordId("lesson-2-1"),
    lesson = lessonTwo,
    dueAt = firstReadAt,
    gloss = "café",
    gappedFrame = plainFrame("He drinks ___ at nine."),
)

internal fun lessonOf(
    id: String,
    standings: List<WordStanding> = emptyList(),
): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = LessonId(id),
    theme = "home",
    topic = LearnerSnapshot.Topic.DayToDay,
    isStudied = standings.any { standing: WordStanding -> standing != WordStanding.NotStarted },
    isRetained = false,
    enteringWordCount = standings.size,
    readings = emptyList(),
    words = standings.mapIndexed { index: Int, standing: WordStanding ->
        LearnerSnapshot.Word(WordId("$id-${index + 1}"), word = null, standing)
    },
)

internal fun learnerReading(
    vararg lessons: LearnerSnapshot.Lesson,
    nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
): LearnerReadResult = LearnerReadResult.Read(
    LearnerSnapshot(
        lessons = lessons.toList(),
        texts = emptyList(),
        stableWordCount = 0,
        retainedWordCount = 0,
        nextStep = nextStep,
        nextDueAt = null,
        readAt = firstReadAt,
    ),
)

internal const val NO_VOICE: String =
    "Townword no puede usar una voz de inglés de Estados Unidos en tu teléfono ahora mismo."

internal val isButton: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

internal val quietListen: ReviewUiState.ListenState = ReviewUiState.ListenState(canListen = true, isSounding = false)

internal val schoolRecognition: DueReview.Recognition = DueReview.Recognition(
    wordId = WordId("lesson-1-2"),
    lesson = LessonId("lesson-1"),
    dueAt = firstReadAt,
    word = "school",
    frame = plainFrame("The kids walk to school."),
    choices = listOf(
        ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "dinero"),
        ReviewChoice(id = ChoiceId("4e5f6a7b"), gloss = "escuela"),
    ),
)

internal val homeRecall: DueReview.Recall = DueReview.Recall(
    wordId = WordId("lesson-1-1"),
    lesson = LessonId("lesson-1"),
    dueAt = firstReadAt,
    gloss = "casa",
    gappedFrame = plainFrame("She goes ___ at six."),
)

internal fun plainFrame(text: String): List<FrameSpan> = listOf(FrameSpan(text = text, support = null))
