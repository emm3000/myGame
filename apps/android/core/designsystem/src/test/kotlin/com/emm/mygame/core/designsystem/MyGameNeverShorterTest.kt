package com.emm.mygame.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.frame.MyGameNeverShorter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val HOLDER: String = "HOLDER"

private const val BLOCK: String = "BLOCK"

private val short: Dp = 40.dp

private val tall: Dp = 120.dp

@RunWith(RobolectricTestRunner::class)
class MyGameNeverShorterTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var blockHeight: Dp by mutableStateOf(short)

    @Test
    fun `a block that gives way to a shorter one keeps the tallest height drawn`() {
        drawBlockOf(tall)

        blockHeight = short

        composeRule.onNodeWithTag(HOLDER).assertHeightIsEqualTo(tall)
    }

    @Test
    fun `a taller one makes it grow`() {
        drawBlockOf(short)

        blockHeight = tall

        composeRule.onNodeWithTag(HOLDER).assertHeightIsEqualTo(tall)
    }

    @Test
    fun `a height reached by growing is kept once the block gets shorter again`() {
        drawBlockOf(short)
        blockHeight = tall
        composeRule.waitForIdle()

        blockHeight = short

        composeRule.onNodeWithTag(HOLDER).assertHeightIsEqualTo(tall)
    }

    @Test
    fun `the shorter block is drawn at its own height inside the held one`() {
        drawBlockOf(tall)

        blockHeight = short

        composeRule.onNodeWithTag(BLOCK).assertHeightIsEqualTo(short)
    }

    private fun drawBlockOf(height: Dp) {
        blockHeight = height
        composeRule.setContent {
            MyGameNeverShorter(modifier = Modifier.testTag(HOLDER)) {
                Box(modifier = Modifier.testTag(BLOCK).fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(blockHeight))
                }
            }
        }
        composeRule.waitForIdle()
    }
}
