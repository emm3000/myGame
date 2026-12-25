package com.emm.mygame.feature.lessons

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonCardTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val screen: PathScreenFixture = PathScreenFixture(composeRule)

    private fun learnerWith(vararg words: String?): LearnerSnapshot = learnerOf(
        lessons = listOf(
            learnerLessonOf().copy(
                words = words.mapIndexed { index: Int, word: String? ->
                    LearnerSnapshot.Word(WordId("word-$index"), word, LearnerSnapshot.WordStanding.Recognize)
                },
            ),
        ),
    )

    private fun inCard(line: String): SemanticsMatcher = hasText(line) and hasAnyAncestor(hasTestTag(PATH_CARD))

    private fun localeOf(line: String): LocaleList? {
        val drawn: AnnotatedString = composeRule.onNodeWithText(line, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        return drawn.spanStyles.singleOrNull()?.item?.localeList
    }

    @Test
    fun `a lesson's card shows its words`() {
        screen.show(learnerWith("team", "look into", "boss"))

        screen.inList(inCard("team, look into, boss")).assertExists()
    }

    @Test
    fun `a lesson's card counts the words kept for a near review`() {
        screen.show(learnerWith("team", null, null))

        screen.inList(inCard("2 más están cerca de su repaso")).assertExists()
    }

    @Test
    fun `a lesson's card says when every word is kept for a near review`() {
        screen.show(learnerWith(null, null))

        screen.inList(inCard("Estas palabras están cerca de su repaso")).assertExists()
    }

    @Test
    fun `a lesson's card with every word shown keeps none back`() {
        screen.show(learnerWith("team", "boss"))

        composeRule.onAllNodesWithText("cerca de su repaso", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a lesson's card names its three parts`() {
        screen.show(learnerWith("team"))

        listOf("1. Palabras", "2. En voz alta", "3. Repaso").forEach { part: String ->
            screen.inList(inCard(part)).assertExists()
        }
    }

    @Test
    fun `a screen reader reads a lesson's theme in English`() {
        screen.show(learnerWith("team"))

        assertEquals(LocaleList("en"), localeOf("A day at work"))
    }

    @Test
    fun `a screen reader reads a lesson's words in English`() {
        screen.show(learnerWith("team", "boss"))

        assertEquals(LocaleList("en"), localeOf("team, boss"))
    }

    @Test
    fun `a numbered part keeps its scaffold line's language`() {
        screen.show(learnerWith("team"), language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both))
        screen.inList(inCard("1. Words"))

        assertEquals(LocaleList("es"), localeOf("Palabras"))
    }
}
