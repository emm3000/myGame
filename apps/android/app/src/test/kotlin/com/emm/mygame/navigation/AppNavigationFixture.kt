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
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.Destination
import com.emm.mygame.FakeAppGraph
import com.emm.mygame.learnerLessonOf
import com.emm.mygame.learnerOf
import com.emm.mygame.learnerWordOf
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.guidance.NextStep
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakePlacementRepository
import com.emm.mygame.core.testing.FakeReportRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.lessonsDone
import com.emm.mygame.core.testing.townOf
import com.emm.mygame.fakePortBindings
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.koin.compose.KoinIsolatedContext
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal const val TOWN_HEADER: String = "Riverton · Pueblo"
internal const val LESSON_ONE_READY: String = "Lección 1 lista en"
internal const val NAMING_TITLE: String = "Ponle nombre a tu pueblo"
internal const val STUDYING_REFUND: String = "Si lo paras, la lección queda por estudiar y puedes volver a empezarla."
internal const val THREE_OF_FIVE: String = "3 de 5 palabras aprendidas"
internal const val READS_AVAILABLE: Int = 5
internal const val READS_ON_ARRIVAL: Int = 1
internal const val SESSION_READS: Int = 2
internal val NEAR_FINISH: Duration = 30.seconds
internal const val WAIT_MILLIS: Long = 5_000

abstract class AppNavigationFixture {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    protected val sessions: FakeSessionRepository = FakeSessionRepository()

    protected val towns: FakeTownRepository = FakeTownRepository()

    protected val learner: FakeLearnerRepository = FakeLearnerRepository()

    protected val learning: FakeLearningRepository = FakeLearningRepository()

    protected val reports: FakeReportRepository = FakeReportRepository()

    protected val placements: FakePlacementRepository = FakePlacementRepository()

    protected val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    protected val movableClock: MovableClock = MovableClock()

