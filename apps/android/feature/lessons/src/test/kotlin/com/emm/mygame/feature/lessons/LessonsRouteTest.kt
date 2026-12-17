package com.emm.mygame.feature.lessons

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h800dp")
class LessonsRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val screenOwner: ScreenOwner = ScreenOwner()

    private val lessonStarts: MutableList<LessonId> = mutableListOf()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            lessonsBindings,
            module {
                single<LearnerRepository> { learner }
                single<Clock> { Clock.System }
            },
        )
    }

    private fun showRoute() {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                CompositionLocalProvider(LocalLifecycleOwner provides screenOwner) {
                    MyGameTheme {
                        LessonsRoute(
                            onLessonOpen = {},
                            onLessonStart = { lesson: LessonId -> lessonStarts += lesson },
                            onTextOpen = {},
                            onReviewsOpen = {},
                            isOpen = { true },
                        )
                    }
                }
            }
        }
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        composeRule.waitForIdle()
    }

    private fun waitForLine(line: String) {
        composeRule.waitUntil { composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `reads the learner once on return from the background`() {
        learner.answerRead(LearnerReadResult.Read(learnerOf()))
        showRoute()
        waitForLine("Lección 1")
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.CREATED) }
        learner.answerRead(
            LearnerReadResult.Read(learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson)))),
        )

        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        waitForLine("Lección 2")

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `reads nothing while the app stays in the foreground`() {
        learner.answerRead(LearnerReadResult.Read(learnerOf()))
        showRoute()
        waitForLine("Lección 1")

        composeRule.onNodeWithText("Estudiar la lección 1").assertIsDisplayed()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `hands a started lesson to the navigation`() {
        learner.answerRead(LearnerReadResult.Read(learnerOf()))
        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))
        showRoute()
        waitForLine("Estudiar la lección 1")

        composeRule.onNodeWithText("Estudiar la lección 1").performScrollTo().performClick()
        composeRule.waitUntil { lessonStarts.isNotEmpty() }

        assertEquals(listOf(firstLesson), lessonStarts)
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
