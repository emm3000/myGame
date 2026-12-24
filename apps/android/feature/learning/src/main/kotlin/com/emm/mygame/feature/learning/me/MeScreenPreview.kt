package com.emm.mygame.feature.learning.me

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.words.LearnedWord
import com.emm.mygame.feature.learning.words.WordGroup

private val previewLearnedLast: List<LearnedWord> = listOf(
    previewLearned("Can you ", "pick up", " the kids from school?"),
    previewLearned("Can you give me an ", "example", "?"),
)

private val previewCounts: List<MeUiState.WordCount> = listOf(
    MeUiState.WordCount(WordGroup.ToWorkOn, count = 3),
    MeUiState.WordCount(WordGroup.CanRead, count = 38),
    MeUiState.WordCount(WordGroup.CanName, count = 121),
    MeUiState.WordCount(WordGroup.Learned, count = 201),
)

private fun previewLearned(before: String, word: String, after: String): LearnedWord = LearnedWord(
    word = word,
    sentence = listOf(before, word, after).map { text: String ->
        KeepGoingSpan(span = FrameSpan(text = text, support = null), isReadWord = text == word)
    },
)

private fun previewContent(lastRead: MeUiState.LastRead): MeUiState.Content =
    MeUiState.Content(learnedLast = emptyList(), counts = previewCounts, lastRead = lastRead)

private class MeStates : PreviewParameterProvider<MeUiState> {
    override val values: Sequence<MeUiState> = sequenceOf(
        MeUiState.Loading,
        MeUiState.Failed,
        previewContent(MeUiState.LastRead.Answered).copy(learnedLast = previewLearnedLast),
        previewContent(MeUiState.LastRead.Failed),
        previewContent(MeUiState.LastRead.Reading),
        previewContent(MeUiState.LastRead.Answered).copy(counts = emptyList()),
    )
}

@PreviewMyGame
@Composable
private fun MeScreenPreview(@PreviewParameter(MeStates::class) state: MeUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)) {
        MyGamePreviewSurface {
            MeScreen(
                state = state,
                onIntent = {},
                navigation = MeNavigation(onSettingsOpen = {}, onHomeOpen = {}, onListOpen = {}),
            )
        }
    }
}
