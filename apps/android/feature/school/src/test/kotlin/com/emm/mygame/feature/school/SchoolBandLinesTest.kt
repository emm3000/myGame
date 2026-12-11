package com.emm.mygame.feature.school

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SchoolBandLinesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private fun show(read: LearnerSnapshot) {
        val content: SchoolUiState.Content = schoolContentOf(read)
        composeRule.setContent {
            MyGameTheme {
                SchoolScreen(state = content, onIntent = {}, onLessonOpen = {}, onTextOpen = {}, onReviewsOpen = {})
            }
        }
    }

    private fun showing(line: String) {
        composeRule.onNodeWithText(line).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shows the held words of each started band`() {
        show(
            learnerOf(
                hasBandStarted = true,
                bandLines = listOf(
                    LearnerSnapshot.BandLine(PlacementBand.First, count = 12, total = 875),
                    LearnerSnapshot.BandLine(PlacementBand.Second, count = 0, total = 875),
                ),
            ),
        )

        showing("Banda 1: 12 de 875 palabras estudiadas")
        showing("Banda 2: 0 de 875 palabras estudiadas")
    }

    @Test
    fun `shows no band line before a band starts`() {
        show(learnerOf())

        composeRule.onAllNodesWithText("palabras estudiadas", substring = true).assertCountEquals(0)
    }
}
