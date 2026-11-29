package com.emm.mygame.feature.holdout

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.holdout.HoldoutCheckRepository
import com.emm.mygame.core.model.holdout.HoldoutCheckWeek
import com.emm.mygame.core.model.holdout.HoldoutChecksReadResult
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.testing.FakeHoldoutCheckRepository
import com.emm.mygame.core.testing.HoldoutCheckChange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HoldoutCheckRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val holdoutChecks: FakeHoldoutCheckRepository = FakeHoldoutCheckRepository()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            holdoutBindings,
            module {
                single<HoldoutCheckRepository> { holdoutChecks }
            },
        )
    }

    @Test
    fun `opens the check for the band and week its destination gives`() {
        holdoutChecks.answerRead(
            HoldoutChecksReadResult.Read(listOf(firstBandEighthWeekDue, secondBandTwentyFourthWeekDue)),
        )

        showRoute(PlacementBand.Second, HoldoutCheckWeek.TwentyFourth)
        composeRule.waitUntil { composeRule.onAllNodes(hasText(START)).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText(START).performScrollTo().performClick()
        composeRule.waitUntil { holdoutChecks.changes.isNotEmpty() }

        assertEquals(
            listOf(HoldoutCheckChange.Begin(PlacementBand.Second, HoldoutCheckWeek.TwentyFourth)),
            holdoutChecks.changes,
        )
    }

    private fun showRoute(band: PlacementBand, week: HoldoutCheckWeek) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    HoldoutCheckRoute(band = band, week = week, onEnd = {}, onDone = {})
                }
            }
        }
    }
}

private const val START: String = "Empezar la prueba"
