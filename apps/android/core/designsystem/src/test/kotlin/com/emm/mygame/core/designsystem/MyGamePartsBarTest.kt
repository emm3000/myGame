package com.emm.mygame.core.designsystem

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.designsystem.control.TRACK_FILL
import com.emm.mygame.core.designsystem.navigation.MyGamePartsBar
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGamePartsBarTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var closeCount: Int = 0

    private fun draw(openPart: Int, filled: Float) {
        composeRule.setContent {
            MyGameTheme {
                MyGamePartsBar(
                    partCount = 3,
                    openPart = openPart,
                    filled = filled,
                    closeLabel = "Close",
                    onClose = { closeCount += 1 },
                )
            }
        }
    }

    private fun fillWidths(): List<Int> = composeRule
        .onAllNodes(hasTestTag(TRACK_FILL), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { fill: SemanticsNode -> fill.size.width }

    @Test
    fun `fills the parts before the open one and leaves the parts after it empty`() {
        draw(openPart = 1, filled = 0f)

        assertEquals(listOf(true, false, false), fillWidths().map { width: Int -> width > 0 })
    }

    @Test
    fun `fills the open part by its own progress`() {
        draw(openPart = 1, filled = 0.5f)

        val (before: Int, open: Int) = fillWidths()

        assertEquals(before / 2f, open.toFloat(), 1f)
    }

    @Test
    fun `tells a screen reader the progress over every part`() {
        draw(openPart = 1, filled = 0.5f)

        composeRule
            .onNode(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(0.5f, 0f..1f),
                ),
            )
            .assertExists()
    }

    @Test
    fun `closes from a target of the least size, named for a screen reader`() {
        draw(openPart = 0, filled = 0f)

        composeRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(MyGameSizes.control)
            .assertHeightIsAtLeast(MyGameSizes.control)
            .performClick()

        assertEquals(1, closeCount)
    }
}
