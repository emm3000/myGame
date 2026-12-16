package com.emm.mygame.feature.town

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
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
class TownRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val screenOwner: ScreenOwner = ScreenOwner()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            townBindings,
            module {
                single<TownRepository> { towns }
                single<Clock> { Clock.System }
            },
        )
    }

    private fun showHome() {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                CompositionLocalProvider(LocalLifecycleOwner provides screenOwner) {
                    MyGameTheme {
                        TownRoute(
                            navigation = TownNavigation(
                                onPlaceOpen = {},
                                onNewsOpen = {},
                                onSchoolOpen = {},
                            ),
                            place = TownBuildingKind.Office,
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

    private fun townWithOfficeAt(level: Int): TownSnapshot =
        townOf(places = placesOf(placeAt(TownBuildingKind.Office, level)), readAt = Clock.System.now())

    @Test
    fun `reads the town again on return from the background`() {
        towns.answerRead(TownReadResult.Read(townWithOfficeAt(level = 1)))
        showHome()
        waitForLine("Nivel 1")
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.CREATED) }
        towns.answerRead(TownReadResult.Read(townWithOfficeAt(level = 2)))

        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        waitForLine("Nivel 2")

        assertEquals(2, towns.readCount)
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
