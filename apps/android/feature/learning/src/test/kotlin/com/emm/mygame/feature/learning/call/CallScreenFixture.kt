package com.emm.mygame.feature.learning.call

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.testing.threeCallPhrases
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.call.CallUiState.Step
import org.junit.Rule

abstract class CallScreenFixture {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    protected val intents: MutableList<CallIntent> = mutableListOf()

    protected var closeCount: Int = 0

    protected val speaking: CallUiState.Ongoing = CallUiState.Ongoing(
        phrases = threeCallPhrases(),
        saidWords = emptySet(),
        line = "Finally! What happened?",
        isLineUnheard = false,
        reply = "",
        step = Step.Speaking,
    )

    protected val replying: CallUiState.Ongoing = speaking.copy(step = Step.Replying)

    protected val written: CallUiState.Ongoing = replying.copy(reply = "My car broke down.")

    protected val field: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Tu respuesta")

    protected val sendButton: SemanticsMatcher = hasText("Enviar") and hasClickAction()

    protected var drawn: CallUiState by mutableStateOf(speaking)

    protected var hostView: View? = null

    private fun take(intent: CallIntent) {
        intents += intent
        val ongoing: CallUiState.Ongoing = drawn as? CallUiState.Ongoing ?: return
        if (intent is CallIntent.ReplyChanged) drawn = ongoing.copy(reply = intent.text)
    }

    protected fun tap(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
    }

    protected fun linesInOrder(): List<String> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { line -> line.text } }

    protected fun draw(state: CallUiState) {
        drawn = state
        composeRule.setContent {
            hostView = LocalView.current
            MyGameTheme {
                ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
                    CallScreen(
                        state = drawn,
                        serverNow = { null },
                        onIntent = ::take,
                        onClose = { closeCount += 1 },
                    )
                }
            }
        }
    }
}
