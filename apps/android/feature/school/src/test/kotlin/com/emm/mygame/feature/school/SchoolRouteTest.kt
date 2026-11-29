package com.emm.mygame.feature.school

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
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.testing.FakeTownRepository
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
class SchoolRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val screenOwner: ScreenOwner = ScreenOwner()

    private var noTownCount: Int = 0

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            schoolBindings,
            module {
                single<TownRepository> { towns }
                single<Clock> { Clock.System }
            },
        )
    }

    private fun showRoute() {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                CompositionLocalProvider(LocalLifecycleOwner provides screenOwner) {
                    MyGameTheme {
                        SchoolRoute(
                            onNoTown = { noTownCount += 1 },
                            onLessonOpen = {},
                            onLessonStart = {},
                            onTextOpen = {},
                            onReviewsOpen = {},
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
    fun `reads the town once on return from the background`() {
        towns.answerRead(TownReadResult.Read(townWithCap(10)))
        showRoute()
        waitForLine("Palabras en aprendizaje: 0 de 10")
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.CREATED) }
        towns.answerRead(TownReadResult.Read(townWithCap(20)))

        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        waitForLine("Palabras en aprendizaje: 0 de 20")

        assertEquals(2, towns.readCount)
    }

    @Test
    fun `reads nothing while the app stays in the foreground`() {
        towns.answerRead(TownReadResult.Read(townOf()))
        showRoute()
        waitForLine("Palabras en aprendizaje: 0 de 10")

        composeRule.onNodeWithText("Palabras en aprendizaje: 0 de 10").assertIsDisplayed()

        assertEquals(1, towns.readCount)
    }

    @Test
    fun `hands a town that is gone to the navigation`() {
        towns.answerRead(TownReadResult.NoTown)

        showRoute()
        composeRule.waitUntil { noTownCount == 1 }

        assertEquals(1, noTownCount)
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
