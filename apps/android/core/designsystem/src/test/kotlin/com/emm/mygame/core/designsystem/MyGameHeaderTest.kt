package com.emm.mygame.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.height
import com.emm.mygame.core.designsystem.navigation.MyGameHeader
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSizes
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
class MyGameHeaderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `stands at the control height over content shorter than it`() {
        drawHeader(text = SHORT_NAME, style = MyGameTypography.caption)

        assertTrue(boundsOf(SHORT_NAME).height < MyGameSizes.control)
        composeRule.onNodeWithTag(HEADER).assertHeightIsEqualTo(MyGameSizes.control)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun `centers content shorter than the control height at the start of its row`() {
        drawHeader(text = SHORT_NAME, style = MyGameTypography.caption)

        val header: DpRect = composeRule.onNodeWithTag(HEADER).getUnclippedBoundsInRoot()
        val name: DpRect = boundsOf(SHORT_NAME)
        assertEquals(header.left, name.left)
        assertEquals((header.top + header.bottom).value, (name.top + name.bottom).value, ONE_PIXEL)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 2.0f)
    fun `leaves no room under content taller than the control height`() {
        drawHeader(text = LONG_NAME, style = MyGameTypography.title)

        val name: DpRect = boundsOf(LONG_NAME)
        assertTrue(name.height > MyGameSizes.control)
        composeRule.onNodeWithTag(HEADER).assertHeightIsEqualTo(name.height)
    }

    private fun drawHeader(text: String, style: TextStyle) {
        composeRule.setContent {
            MyGameTheme {
                MyGameHeader(modifier = Modifier.testTag(HEADER)) {
                    MyGameText(text = text, style = style, color = MyGameTheme.colors.ink)
                }
            }
        }
    }

    private fun boundsOf(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private companion object {
        const val HEADER: String = "header"
        const val ONE_PIXEL: Float = 1f
        const val SHORT_NAME: String = "Home"
        const val LONG_NAME: String = "Words you almost know and still need to review before the end of the week"
    }
}
