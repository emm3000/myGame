package com.emm.mygame.feature.shell.bar

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.shell.learnerOf
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppNavigationBarTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the bar has Home, Review and Me, and Review carries the count of reviews due`() {
        showBar(CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        assertEquals(listOf("Home", "Review, Reviews due: 5", "Me"), saidByTheTabs().map(AnnotatedString::text))
    }

    @Test
    fun `the Review tab speaks what its count counts in English`() {
        showBar(CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        composeRule.onNodeWithText("Review, Reviews due: 5").assertExists()
    }

    @Test
    fun `the Review tab speaks what its count counts in Spanish`() {
        showBar(CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold))

        composeRule.onNodeWithText("Repaso, Repasos pendientes: 5").assertExists()
    }

    @Test
    fun `a tab with a count says all its English, then all its scaffold line, each in its language`() {
        showBar(CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both))

        val review: AnnotatedString = saidByTheTabs()[1]
        assertEquals("Review, Reviews due: 5\nRepaso, Repasos pendientes: 5", review.text)
        assertEquals(
            listOf(
                "Review, Reviews due: 5" to LocaleList("en"),
                "Repaso, Repasos pendientes: 5" to LocaleList("es"),
            ),
            review.spanStyles.map { span: AnnotatedString.Range<SpanStyle> ->
                review.text.substring(span.start, span.end).trim() to span.item.localeList
            },
        )
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .assertCountEquals(0)
    }

    private fun saidByTheTabs(): List<AnnotatedString> =
        composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .map { tab: SemanticsNode -> tab.config[SemanticsProperties.Text].single() }

    private fun showBar(language: CopyLanguage) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    AppNavigationBar(
                        open = Tab.Home,
                        learner = learnerOf(readAt, nextStep = fiveReviewsDue),
                        onTabOpen = {},
                    )
                }
            }
        }
    }
}

private val fiveReviewsDue: LearnerNextStep =
    reviewsStepOf(count = 5)

private val readAt: Instant = Instant.parse("2026-11-07T10:00:00Z")
