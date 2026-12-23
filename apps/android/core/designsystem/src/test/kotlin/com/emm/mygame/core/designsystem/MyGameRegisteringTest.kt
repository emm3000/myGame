package com.emm.mygame.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.control.MyGameRegisteredRow
import com.emm.mygame.core.designsystem.control.MyGameRegistering
import com.emm.mygame.core.designsystem.control.MyGameTrack
import com.emm.mygame.core.designsystem.control.REGISTERING
import com.emm.mygame.core.designsystem.control.TRACK_FILL
import com.emm.mygame.core.designsystem.frame.MyGameBlock
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.frame.MyGameBlockStack
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameRegisteringTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `deals the next card off the stack`() {
        drawInFlight { MyGameBlockStack(nearHue = MyGameBlockHue.Mint, farHue = null, dealtKey = 1) { DealtCard() } }

        assertInFlight(MyGameRegisteredRow.Deal)
    }

    @Test
    fun `changes the card in place when nothing is dealt`() {
        drawInFlight { MyGameBlockStack(nearHue = MyGameBlockHue.Mint, farHue = null, dealtKey = null) { DealtCard() } }

        assertPlaysNothing()
    }

    @Test
    fun `moves the progress line in calm`() {
        var filled: Float by mutableFloatStateOf(0.5f)
        composeRule.setContent {
            MyGameTheme { MyGameTrack(filled = filled, color = MyGameTheme.colors.action, modifier = trackWidth) }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        filled = 1f
        composeRule.waitForIdle()
        repeat(times = 3) { composeRule.mainClock.advanceTimeByFrame() }

        val width: Dp = fillWidth()
        assertTrue(width > TRACK_WIDTH / 2 && width < TRACK_WIDTH)
    }

    private fun drawInFlight(row: @Composable () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { MyGameTheme { row() } }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun assertInFlight(row: MyGameRegisteredRow) {
        val registering: MyGameRegistering = registeringNode()
        assertEquals(row, registering.row)
        assertTrue(registering.fraction < 1f)
    }

    private fun assertPlaysNothing() {
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(REGISTERING), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .let { nodes -> assertTrue(nodes.isEmpty()) }
    }

    private fun registeringNode(): MyGameRegistering =
        composeRule.onNode(SemanticsMatcher.keyIsDefined(REGISTERING), useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[REGISTERING]

    private fun fillWidth(): Dp = composeRule.onNodeWithTag(TRACK_FILL, useUnmergedTree = true)
        .getUnclippedBoundsInRoot()
        .let { bounds -> bounds.right - bounds.left }

    private val trackWidth: Modifier = Modifier.width(TRACK_WIDTH)

    private companion object {
        val TRACK_WIDTH: Dp = 200.dp
    }
}

@Composable
internal fun DealtCard() {
    MyGameBlock(hue = MyGameBlockHue.Peach) {
        MyGameText(text = "word", style = MyGameTypography.body, color = MyGameTheme.colors.onBlock)
    }
}
