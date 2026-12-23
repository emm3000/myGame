package com.emm.mygame.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MyGameTabHeaderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `sets the end content at the end of the title's row`() {
        drawHeader(title = MyGameLabel(text = TITLE, translation = null))

        val title: DpRect = boundsOf(TITLE)
        val end: DpRect = boundsOf(END_LINE)
        assertEquals(360f, end.right.value, HALF_PIXEL)
        assertEquals(centerOf(title), centerOf(end), HALF_PIXEL)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `stacks the end content under a title that would take three lines beside it`() {
        drawHeader(title = MyGameLabel(text = LONG_TITLE, translation = null))

        val end: DpRect = boundsOf(END_LINE)
        assertEquals(0f, end.left.value, HALF_PIXEL)
        assertTrue("the end content sits under the title", end.top >= boundsOf(LONG_TITLE).bottom)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 2.0f)
    fun `stacks the end content under the title when a word would break beside it`() {
        drawHeader(title = MyGameLabel(text = LONG_WORD, translation = null))

        val end: DpRect = boundsOf(END_LINE)
        assertEquals(0f, end.left.value, HALF_PIXEL)
        assertTrue("the end content sits under the title", end.top >= boundsOf(LONG_WORD).bottom)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `gives the title its width before the end content's line`() {
        drawHeader(title = MyGameLabel(text = SOME_WORDS_TITLE, translation = null))

        assertEquals(1, titleLayout(SOME_WORDS_TITLE).lineCount)
        assertTrue("the end content ends the title's row", boundsOf(END_LINE).left >= boundsOf(SOME_WORDS_TITLE).right)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 2.0f)
    fun `sets a title of some words on at most two lines beside the end content or stacks them`() {
        drawHeader(title = MyGameLabel(text = SOME_WORDS_TITLE, translation = null))

        val end: DpRect = boundsOf(END_LINE)
        val isBesideOnTwoLines: Boolean =
            titleLayout(SOME_WORDS_TITLE).lineCount <= 2 && end.left >= boundsOf(SOME_WORDS_TITLE).right
        val isStacked: Boolean = end.left.value < HALF_PIXEL && end.top >= boundsOf(SOME_WORDS_TITLE).bottom
        assertTrue("the title takes two lines at most, or stacks", isBesideOnTwoLines || isStacked)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `centers end content of odd height on a title of even height to the pixel`() {
        composeRule.setContent {
            MyGameTheme {
                MyGameTabHeader(title = MyGameLabel(text = TITLE, translation = null), end = { OddEnd() })
            }
        }

        val title: Rect = pixelBoundsOf(composeRule.onNodeWithText(TITLE))
        val end: Rect = pixelBoundsOf(composeRule.onNodeWithTag(END))
        assertEquals(32f, title.height, 0f)
        assertEquals(21f, end.height, 0f)
        assertEquals(0f, title.top, 0f)
        assertEquals(5f, end.top, 0f)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `stands as tall as a title taller than its end content`() {
        drawHeaderWithEndOf(side = 21.dp)

        assertEquals(32f, pixelBoundsOf(composeRule.onNodeWithTag(HEADER)).height, 0f)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `stands as tall as end content taller than its title`() {
        drawHeaderWithEndOf(side = 48.dp)

        assertEquals(48f, pixelBoundsOf(composeRule.onNodeWithTag(HEADER)).height, 0f)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `stands as tall as its title plus the end content stacked under it`() {
        drawHeader(title = MyGameLabel(text = LONG_TITLE, translation = null))

        val header: DpRect = composeRule.onNodeWithTag(HEADER).getUnclippedBoundsInRoot()
        val stackedHeight: Dp = boundsOf(LONG_TITLE).height + MyGameSpacing.step2 + boundsOf(END_LINE).height
        assertEquals(stackedHeight.value, header.height.value, HALF_PIXEL)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `reads a translated title as one heading`() {
        drawHeader(title = MyGameLabel(text = TITLE, translation = TRANSLATION))

        composeRule.onAllNodes(isHeading()).assertCountEquals(1)
        composeRule.onAllNodes(isHeading() and hasText(TITLE) and hasText(TRANSLATION)).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `draws the title in the headline style`() {
        drawHeader(title = MyGameLabel(text = TITLE, translation = null))

        val layout: TextLayoutResult = titleLayout(TITLE)
        assertEquals(MyGameTypography.headline.fontSize, layout.layoutInput.style.fontSize)
        assertEquals(MyGameTypography.headline.fontWeight, layout.layoutInput.style.fontWeight)
    }

    private fun titleLayout(text: String): TextLayoutResult {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNodeWithText(text, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.single()
    }

    private fun drawHeader(title: MyGameLabel) {
        composeRule.setContent {
            MyGameTheme {
                MyGameTabHeader(
                    title = title,
                    modifier = Modifier.testTag(HEADER),
                    end = {
                        MyGameText(
                            text = END_LINE,
                            style = MyGameTypography.caption,
                            color = MyGameTheme.colors.inkMuted,
                        )
                    },
                )
            }
        }
    }

    private fun drawHeaderWithEndOf(side: Dp) {
        composeRule.setContent {
            MyGameTheme {
                MyGameTabHeader(
                    title = MyGameLabel(text = TITLE, translation = null),
                    modifier = Modifier.testTag(HEADER),
                    end = { Box(modifier = Modifier.size(side)) },
                )
            }
        }
    }

    private fun pixelBoundsOf(node: SemanticsNodeInteraction): Rect = node.fetchSemanticsNode().boundsInRoot

    @Composable
    private fun OddEnd() {
        val side: Dp = with(LocalDensity.current) { ODD_END_PIXELS.toDp() }
        Box(modifier = Modifier.size(side).testTag(END))
    }

    private fun centerOf(bounds: DpRect): Float = (bounds.top.value + bounds.bottom.value) / 2

    private fun boundsOf(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private companion object {
        const val HALF_PIXEL: Float = 0.5f
        const val HEADER: String = "header"
        const val END: String = "end"
        const val ODD_END_PIXELS: Int = 21
        const val TITLE: String = "Review"
        const val TRANSLATION: String = "Repaso"
        const val LONG_TITLE: String = "Words you almost know and still need to review this week"
        const val LONG_WORD: String = "Pronunciation"
        const val SOME_WORDS_TITLE: String = "Words to work on"
        const val END_LINE: String = "12 words learned so far this week"
    }
}
