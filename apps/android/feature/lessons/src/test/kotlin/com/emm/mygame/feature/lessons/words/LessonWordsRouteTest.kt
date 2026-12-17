package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.feature.lessons.firstLesson
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.lessonsBindings
import com.emm.mygame.feature.lessons.secondLesson
import com.emm.mygame.feature.lessons.learnerOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class LessonWordsRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val screenOwner: ScreenOwner = ScreenOwner()

    private val lessonOpenings: MutableList<Pair<LessonId, List<LessonId>>> = mutableListOf()

    private val twoWords: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord, waterWord))))

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            lessonsBindings,
            module {
                single<LearnerRepository> { learner }
                single<LearningRepository> { learning }
                single<SentenceFeedbackRepository> { FakeSentenceFeedbackRepository() }
                single<Clock> { Clock.System }
                single<PhoneVoice> { FakePhoneVoice(canSpeak = true) }
                single<PhoneRecorder> { FakePhoneRecorder(isAllowed = true) }
            },
        )
    }

    private fun showRoute(walk: LessonWalk = LessonWalk(firstLesson, walked = emptyList())) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                CompositionLocalProvider(LocalLifecycleOwner provides screenOwner) {
                    MyGameTheme {
                        LessonWordsRoute(
                            walk = walk,
                            navigation = LessonWordsNavigation(
                                onLessonOpen = { lesson: LessonId, opened: List<LessonId> ->
                                    lessonOpenings += lesson to opened
                                },
                                onReviewsOpen = {},
                                onDone = {},
                                onRecordSettingsOpen = {},
                            ),
                            rememberRecordAsk = { { } },
                        )
                    }
                }
            }
        }
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        composeRule.waitForIdle()
    }

    private fun answerReads(read: LearnerSnapshot, readFirst: List<LessonId> = emptyList()) {
        learner.answerRead(LearnerReadResult.Read(read))
        learning.answerRead(readReviewsOf(readFirst))
    }

    private fun waitForLine(line: String) {
        composeRule.waitUntil { composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `shows the lesson of the walk its destination gives`() {
        answerReads(
            learnerOf(
                lessons = listOf(
                    learnerLessonOf(readings = listOf(homeWord)),
                    learnerLessonOf(id = secondLesson, readings = listOf(waterWord)),
                ),
            ),
        )

        showRoute(walk = LessonWalk(secondLesson, walked = emptyList()))
        waitForLine("I drink water.")

        assertEquals(0, composeRule.onAllNodes(hasText("This is my home.")).fetchSemanticsNodes().size)
    }

    @Test
    fun `reads nothing again on return from the background`() {
        answerReads(twoWords)
        showRoute()
        waitForLine("This is my home.")
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.CREATED) }

        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        composeRule.waitForIdle()

        assertEquals(listOf(1, 1), listOf(learner.readCount, learning.readCount))
    }

    @Test
    fun `reads nothing more while the app stays in the foreground`() {
        answerReads(twoWords)
        showRoute()
        waitForLine("This is my home.")

        composeRule.waitForIdle()

        assertEquals(listOf(1, 1), listOf(learner.readCount, learning.readCount))
    }

    @Test
    fun `hands the opened lessons to the next lesson of the walk`() {
        val walkedBefore: LessonId = LessonId("lesson-9")
        answerReads(twoWords, readFirst = listOf(firstLesson, secondLesson))
        showRoute(walk = LessonWalk(firstLesson, walked = listOf(walkedBefore)))
        waitForLine("Siguiente lección")

        composeRule.onNodeWithText("Siguiente lección").performScrollTo().performClick()

        assertEquals(listOf(secondLesson to listOf(walkedBefore, firstLesson)), lessonOpenings)
    }

    private class ScreenOwner : LifecycleOwner {

        private val registry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this)

        override val lifecycle: Lifecycle
            get() = registry

        fun move(state: Lifecycle.State) {
            registry.currentState = state
        }
    }
}
