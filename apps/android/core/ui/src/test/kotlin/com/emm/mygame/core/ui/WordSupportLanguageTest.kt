package com.emm.mygame.core.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.text.MyGameSupportLine
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.WordSupport
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WordSupportLanguageTest {

    @get:Rule
    val compose: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a support in an unknown language is drawn with no language tag`() {
        assertEquals(emptyList<LocaleList>(), localesDrawnFor(language = null))
    }

    @Test
    fun `a support in a known language is drawn with its tag`() {
        assertEquals(listOf(LocaleList("en")), localesDrawnFor(WordSupport.Language.English))
    }

    private fun localesDrawnFor(language: WordSupport.Language?): List<LocaleList> {
        val support = WordSupport(shown = WordSupport.Shown.Beside, text = DEFINITION, language = language)
        compose.setContent { MyGameTheme { MyGameSupportLine(support = support.toMyGameSupport()) } }
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        compose.onNodeWithText(DEFINITION)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> read(layouts) }
        val drawn: TextLayoutInput = layouts.single().layoutInput
        val spans: List<LocaleList?> =
            drawn.text.spanStyles.map { span: AnnotatedString.Range<SpanStyle> -> span.item.localeList }
        return (spans + drawn.style.localeList).filterNotNull()
    }

    private companion object {
        const val DEFINITION: String = "a hot drink"
    }
}
