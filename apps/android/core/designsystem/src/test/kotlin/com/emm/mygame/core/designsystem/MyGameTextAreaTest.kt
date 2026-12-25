package com.emm.mygame.core.designsystem

import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.height
import com.emm.mygame.core.designsystem.field.MyGameTextField
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.field.MyGameTextArea
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SENTENCE_LABEL: String = "Your sentence"

private const val ONE_LINE_LABEL: String = "Your answer"

private const val LONG_LABEL: String = "Your long sentence"

private const val LONG_SENTENCE: String =
    "On Sundays I walk to the old harbor with my sister, and we watch the boats come home before dinner. " +
        "Then we buy bread at the corner bakery and carry it home through the park while the lights come on."

@RunWith(RobolectricTestRunner::class)
class MyGameTextAreaTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val untranslated: MyGameLabel = MyGameLabel(text = SENTENCE_LABEL, translation = null)

    private fun show(
        value: String,
        label: MyGameLabel = untranslated,
        isReadOnly: Boolean = false,
        onValueChange: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            MyGameTheme {
                MyGameTextArea(
                    value = value,
                    label = label,
                    isReadOnly = isReadOnly,
                    onValueChange = onValueChange,
                )
            }
        }
    }

    @Test
    fun `an empty text area stands taller than a one-line field`() {
        composeRule.setContent {
            MyGameTheme {
                Column {
                    MyGameTextArea(
                        value = "",
                        label = MyGameLabel(text = SENTENCE_LABEL, translation = null),
                        isReadOnly = false,
                        onValueChange = {},
                    )
                    MyGameTextField(
                        value = "",
                        label = ONE_LINE_LABEL,
                        isSecret = false,
                        isReadOnly = false,
                        keyboardOptions = KeyboardOptions.Default,
                        onValueChange = {},
                    )
                }
            }
        }

        val areaHeight: Dp = composeRule.onNodeWithContentDescription(SENTENCE_LABEL).getBoundsInRoot().height
        val fieldHeight: Dp = composeRule.onNodeWithContentDescription(ONE_LINE_LABEL).getBoundsInRoot().height
        assertTrue("the area is $areaHeight tall, a one-line field $fieldHeight", areaHeight > fieldHeight)
    }

    @Test
    fun `a sentence longer than its three lines grows the area`() {
        composeRule.setContent {
            MyGameTheme {
                Column {
                    MyGameTextArea(
                        value = "",
                        label = MyGameLabel(text = SENTENCE_LABEL, translation = null),
                        isReadOnly = false,
                        onValueChange = {},
                    )
                    MyGameTextArea(
                        value = LONG_SENTENCE,
                        label = MyGameLabel(text = LONG_LABEL, translation = null),
                        isReadOnly = false,
                        onValueChange = {},
                    )
                }
            }
        }

        val emptyHeight: Dp = composeRule.onNodeWithContentDescription(SENTENCE_LABEL).getBoundsInRoot().height
        val longHeight: Dp = composeRule.onNodeWithContentDescription(LONG_LABEL).getBoundsInRoot().height
        assertTrue("the long area is $longHeight tall, the empty one $emptyHeight", longHeight > emptyHeight)
    }

    @Test
    fun `typing hands the written text to its owner`() {
        var written: String = ""
        composeRule.setContent {
            var value: String by remember { mutableStateOf("") }
            MyGameTheme {
                MyGameTextArea(
                    value = value,
                    label = MyGameLabel(text = SENTENCE_LABEL, translation = null),
                    isReadOnly = false,
                    onValueChange = { next: String ->
                        value = next
                        written = next
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(SENTENCE_LABEL).performTextInput("I go home.")

        assertEquals("I go home.", written)
    }

    @Test
    fun `a read-only text area is announced as not editable`() {
        show(value = "I go home.", isReadOnly = true)

        composeRule.onNodeWithContentDescription(SENTENCE_LABEL)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.IsEditable, false))
    }

    @Test
    fun `reads a translated area's label once, English then Spanish`() {
        show(value = "", label = MyGameLabel(text = SENTENCE_LABEL, translation = "Tu frase"))

        composeRule.onAllNodesWithContentDescription("Your sentence\nTu frase").assertCountEquals(1)
        composeRule.onAllNodesWithText(SENTENCE_LABEL).assertCountEquals(0)
        composeRule.onAllNodesWithText("Tu frase").assertCountEquals(0)
    }

    @Test
    fun `keeps an untranslated area's label as its drawn line and its description`() {
        show(value = "", label = untranslated)

        composeRule.onAllNodesWithText(SENTENCE_LABEL).assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription(SENTENCE_LABEL).assertCountEquals(1)
    }

    @Test
    fun `asks the keyboard to capitalize sentences unless its owner says otherwise`() {
        assertEquals(InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, capitalizationAskedBy(keyboardOptions = null))
    }

    @Test
    fun `asks the keyboard for what its owner says`() {
        val plain = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false)

        assertEquals(0, capitalizationAskedBy(keyboardOptions = plain))
    }

    private fun capitalizationAskedBy(keyboardOptions: KeyboardOptions?): Int {
        var hostView: View? = null
        val label = MyGameLabel(text = SENTENCE_LABEL, translation = null)
        composeRule.setContent {
            hostView = LocalView.current
            MyGameTheme {
                if (keyboardOptions == null) {
                    MyGameTextArea(value = "", label = label, isReadOnly = false, onValueChange = {})
                } else {
                    MyGameTextArea(
                        value = "",
                        label = label,
                        isReadOnly = false,
                        onValueChange = {},
                        keyboardOptions = keyboardOptions,
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription(SENTENCE_LABEL).performClick()
        val keyboardRequest = EditorInfo()
        composeRule.runOnIdle { requireNotNull(hostView).onCreateInputConnection(keyboardRequest) }
        return keyboardRequest.inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    }
}
