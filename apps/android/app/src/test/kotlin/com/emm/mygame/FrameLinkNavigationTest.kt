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

    private val reviewLink: SemanticsMatcher =
        hasText(REVIEW_LINK).and(hasClickAction()).and(!hasAnyAncestor(hasTestTag(NAVIGATION_BAR)))

    private val text: Destination = Destination.LessonsText(TextId("text-1"))

    private fun headerLink(): SemanticsNodeInteraction {
        waitFor(reviewLink)
        return composeRule.onNode(reviewLink)
    }

    @Test
    fun `a text's header draws the link that opens Review`() {
        showing(Destination.Home, Destination.ReviewTab, text)

        headerLink().performClick()

        waitFor(hasText(REVIEW_LINK).and(isHeading()))
        assertEquals(listOf<NavKey>(Destination.Home, Destination.ReviewTab), shownStack?.toList())
    }

    @Test
    fun `the system back button still pops one entry from a text`() {
        showing(Destination.Home, Destination.ReviewTab, text)
        headerLink()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(Destination.Home, Destination.ReviewTab), shownStack?.toList())
    }

    @Test
    fun `the header's link opens Review while no learner is read yet`() {
        showing(Destination.Home, Destination.ReviewTab, text, learnerReads = 0)

        headerLink().performClick()

        waitFor(hasText(REVIEW_LINK).and(isHeading()))
    }

    private companion object {
        const val REVIEW_LINK: String = "Repaso"
    }
}
