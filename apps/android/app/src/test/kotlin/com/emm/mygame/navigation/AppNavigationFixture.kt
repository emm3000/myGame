package com.emm.mygame.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.Destination
import com.emm.mygame.FakeAppGraph
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakePlacementRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.fakePortBindings
import com.emm.mygame.learnerLessonOf
import com.emm.mygame.learnerOf
import com.emm.mygame.learnerWordOf
import kotlin.time.Instant
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.koin.compose.KoinIsolatedContext

internal const val READS_AVAILABLE: Int = 5
internal const val READS_ON_ARRIVAL: Int = 1
internal const val SETTINGS_READS: Int = 2
internal const val WAIT_MILLIS: Long = 5_000

abstract class AppNavigationFixture {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    protected val sessions: FakeSessionRepository = FakeSessionRepository()

    protected val learner: FakeLearnerRepository = FakeLearnerRepository()

    protected val learning: FakeLearningRepository = FakeLearningRepository()

    protected val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    protected val placements: FakePlacementRepository = FakePlacementRepository()

    protected val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    protected val clock: PassingClock = PassingClock()

    protected val app: FakeAppGraph = FakeAppGraph(
        fakePortBindings(
            clock = clock,
            sessions = sessions,
            learner = learner,
            learning = learning,
            learnerWords = words,
            placements = placements,
            voice = voice,
        ),
    )

    protected val readAt: Instant = Instant.parse("2026-11-05T10:00:00Z")

    protected val verifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("player@example.com", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
        )

    protected val noReviews: ReviewsReadResult.Read = ReviewsReadResult.Read(
        DueReviews(due = emptyList(), readFirst = emptyList(), nextDueAt = null, readAt = readAt),
    )

    private val backLink: SemanticsMatcher = hasText("Repaso").and(hasClickAction())

    private var backStack: NavBackStack<NavKey>? = null

    protected val firstLesson: LessonId = LessonId("lesson-1")

    protected val waterToRead: LearnerSnapshot.WordReading = learnerWordOf("water", "agua", "I drink water.")

    protected val reviewsDue: LearnerSnapshot
        get() = playedLearner(nextStep = reviewsStepOf(count = 3))

    protected val wordsToRead: LearnerSnapshot
        get() = playedLearner(
            nextStep = reviewsStepOf(count = 5, readFirst = listOf(firstLesson)),
        )

    protected fun playedLearner(
        lessons: List<LearnerSnapshot.Lesson> = listOf(learnerLessonOf(firstLesson, listOf(waterToRead))),
        nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
    ): LearnerSnapshot = learnerOf(readAt, lessons = lessons, nextStep = nextStep)

    protected fun answeringTheLearner(read: LearnerSnapshot = playedLearner(), times: Int = READS_AVAILABLE) {
        repeat(times) { learner.answerRead(LearnerReadResult.Read(read)) }
    }

    protected fun signedInOnSettings() {
        signedInReading()
        repeat(SETTINGS_READS) { sessions.answerRestore(verifiedSession) }
        tab("Yo").performClick()
        link("Ajustes").performClick()
        waitForLine("Salir")
    }

    protected fun tab(label: String): SemanticsNodeInteraction =
        waitedFor(hasContentDescription(label).and(hasAnyAncestor(hasTestTag(NAVIGATION_BAR))).and(hasClickAction()))

    protected fun signedInReading(
        learnerRead: LearnerSnapshot = playedLearner(),
        learnerReads: Int = READS_AVAILABLE,
    ) {
        sessions.answerRestore(verifiedSession)
        answeringTheLearner(learnerRead, times = learnerReads)
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(reminderTaps = emptyFlow(), mailedLinks = emptyFlow())
                }
            }
        }
    }

    protected fun waitForLine(line: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    protected fun waitForReview() {
        waitedFor(hasText("Repaso").and(isHeading()))
    }

    protected fun backLink(): SemanticsNodeInteraction = composeRule.onNode(backLink)

    protected fun waitedFor(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return composeRule.onNode(matcher)
    }

    protected fun link(label: String): SemanticsNodeInteraction = waitedFor(hasText(label).and(hasClickAction()))

    protected fun wayOn(label: String): SemanticsNodeInteraction {
        val go: SemanticsMatcher = hasTestTag(INK_PILL).and(hasText(label)).and(hasAnyAncestor(hasScrollAction()))
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(go).fetchSemanticsNodes().isNotEmpty() }
        return composeRule.onNode(go).performScrollTo()
    }

    protected fun assertLinksBackToReview() {
        backLink().performClick()
        waitForReview()
        composeRule.onAllNodes(backLink).assertCountEquals(0)
    }

    protected fun showingStack(
        vararg destinations: Destination,
        learnerRead: LearnerSnapshot = playedLearner(),
    ) {
        answeringTheLearner(learnerRead)
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(*destinations)
                            .also { stack: NavBackStack<NavKey> -> backStack = stack },
                    )
                }
            }
        }
    }

    protected fun shownStack(): List<NavKey> = composeRule.runOnIdle { checkNotNull(backStack).toList() }

    protected fun onTheFirstLesson() {
        showingStack(Destination.Home, Destination.ReviewTab, Destination.LessonWords(firstLesson))
        waitForLine("I drink water.")
    }
}
