package com.emm.mygame.feature.learning.call

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import kotlin.time.Instant

private val previewOffer: CallUiState.Offered = CallUiState.Offered(
    phrases = listOf(
        CallPhrase(WordId("word-128"), text = "find out", meaning = "averiguar (preguntando)"),
        CallPhrase(WordId("word-151"), text = "come up", meaning = "idear (le sigue «with»)"),
        CallPhrase(WordId("word-227"), text = "turn out", meaning = "resultar"),
    ),
    isAnswering = false,
)

private val previewNow: Instant = Instant.parse("2026-12-28T00:27:00Z")

private val previewTurn: CallUiState.Ongoing = CallUiState.Ongoing(
    phrases = previewOffer.phrases,
    saidWords = emptySet(),
    line = "Finally! The client moved the demo to three o'clock today, and you're not at your desk. What happened?",
    isLineUnheard = false,
    reply = "",
    step = CallUiState.Step.Speaking,
)

private class CallStates : PreviewParameterProvider<CallUiState> {
    override val values: Sequence<CallUiState> = sequenceOf(
        previewOffer,
        previewOffer.copy(isAnswering = true),
        CallUiState.Refused(CallRefusal.TooFewPhrases),
        CallUiState.Refused(CallRefusal.BudgetSpent(nextAt = Instant.parse("2026-12-28T23:30:00Z"))),
        CallUiState.Unreachable,
        previewTurn,
        previewTurn.copy(step = CallUiState.Step.Replying),
        previewTurn.copy(step = CallUiState.Step.Replying, reply = "My car broke down. I'll find out what's missing."),
        previewTurn.copy(step = CallUiState.Step.Waiting, reply = "I can come up with a plan."),
        previewTurn.copy(step = CallUiState.Step.Replying, isLineUnheard = true),
        previewTurn.copy(step = CallUiState.Step.Unreadable, reply = "???"),
        previewTurn.copy(step = CallUiState.Step.Broken(canResend = true), reply = "I can come up with a plan."),
        previewTurn.copy(step = CallUiState.Step.Broken(canResend = false), reply = "I can come up with a plan."),
        previewTurn.copy(saidWords = setOf(WordId("word-151")), step = CallUiState.Step.Over),
        CallUiState.Ended(previewOffer.phrases, saidWords = setOf(WordId("word-151"))),
    )
}

@PreviewMyGame
@Composable
private fun CallScreenPreview(@PreviewParameter(CallStates::class) state: CallUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
        MyGamePreviewSurface {
            CallScreen(state = state, serverNow = { previewNow }, onIntent = {}, onClose = {})
        }
    }
}
