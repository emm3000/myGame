package com.emm.mygame.feature.shell.ring

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownReader
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.townOf
import com.emm.mygame.feature.shell.shellBindings
import kotlin.time.Instant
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
class RetainedWordsRingTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            shellBindings,
            module {
                single<TownReader> { towns }
            },
        )
    }

    @Test
    fun `reads the town when its screen does not`() {
        towns.answerRead(TownReadResult.Read(townOf(readAt)))

        showRing(doesScreenReadTown = false)
        composeRule.waitUntil { towns.readCount == 1 }

        assertEquals(1, towns.readCount)
    }

    @Test
    fun `leaves the read to a screen that reads the town`() {
        showRing(doesScreenReadTown = true)
        composeRule.waitForIdle()

        assertEquals(0, towns.readCount)
    }

    private fun showRing(doesScreenReadTown: Boolean) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    RetainedWordsRing(doesScreenReadTown = doesScreenReadTown)
                }
            }
        }
    }
}

private val readAt: Instant = Instant.parse("2026-11-07T10:00:00Z")
