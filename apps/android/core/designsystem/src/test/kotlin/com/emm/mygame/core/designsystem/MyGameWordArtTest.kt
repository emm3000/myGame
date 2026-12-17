package com.emm.mygame.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.emm.mygame.core.designsystem.art.MyGameWordArt
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.lightColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ART_TAG: String = "art"

@RunWith(RobolectricTestRunner::class)
class MyGameWordArtTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `tints a word's silhouette with on-block`() {
        composeRule.setContent {
            MyGameTheme {
                MyGameWordArt(
                    silhouette = R.drawable.designsystem_word_storage,
                    modifier = Modifier.testTag(ART_TAG),
                )
            }
        }

        val pixels: PixelMap = composeRule.onNodeWithTag(ART_TAG).captureToImage().toPixelMap()
        val center: Color = pixels[pixels.width / 2, pixels.height / 2]

        assertEquals(lightColors.onBlock, center)
    }
}
