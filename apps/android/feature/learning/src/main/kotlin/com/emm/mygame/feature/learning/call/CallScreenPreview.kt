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

private class CallStates : PreviewParameterProvider<CallUiState> {
    override val values: Sequence<CallUiState> = sequenceOf(
        previewOffer,
        previewOffer.copy(isAnswering = true),
        CallUiState.Refused(CallRefusal.TooFewPhrases),
        CallUiState.Refused(CallRefusal.BudgetSpent(nextAt = Instant.parse("2026-12-28T23:30:00Z"))),
        CallUiState.Unreachable,
    )
}

@PreviewMyGame
@Composable
private fun CallScreenPreview(@PreviewParameter(CallStates::class) state: CallUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
        MyGamePreviewSurface {
            CallScreen(state = state, onIntent = {}, onClose = {})
        }
    }
}
