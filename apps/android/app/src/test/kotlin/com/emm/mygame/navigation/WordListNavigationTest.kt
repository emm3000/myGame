package com.emm.mygame.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.Destination
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WordListNavigationTest : AppNavigationFixture() {

    private val meTitle: SemanticsMatcher = hasText("Yo").and(isHeading())

    private val listTitle: SemanticsMatcher = hasText("Puedes leer").and(isHeading())

    private val bug: LearnerWords.Word = LearnerWords.Word(
        id = WordId("lesson-68-2"),
        standing = WordStanding.Recall,
        word = "bug",
        meaning = LearnerWords.Meaning(text = "error", language = WordSupport.Language.Spanish),
        sentence = listOf("Sorry, there's a " to false, "bug" to true, "." to false)
            .map { (text: String, isReadWord: Boolean) ->
                KeepGoingSpan(span = FrameSpan(text = text, support = null), isReadWord = isReadWord)
            },
    )

    private val oneToRead: LearnerWords = LearnerWords(
        words = listOf(bug),
        toWorkOn = emptyList(),
        toWorkOnKeptCount = 0,
        learnedLast = emptyList(),
        keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0),
    )

    private fun onTheListOfMe() {
        repeat(WORD_READS) { words.answerWords(LearnerWordsResult.Read(oneToRead)) }
        showingStack(Destination.Home, Destination.Me)
        waitedFor(hasText("Puedes leer: 1").and(hasClickAction())).performScrollTo().performClick()
        waitedFor(hasText(BUG_SENTENCE))
    }

    @Test
    fun `each count on Me opens its list`() {
        onTheListOfMe()

        waitedFor(listTitle).assertIsDisplayed()
    }

    @Test
    fun `the list keeps the bar, with the Me tab lit`() {
        onTheListOfMe()

        tab("Yo").assertIsSelected()
    }

    @Test
    fun `back returns to Me`() {
        onTheListOfMe()

        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }

        waitedFor(meTitle).assertIsDisplayed()
    }

    @Test
    fun `the header of the list leads back to Me`() {
        onTheListOfMe()

        waitedFor(hasText("Yo").and(hasClickAction()).and(!hasAnyAncestor(hasTestTag(NAVIGATION_BAR)))).performClick()

        waitedFor(meTitle).assertIsDisplayed()
    }

    @Test
    fun `a tab change closes the list`() {
        onTheListOfMe()
        learning.answerRead(noReviews)

        tab("Repaso").performClick()
        waitForReview()
        tab("Yo").performClick()

        waitedFor(meTitle).assertIsDisplayed()
        composeRule.onAllNodes(listTitle).assertCountEquals(0)
    }

    private companion object {
        const val WORD_READS: Int = 5
        const val BUG_SENTENCE: String = "Sorry, there's a bug."
    }
}
