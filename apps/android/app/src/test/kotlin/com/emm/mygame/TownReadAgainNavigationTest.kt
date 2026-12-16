package com.emm.mygame

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.placement.Placement
import com.emm.mygame.core.model.placement.PlacementChangeResult
import com.emm.mygame.core.model.placement.PlacementReadResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TownReadAgainNavigationTest : SignedInScreenFixture() {

    @Test
    fun `a review answer reads the town again`() {
        val recall: DueReview.Recall = DueReview.Recall(
            wordId = WordId("lesson-1-1"),
            lesson = firstLesson,
            dueAt = readAt,
            gloss = "casa",
            gappedFrame = listOf(FrameSpan(text = "She goes ___ at six.", support = null)),
        )
        learning.answerRead(ReviewsReadResult.Read(noCards.copy(due = listOf(recall))))
        learning.answerReview(
            ReviewAnswerResult.Answered(ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = readAt)),
        )
        showing(Destination.Today, Destination.Town, Destination.Review)
        waitFor(hasSetTextAction())

        composeRule.onNode(hasSetTextAction()).performTextInput("house")
        composeRule.onNode(hasTestTag(INK_PILL).and(hasText("Comprobar"))).performScrollTo().performClick()

        composeRule.waitUntil(WAIT_MILLIS) { towns.sentAfterNowCount == 1 }
    }

    private fun skippingThePlacement() {
        placements.answerRead(PlacementReadResult.Read(Placement.Offered))
        placements.answerChange(PlacementChangeResult.Changed(Placement.Closed(emptyList())))
        showing(Destination.Today, Destination.Town, Destination.Placement)
        waitFor(hasText(SKIP_PLACEMENT))

        composeRule.onNode(hasText(SKIP_PLACEMENT)).performScrollTo().performClick()
    }

    @Test
    fun `the end of the placement reads the town again`() {
        skippingThePlacement()

        composeRule.waitUntil(WAIT_MILLIS) { towns.sentAfterNowCount == 1 }
    }

    @Test
    fun `a text opened with no town held reads no town`() {
        showing(Destination.Today, Destination.School, Destination.SchoolText(TextId("text-1")))
        waitFor(hasText(LEARN_LINK).and(hasClickAction()))
        composeRule.waitForIdle()

        assertEquals(0, towns.readCount)
    }

    private companion object {
        const val SKIP_PLACEMENT: String = "Saltar la prueba"
        const val LEARN_LINK: String = "Aprender"
    }
}
