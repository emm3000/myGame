package com.emm.mygame.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getAlignmentLinePosition
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import com.emm.mygame.core.designsystem.frame.FRAME_STYLE
import com.emm.mygame.core.designsystem.frame.MARKED_WORD
import com.emm.mygame.core.designsystem.frame.MyGameFrame
import com.emm.mygame.core.designsystem.frame.MyGameFramePiece
import com.emm.mygame.core.designsystem.frame.MyGameFrameText
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.MyGameWordSupport
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameFrameTextMarkTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val taps: MutableList<Int> = mutableListOf()

    private fun showFrame(
        pieces: List<MyGameFramePiece>,
        fontScale: Float? = null,
        isMarkUnderlined: Boolean = true,
        below: @Composable () -> Unit = {},
    ) {
        composeRule.setContent {
            val density: Density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale ?: density.fontScale)) {
                MyGameTheme {
                    Column(modifier = Modifier.fillMaxSize()) {
                        MyGameFrameText(
                            frame = MyGameFrame(pieces),
                            openPiece = null,
                            style = MyGameTypography.reading,
                            onPieceTap = { index: Int -> taps.add(index) },
                            isMarkUnderlined = isMarkUnderlined,
                        )
                        below()
                    }
                }
            }
        }
    }

    private fun markedWord(): SemanticsNodeInteraction =
        composeRule.onNode(SemanticsMatcher.keyIsDefined(MARKED_WORD), useUnmergedTree = true)

    private fun markedWeight(): FontWeight? = markedWord().fetchSemanticsNode().config[FRAME_STYLE].fontWeight

    private fun inkRunsOf(pixels: PixelMap, y: Int, xs: IntRange, ground: Color): List<IntRange> {
        val inked: List<Int> = xs.filter { x: Int -> x in 0 until pixels.width && pixels[x, y] != ground }
        return inked.fold(emptyList()) { runs: List<IntRange>, x: Int ->
            val last: IntRange? = runs.lastOrNull()
            if (last != null && last.last == x - 1) runs.dropLast(1) + listOf(last.first..x) else runs + listOf(x..x)
        }
    }

    private fun inkRowsBelowMarkedBaseline(): Map<Int, List<IntRange>> {
        val word: Rect = markedWord().fetchSemanticsNode().boundsInRoot
        val baseline: Float = with(composeRule.density) { markedWord().getAlignmentLinePosition(FirstBaseline).toPx() }
        val pixels: PixelMap = composeRule.onRoot().captureToImage().toPixelMap()
        val ground: Color = pixels[pixels.width - 1, pixels.height - 1]
        val reach: IntRange = word.left.toInt() - 1..word.right.toInt() + 1
        val belowBaseline: IntRange = (word.top + baseline).toInt() + 1 until pixels.height
        return belowBaseline.associateWith { y: Int -> inkRunsOf(pixels, y, reach, ground) }
    }

    private fun underlineUnderMarkedWord(): List<IntRange> =
        inkRowsBelowMarkedBaseline().values.maxByOrNull(List<IntRange>::size).orEmpty()

    private fun assertWholeUnderMarkedWord(dots: List<IntRange>) {
        val word: Rect = markedWord().fetchSemanticsNode().boundsInRoot
        val dot: Int = with(composeRule.density) { MyGameStrokeWidths.mark.roundToPx() }
        assertTrue("not dotted under $word: $dots", dots.size >= MIN_DOTS)
        assertTrue("starts short of $word: $dots", dots.first().first <= word.left + dot)
        assertTrue("ends short of $word: $dots", dots.last().last >= word.right - dot - 1)
    }

    @Test
    fun `draws a piece marked as the read word at weight 600`() {
        showFrame(walkFrame(support = null))

        assertEquals(FontWeight.W600, markedWeight())
    }

    @Test
    fun `draws a dotted underline whole under a piece marked as the read word`() {
        showFrame(walkFrame(support = null))

        assertWholeUnderMarkedWord(underlineUnderMarkedWord())
    }

    @Test
    fun `draws the read word at weight 600 over no line when its frame asks for none`() {
        showFrame(walkFrame(support = null), isMarkUnderlined = false)

        assertEquals(FontWeight.W600 to emptyList<IntRange>(), markedWeight() to underlineUnderMarkedWord())
    }

    @Test
    fun `keeps the dotted underline whole under the read word at font scale 2`() {
        showFrame(walkFrame(support = beside), fontScale = 2f)

        assertWholeUnderMarkedWord(underlineUnderMarkedWord())
    }

    @Test
    fun `keeps the unmarked pieces of a marked frame in the frame's style`() {
        showFrame(descenderReadWordFrame) {
            MyGameText(text = PAY_LEAD, style = MyGameTypography.reading, color = MyGameTheme.colors.onBlock)
        }

        val frame: Rect = composeRule.onNodeWithText(PAY_SENTENCE).fetchSemanticsNode().boundsInRoot
        val plain: Rect = composeRule.onNodeWithText(PAY_LEAD).fetchSemanticsNode().boundsInRoot
        val leadWidth: Int = (markedWord().fetchSemanticsNode().boundsInRoot.left - frame.left).toInt()
        val pixels: PixelMap = composeRule.onRoot().captureToImage().toPixelMap()
        val differing: List<Pair<Int, Int>> = (0 until plain.height.toInt()).flatMap { dy: Int ->
            (0 until leadWidth).map { dx: Int -> dx to dy }
        }.filter { (dx: Int, dy: Int) ->
            val framed: Color = pixels[frame.left.toInt() + dx, frame.top.toInt() + dy]
            framed != pixels[plain.left.toInt() + dx, plain.top.toInt() + dy]
        }
        assertTrue("the lead piece differs from plain text in the frame's style at $differing", differing.isEmpty())
    }

    @Test
    fun `draws the dots below the descenders`() {
        showFrame(descenderReadWordFrame)

        val rows: Map<Int, List<IntRange>> = inkRowsBelowMarkedBaseline()
        val dots: Int = rows.maxBy { (_, runs: List<IntRange>) -> runs.size }.key
        val clear: Set<Int> = rows.filter { (y: Int, runs: List<IntRange>) -> y < dots && runs.isEmpty() }.keys
        assertTrue("no clear row between the descenders and the dots at $dots: $rows", clear.isNotEmpty())
    }

    @Test
    fun `draws a read word on tap at weight 600`() {
        showFrame(walkFrame(support = onTap))

        assertEquals(FontWeight.W600, markedWeight())
    }

    @Test
    fun `keeps a read word on tap's solid underline, the link's cue`() {
        showFrame(walkFrame(support = onTap))

        val word: Rect = markedWord().fetchSemanticsNode().boundsInRoot
        val line: List<IntRange> = underlineUnderMarkedWord()
        assertEquals("not one solid line under $word: $line", 1, line.size)
        assertTrue("starts short of $word: $line", line.single().first <= word.left + 1)
        assertTrue("ends short of $word: $line", line.single().last >= word.right - 2)
    }

    @Test
    fun `marks only the piece marked as the read word`() {
        showFrame(walkFrame(support = beside))

        val marked: List<String> = composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(MARKED_WORD), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { node: SemanticsNode -> node.config[MARKED_WORD] }
        assertEquals(listOf("walk"), marked)
    }

    @Test
    fun `reads a frame with a marked piece as the same sentence`() {
        showFrame(walkFrame(support = beside))

        val spoken: AnnotatedString = composeRule.onNodeWithText("The kids walk caminar to school.")
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        assertEquals("The kids walk caminar to school.", spoken.text)
    }

    @Test
    fun `gives a read word on tap the same control-wide target`() {
        showFrame(walkFrame(support = onTap))
        val edge: Float = with(composeRule.density) { MyGameSizes.control.toPx() / 2 - 1 }

        composeRule.onNodeWithText("walk").assertHeightIsAtLeast(MyGameSizes.control)
        composeRule.onNodeWithText("walk").performTouchInput { click(Offset(centerX - edge, centerY)) }
        composeRule.onNodeWithText("walk").performTouchInput { click(Offset(centerX + edge, centerY)) }

        assertEquals(listOf(1, 1), taps)
    }

    private companion object {
        const val MIN_DOTS: Int = 4
        const val PAY_SENTENCE: String = "The pay is food."
        const val PAY_LEAD: String = "The "
        val beside: MyGameWordSupport = MyGameWordSupport(isOnTap = false, text = "caminar", languageTag = "es")
        val onTap: MyGameWordSupport = MyGameWordSupport(isOnTap = true, text = "to go on foot", languageTag = "en")

        val descenderReadWordFrame: List<MyGameFramePiece> = listOf(
            MyGameFramePiece(text = PAY_LEAD, support = null),
            MyGameFramePiece(text = "pay", support = null, isMarked = true),
            MyGameFramePiece(text = " is food.", support = null),
        )

        fun walkFrame(support: MyGameWordSupport?): List<MyGameFramePiece> = listOf(
            MyGameFramePiece(text = "The kids ", support = null),
            MyGameFramePiece(text = "walk", support = support, isMarked = true),
            MyGameFramePiece(text = " to school.", support = null),
        )
    }
}
