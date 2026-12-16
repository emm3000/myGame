package com.emm.mygame.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import com.emm.mygame.core.designsystem.art.MyGameArt
import com.emm.mygame.core.designsystem.art.MyGameArtTint
import com.emm.mygame.core.designsystem.art.MyGamePlaceArt
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ART_TAG: String = "art"

private val schoolAtLevelThree: MyGameArt =
    MyGameArt(drawable = R.drawable.designsystem_place_school_3, tint = MyGameArtTint.None)

@RunWith(RobolectricTestRunner::class)
class MyGamePlaceArtTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `keeps the silhouette at the proportions of its file`() {
        composeRule.setContent {
            MyGameTheme {
                MyGamePlaceArt(art = schoolAtLevelThree, risenFrom = null, modifier = Modifier.testTag(ART_TAG))
            }
        }

        val bounds: DpRect = composeRule.onNodeWithTag(ART_TAG).getUnclippedBoundsInRoot()
        val widthOverHeight: Float = (bounds.right - bounds.left) / (bounds.bottom - bounds.top)

        assertEquals(MyGameSizes.thumbnail, bounds.bottom - bounds.top)
        assertTrue(widthOverHeight in 0.69f..0.72f)
    }
}
