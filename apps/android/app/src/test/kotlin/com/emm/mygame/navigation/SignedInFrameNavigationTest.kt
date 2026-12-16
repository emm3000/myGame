package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import com.emm.mygame.Destination
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.TextId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(ParameterizedRobolectricTestRunner::class)
class SignedInFrameNavigationTest(private val screen: Screen) : AppNavigationFixture() {

    enum class Screen(val stack: List<Destination>) {
        Today(listOf(Destination.Today)),
        Town(listOf(Destination.Today, Destination.Town)),
        School(listOf(Destination.Today, Destination.School)),
        Settings(listOf(Destination.Today, Destination.Settings)),
        SchoolText(listOf(Destination.Today, Destination.School, Destination.SchoolText(TextId("text-1")))),
    }

    @Test
    fun `no signed-in screen draws a dock`() {
        showingTheScreen()
        composeRule.onAllNodes(footGo, useUnmergedTree = true).assertCountEquals(0)
    }

    private fun showingTheScreen() {
        showingStack(*screen.stack.toTypedArray())
        composeRule.waitUntil(WAIT_MILLIS) { learner.readCount > 0 }
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        composeRule.waitForIdle()
    }

    private val outsideContent: SemanticsMatcher =
        !hasAnyAncestor(hasScrollAction()) and !hasAnyAncestor(hasTestTag(NAVIGATION_BAR))

    private val footGo: SemanticsMatcher = hasTestTag(INK_PILL) and outsideContent

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun screens(): List<Screen> = Screen.entries
    }
}
