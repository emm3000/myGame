package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.feature.learning.learningBindings
import com.emm.mygame.feature.learning.reviews.sentence.homeComparison
import com.emm.mygame.feature.learning.reviews.sentence.homeSentence
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class ReviewRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val movableClock: MovableClock = MovableClock()

    private val appOwner: TestLifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            learningBindings,
            module {
                single<LearningRepository> { learning }
                single<LearnerRepository> { FakeLearnerRepository() }
                single<LearnerWordsRepository> { FakeLearnerWordsRepository() }
                single<FinishedTalks> { FakeFinishedTalks() }
                single<PhoneVoice> { voice }
                single<Clock> { movableClock }
            },
        )
    }

    private fun showNothingDueNearItsInstant() {
        learning.answerRead(nothingDueUntil(firstReadAt + NEAR_DUE))
        showRoute()
        waitForNothingDue()
    }

    private fun showRoute(drawnTree: State<Int> = mutableIntStateOf(0)) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                CompositionLocalProvider(LocalLifecycleOwner provides appOwner) {
                    MyGameTheme {
                        key(drawnTree.value) {
                            ReviewRoute(
                                dealt = DealtReviews.AllDue,
                                navigation = nowhere,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun waitForNothingDue() {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText("No tienes nada que repasar ahora.")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun passingTheDueInstantInTheBackground() {
        composeRule.runOnIdle { appOwner.currentState = Lifecycle.State.CREATED }
        movableClock.passed += NEAR_DUE + 1.seconds
        ShadowLooper.idleMainLooper(BACKGROUND_MINUTES, TimeUnit.MINUTES)
        composeRule.waitForIdle()
    }

    @Test
    fun `reads nothing at the due instant while the app is in the background`() {
        showNothingDueNearItsInstant()

        passingTheDueInstantInTheBackground()

        assertEquals(1, learning.readCount)
    }

    @Test
    fun `reads the reviews past the due instant on return from the background`() {
        showNothingDueNearItsInstant()
        passingTheDueInstantInTheBackground()

        composeRule.runOnIdle { appOwner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitUntil(WAIT_MILLIS) { learning.readCount > 1 }

        assertEquals(2, learning.readCount)
    }

    @Test
    fun `reads the reviews again on return when the first read was cut off`() {
        showRoute()
        composeRule.waitUntil(WAIT_MILLIS) { learning.readCount == 1 }
        composeRule.runOnIdle { appOwner.currentState = Lifecycle.State.CREATED }
        learning.answerRead(nothingDueUntil(firstReadAt + NEAR_DUE))

        composeRule.runOnIdle { appOwner.currentState = Lifecycle.State.RESUMED }
        waitForNothingDue()

        assertEquals(2, learning.readCount)
    }

    @Test
    fun `keeps the typed sentence when its screen is drawn anew, as a rotation draws it`() {
        val drawnTree: MutableIntState = mutableIntStateOf(0)
        learning.answerRead(dueNow(homeSentence))
        showRoute(drawnTree)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText("Escribir la frase")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Escribir la frase").performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("When do you")

        composeRule.runOnIdle { drawnTree.intValue += 1 }

        composeRule.onNode(hasSetTextAction() and hasText("When do you")).assertExists()
    }

    @Test
    fun `Listen is drawn quiet each time the review stops its voice`() {
        val comparedHome: DueReview.Sentence = homeSentence.copy(comparison = homeComparison)
        val nextCompared: DueReview.Sentence = comparedHome.copy(wordId = WordId("lesson-1-2"), gloss = "hogar")
        learning.answerRead(dueNow(comparedHome, nextCompared))
        showRoute()

        startListening()
        composeRule.runOnIdle { appOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { appOwner.currentState = Lifecycle.State.RESUMED }
        assertListenIsQuiet()

        startListening()
        learning.answerReview(ReviewAnswerResult.Answered(closeHome))
        learning.answerRead(dueNow(nextCompared))
        composeRule.waitPastADoubleTap()
        composeRule.onNodeWithText("Tenía la palabra").performScrollTo().performClick()
        waitForText("Siguiente")
        assertListenIsQuiet()

        startListening()
        composeRule.onNode(wayOn("Siguiente")).performScrollTo().performClick()
        waitForText("hogar")
        assertListenIsQuiet()
    }

    private fun startListening() {
        waitForText(LISTEN)
        composeRule.onNodeWithText(LISTEN).performScrollTo().performClick()
        composeRule.runOnIdle { voice.startSounding() }
        waitForText(STOP)
    }

    private fun assertListenIsQuiet() {
        composeRule.onNodeWithText(STOP).assertDoesNotExist()
        composeRule.onNodeWithText(LISTEN).assertExists()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private class MovableClock : Clock {

        var passed: Duration = Duration.ZERO

        override fun now(): Instant = firstReadAt + passed
    }

    private companion object {
        val NEAR_DUE: Duration = 30.seconds
        val closeHome: ReviewVerdict = ReviewVerdict.Close(word = "home", gloss = "casa", dueAt = firstReadAt)
        const val LISTEN: String = "Escuchar"
        const val STOP: String = "Detener"
        const val BACKGROUND_MINUTES: Long = 2
        const val WAIT_MILLIS: Long = 5_000
    }
}
