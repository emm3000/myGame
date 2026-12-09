package com.emm.mygame.feature.school.words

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
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownReader
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.feature.school.firstLesson
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.schoolBindings
import com.emm.mygame.feature.school.secondLesson
import com.emm.mygame.feature.school.townOf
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

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val screenOwner: ScreenOwner = ScreenOwner()

    private val lessonOpenings: MutableList<Pair<LessonId, List<LessonId>>> = mutableListOf()

    private var noTownCount: Int = 0

    private val twoWords: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord, waterWord))))

    private val oneWordLeft: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(waterWord))))

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            schoolBindings,
            module {
                single<TownReader> { towns }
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
                                onNoTown = { noTownCount += 1 },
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

    private fun answerReads(town: TownSnapshot, readFirst: List<LessonId> = emptyList()) {
        towns.answerRead(TownReadResult.Read(town))
        learning.answerRead(readReviewsOf(readFirst))
    }

    private fun waitForLine(line: String) {
        composeRule.waitUntil { composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `shows the lesson of the walk its destination gives`() {
        answerReads(
            townOf(
                lessons = listOf(
                    lessonOf(readings = listOf(homeWord)),
                    lessonOf(id = secondLesson, readings = listOf(waterWord)),
                ),
            ),
        )

        showRoute(walk = LessonWalk(secondLesson, walked = emptyList()))
        waitForLine("I drink water.")

        assertEquals(0, composeRule.onAllNodes(hasText("This is my home.")).fetchSemanticsNodes().size)
    }

    @Test
    fun `reads again once on return from the background`() {
        answerReads(twoWords)
        showRoute()
        waitForLine("This is my home.")
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.CREATED) }
        answerReads(oneWordLeft)

        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        waitForLine("I drink water.")

        assertEquals(listOf(2, 2), listOf(towns.readCount, learning.readCount))
    }

    @Test
    fun `reads nothing more while the app stays in the foreground`() {
        answerReads(twoWords)
        showRoute()
        waitForLine("This is my home.")

        composeRule.waitForIdle()

        assertEquals(listOf(1, 1), listOf(towns.readCount, learning.readCount))
    }

    @Test
    fun `hands a town that is gone to the navigation`() {
        towns.answerRead(TownReadResult.NoTown)

        showRoute()
        composeRule.waitUntil { noTownCount == 1 }

        assertEquals(1, noTownCount)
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
