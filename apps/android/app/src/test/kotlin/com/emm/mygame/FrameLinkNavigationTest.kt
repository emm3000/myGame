package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.TextId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FrameLinkNavigationTest : SignedInScreenFixture() {

    private val learnLink: SemanticsMatcher =
        hasText(LEARN_LINK).and(hasClickAction()).and(!hasAnyAncestor(hasTestTag(NAVIGATION_BAR)))

    private val text: Destination = Destination.LessonsText(TextId("text-1"))

    private fun headerLink(): SemanticsNodeInteraction {
        waitFor(learnLink)
        return composeRule.onNode(learnLink)
    }

    @Test
    fun `a text's header draws the link that opens Learn`() {
        showing(Destination.Today, Destination.Lessons, text)

        headerLink().performClick()

        waitFor(hasText(LEARN_LINK).and(isHeading()))
        assertEquals(listOf<NavKey>(Destination.Today, Destination.Lessons), shownStack?.toList())
    }

    @Test
    fun `the system back button still pops one entry from a text`() {
        showing(Destination.Today, Destination.Lessons, text)
        headerLink()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(Destination.Today, Destination.Lessons), shownStack?.toList())
    }

    @Test
    fun `the header's link opens Learn while no learner is read yet`() {
        showing(Destination.Today, Destination.Lessons, text, learnerReads = 0)

        headerLink().performClick()

        waitFor(hasText(LEARN_LINK).and(isHeading()))
    }

    private companion object {
        const val LEARN_LINK: String = "Aprender"
    }
}