    protected val app: FakeAppGraph = FakeAppGraph(
        fakePortBindings(
            clock = movableClock,
            sessions = sessions,
            towns = towns,
            learner = learner,
            learning = learning,
            reports = reports,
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

    protected val threeOfFive: LearnerSnapshot.RetainedWords = LearnerSnapshot.RetainedWords(count = 3, total = 5)

    protected val firstLesson: LessonId = LessonId("lesson-1")

    protected val secondLesson: LessonId = LessonId("lesson-2")

    protected val waterWord: TownSnapshot.WordReading = wordReadingOf("water", "agua", "I drink water.")

    protected val waterToRead: LearnerSnapshot.WordReading = learnerWordOf("water", "agua", "I drink water.")

    protected val townToRead: LearnerSnapshot.WordReading = learnerWordOf("town", "pueblo", "We live in a town.")

    protected val walkReviews: ReviewsReadResult.Read = ReviewsReadResult.Read(
        DueReviews(due = emptyList(), readFirst = listOf(firstLesson, secondLesson), nextDueAt = null, readAt = readAt),
    )

    protected val reviewsDue: LearnerSnapshot
        get() = playedLearner(nextStep = LearnerNextStep.Reviews(count = 3, readFirst = emptyList()))

    protected val wordsToRead: LearnerSnapshot
        get() = playedLearner(nextStep = LearnerNextStep.Reviews(count = 5, readFirst = listOf(firstLesson)))

    protected val nothingDue: TownReport =
        TownReport(dueCount = 0, readFirst = emptyList(), nextDueAt = null, news = emptyList(), readAt = readAt)

    protected val threeDue: TownReport =
        TownReport(dueCount = 3, readFirst = emptyList(), nextDueAt = null, news = emptyList(), readAt = readAt)

    protected fun playedTown(
        inLearning: Int = 0,
        lessons: List<TownSnapshot.Lesson> = listOf(lessonOf(firstLesson, listOf(waterWord))),
        nextStep: NextStep = lessonsDone,
    ): TownSnapshot = townOf(
        readAt,
        nextStep = nextStep,
        lessons = lessons,
        inLearning = inLearning,
    )

    protected fun playedLearner(
        lessons: List<LearnerSnapshot.Lesson> = listOf(learnerLessonOf(firstLesson, listOf(waterToRead))),
        nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
        retainedWords: LearnerSnapshot.RetainedWords? = null,
    ): LearnerSnapshot = learnerOf(readAt, lessons = lessons, nextStep = nextStep, retainedWords = retainedWords)

    protected fun answeringTheLearner(read: LearnerSnapshot = playedLearner()) {
        repeat(READS_AVAILABLE) { learner.answerRead(LearnerReadResult.Read(read)) }
    }

    protected fun signedInAtTown(town: TownSnapshot = playedTown(), learnerRead: LearnerSnapshot = playedLearner()) {
        signedInReading(TownReadResult.Read(town), learnerRead)
        tab("Pueblo").performClick()
        waitForLine(TOWN_HEADER)
    }

    protected fun tab(label: String): SemanticsNodeInteraction =
        waitedFor(hasContentDescription(label).and(hasAnyAncestor(hasTestTag(NAVIGATION_BAR))).and(hasClickAction()))

    protected fun signedInReading(answer: TownReadResult, learnerRead: LearnerSnapshot = playedLearner()) {
        repeat(SESSION_READS) { sessions.answerRestore(verifiedSession) }
        repeat(READS_AVAILABLE) { towns.answerRead(answer) }
        answeringTheLearner(learnerRead)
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

    protected fun backLink(): SemanticsNodeInteraction = composeRule.onNodeWithText("Pueblo")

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

    protected fun assertLinksBackToTheTown() {
        backLink().performClick()
        waitForLine(TOWN_HEADER)
        composeRule.onAllNodesWithText("Pueblo").assertCountEquals(0)
    }

    protected fun showingStack(
        vararg destinations: Destination,
        town: TownSnapshot = playedTown(),
        townRead: TownReadResult = TownReadResult.Read(town),
        learnerRead: LearnerSnapshot = playedLearner(),
    ) {
        repeat(READS_AVAILABLE) { towns.answerRead(townRead) }
        answeringTheLearner(learnerRead)
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(*destinations),
                    )
                }
            }
        }
    }

    protected fun runningTown(lasting: Duration = 10.minutes): TownSnapshot =
        playedTown(nextStep = NextStep.LessonRunning(goal = null, text = null))
            .copy(lessonSlot = TownSnapshot.LessonSlot(firstLesson, readAt, readAt + lasting))

    protected fun onLessonOneNearItsFinish(vararg destinations: Destination) {
        showLessonOneNearItsFinish(*destinations)
        composeRule.waitUntil(WAIT_MILLIS) { towns.town.value != null }
    }

    protected fun showLessonOneNearItsFinish(vararg destinations: Destination) {
        repeat(READS_ON_ARRIVAL) { towns.answerRead(TownReadResult.Read(runningTown(lasting = NEAR_FINISH))) }
        answeringTheLearner()
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(*destinations),
                    )
                }
            }
        }
    }

    protected fun passingTheFinish() {
        movableClock.passed += NEAR_FINISH + 1.seconds
        ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)
        composeRule.waitUntil(WAIT_MILLIS) { towns.readCount > READS_ON_ARRIVAL }
        ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)
        composeRule.waitForIdle()
    }

    protected fun ring(name: String): SemanticsNodeInteraction = composeRule.onNodeWithText(name)

    protected fun waitForRing(name: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    protected fun onTheFirstLessonOfTheWalk(secondReadings: List<LearnerSnapshot.WordReading>) {
        repeat(2) { learning.answerRead(walkReviews) }
        val unreadFirst: NextStep = NextStep.Reviews(count = 3, readFirst = listOf(firstLesson, secondLesson))
        val walk: List<LearnerSnapshot.Lesson> = listOf(
            learnerLessonOf(firstLesson, listOf(waterToRead)),
            learnerLessonOf(secondLesson, secondReadings),
        )
        showingStack(
            Destination.Today,
            Destination.Town,
            Destination.LessonWords(firstLesson, walked = emptyList()),
            town = playedTown(lessons = listOf(lessonOf(firstLesson, listOf(waterWord))), nextStep = unreadFirst),
            learnerRead = playedLearner(lessons = walk),
        )
        waitForLine("I drink water.")
    }
}

class MovableClock : Clock {

    var passed: Duration = Duration.ZERO

    override fun now(): Instant = Clock.System.now() + passed
}

internal fun wordReadingOf(word: String, gloss: String, frame: String): TownSnapshot.WordReading =
    TownSnapshot.WordReading(
        id = WordId("word-$word"),
        word = word,
        frame = listOf(FrameSpan(text = frame, support = null)),
        support = WordSupport(
            shown = WordSupport.Shown.Beside,
            text = gloss,
            language = WordSupport.Language.Spanish,
        ),
    )

internal fun lessonOf(id: LessonId, readings: List<TownSnapshot.WordReading>): TownSnapshot.Lesson =
    TownSnapshot.Lesson(
        id = id,
        theme = "A day in town",
        duration = 150.seconds,
        requiredSchoolLevel = 1,
        skill = TownSnapshot.LessonSkill(TownResourceKind.Food, ratePercent = 5),
        isStudied = false,
        wordCount = 5,
        enteringWordCount = 5,
        readings = readings,
        standings = emptyList(),
    )
