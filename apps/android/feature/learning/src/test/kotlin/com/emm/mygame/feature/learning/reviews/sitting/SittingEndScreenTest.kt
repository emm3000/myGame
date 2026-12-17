package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.GO_OUTLINED_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.inScroll
import com.emm.mygame.feature.learning.reviews.nowhere
import com.emm.mygame.feature.learning.reviews.wayOn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class SittingEndScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phoneZone: TimeZone = TimeZone.getDefault()

    private val sent: MutableList<ReviewIntent> = mutableListOf()

    private val endedAt: Instant = Instant.parse("2026-12-16T15:30:00Z")

    private val missedCoffee: ReviewUiState.MissedWord = missedOf("coffee", "café", dueAt = endedAt + 10.minutes)

    private val missedTwoOfFour: ReviewUiState.SittingEnd = ReviewUiState.SittingEnd(
        firstTryCount = 2,
        answeredCount = 4,
        missed = listOf(missedCoffee, missedOf("school", "escuela", dueAt = endedAt + 1.days)),
    )

    private val missedTwenty: ReviewUiState.SittingEnd = ReviewUiState.SittingEnd(
        firstTryCount = 0,
        answeredCount = 20,
        missed = (1..20).map { number: Int -> missedOf("word $number", "palabra $number", dueAt = endedAt + 3.days) },
    )

    @Before
    fun setThePhoneToUtc() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun setThePhoneBack() {
        TimeZone.setDefault(phoneZone)
    }

    @Test
    fun `counts the words had at the first try of all the words answered`() {
        draw(endOf(missedTwoOfFour))

        composeRule.onNodeWithText("Tenías 2 de 4 palabras a la primera.").assertIsDisplayed()
    }

    @Test
    fun `counts one word in the singular`() {
        draw(endOf(ReviewUiState.SittingEnd(firstTryCount = 1, answeredCount = 1, missed = emptyList())))

        composeRule.onNodeWithText("Tenías 1 de 1 palabra a la primera.").assertIsDisplayed()
    }

    @Test
    fun `names each missed word with its meaning and when it comes back`() {
        draw(endOf(missedTwoOfFour))

        listOf(
            "Palabras que fallaste",
            "coffee",
            "café",
            "Siguiente repaso: 15:40",
            "school",
            "escuela",
            "Siguiente repaso: mañana 15:30",
        ).forEach { line: String ->
            composeRule.onNode(hasText(line), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `names the day of a missed word that comes back later than tomorrow`() {
        val later: ReviewUiState.MissedWord = missedOf("coffee", "café", dueAt = endedAt + 3.days)
        draw(endOf(missedTwoOfFour.copy(missed = listOf(later))))

        composeRule.onNode(hasText("Siguiente repaso: 19 dic 15:30"), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `heads no list of missed words when none was missed`() {
        draw(endOf(ReviewUiState.SittingEnd(firstTryCount = 4, answeredCount = 4, missed = emptyList())))

        composeRule.onAllNodesWithText("Palabras que fallaste").assertCountEquals(0)
    }

    @Test
    fun `counts nothing when nothing was answered`() {
        draw(endOf(sitting = null))

        composeRule.onAllNodesWithText("a la primera", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("No tienes nada que repasar ahora.").assertIsDisplayed()
    }

    @Test
    fun `starts the reviews from the button a due word adds`() {
        draw(endOf(missedTwoOfFour).copy(isReviewDue = true))

        composeRule.onNode(hasTestTag(GO_OUTLINED_PILL) and hasText("Empezar los repasos") and inScroll)
            .performScrollTo()
            .performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.StartTapped), sent)
    }

    @Test
    fun `draws no start button while no word is due`() {
        draw(endOf(missedTwoOfFour))

        composeRule.onAllNodesWithTag(GO_OUTLINED_PILL).assertCountEquals(0)
    }

    @Test
    fun `says a word came due in place of nothing due`() {
        draw(endOf(missedTwoOfFour).copy(isReviewDue = true))

        composeRule.onNodeWithText("Ya tienes palabras que repasar.").assertIsDisplayed()
        composeRule.onAllNodesWithText("No tienes nada que repasar ahora.").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `keeps both ways on in reach under twenty missed words at the largest font`() {
        draw(endOf(missedTwenty).copy(isReviewDue = true))

        composeRule.onNode(wayOn("Ir a Inicio")).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasTestTag(GO_OUTLINED_PILL)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `keeps the count and the missed words' title in the scaffold language in the English phase`() {
        composeRule.setContent {
            ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)) {
                MyGameTheme { ReviewScreen(state = endOf(missedTwoOfFour), onIntent = {}, navigation = nowhere) }
            }
        }

        composeRule.onNodeWithText("Tenías 2 de 4 palabras a la primera.").assertExists()
        composeRule.onNodeWithText("Palabras que fallaste").assertExists()
        composeRule.onNode(hasText("Next review: 3:40", substring = true), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `counts in English under none`() {
        composeRule.setContent {
            ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)) {
                MyGameTheme { ReviewScreen(state = endOf(missedTwoOfFour), onIntent = {}, navigation = nowhere) }
            }
        }

        composeRule.onNodeWithText("You had 2 of 4 words on the first try.").assertExists()
        composeRule.onNodeWithText("Words you missed").assertExists()
    }

    private fun missedOf(word: String, gloss: String, dueAt: Instant): ReviewUiState.MissedWord =
        ReviewUiState.MissedWord(
            id = WordId(word),
            word = word,
            gloss = gloss,
            shown = null,
            remaining = dueAt - endedAt,
            dueAt = dueAt,
        )

    private fun endOf(sitting: ReviewUiState.SittingEnd?): ReviewUiState.NothingDue =
        ReviewUiState.NothingDue(
            dueAt = endedAt + 10.minutes,
            isReviewDue = false,
            sitting = sitting,
            wayOn = ReviewUiState.EndWayOn.Home,
        )

    private fun draw(state: ReviewUiState) {
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = state, onIntent = sent::add, navigation = nowhere) }
        }
    }
}
