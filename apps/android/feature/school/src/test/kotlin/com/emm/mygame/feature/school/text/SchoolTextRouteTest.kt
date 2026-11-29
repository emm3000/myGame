package com.emm.mygame.feature.school.text

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.town.TownTextRepository
import com.emm.mygame.core.model.town.TownTextResult
import com.emm.mygame.core.testing.FakeTownTextRepository
import com.emm.mygame.feature.school.schoolBindings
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
class SchoolTextRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val texts: FakeTownTextRepository = FakeTownTextRepository()

    private var noTownCount: Int = 0

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            schoolBindings,
            module {
                single<TownTextRepository> { texts }
            },
        )
    }

    @Test
    fun `draws the text the route was opened on`() {
        texts.answerText(TownTextResult.Read(courseText))

        showRoute(courseTextId)

        composeRule.waitUntil { isTitleShown() }
    }

    @Test
    fun `opens the text its destination gives`() {
        val destinationText: TextId = TextId("text-7")
        texts.answerText(TownTextResult.Read(courseText.copy(id = destinationText)))

        showRoute(destinationText)
        composeRule.waitUntil { texts.reads.isNotEmpty() }

        assertEquals(listOf(destinationText), texts.reads)
    }

    @Test
    fun `leaves for the town when the player holds none`() {
        texts.answerText(TownTextResult.NoTown)

        showRoute(courseTextId)
        composeRule.waitForIdle()

        assertEquals(1, noTownCount)
    }

    private fun isTitleShown(): Boolean =
        composeRule.onAllNodes(isHeading() and hasText("A New Course")).fetchSemanticsNodes().isNotEmpty()

    private fun showRoute(text: TextId) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    SchoolTextRoute(
                        text = text,
                        onNoTown = { noTownCount += 1 },
                        onSchoolOpen = {},
                    )
                }
            }
        }
    }
}
