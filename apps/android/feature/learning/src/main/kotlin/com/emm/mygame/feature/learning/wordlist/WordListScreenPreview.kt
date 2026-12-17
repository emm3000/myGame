package com.emm.mygame.feature.learning.wordlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.words.WordGroup

private val previewListen: WordListUiState.Listen = WordListUiState.Listen(canListen = true, sounding = null)

private val previewWords: List<WordListUiState.ListedWord> = listOf(
    previewWord("deadline", "fecha límite", "We're not going to make the ", "."),
    previewWord("work out", "elaborar", "We can sit down and ", " a plan."),
)

private fun previewWord(word: String, meaning: String, before: String, after: String): WordListUiState.ListedWord =
    WordListUiState.ListedWord(
        id = WordId(word.replace(" ", "-")),
        word = word,
        meaning = LearnerWords.Meaning(text = meaning, language = WordSupport.Language.Spanish),
        sentence = listOf(before to false, word to true, after to false).map { (text: String, isReadWord: Boolean) ->
            KeepGoingSpan(span = FrameSpan(text = text, support = null), isReadWord = isReadWord)
        },
    )

private class WordListStates : PreviewParameterProvider<WordListUiState> {
    override val values: Sequence<WordListUiState> = sequenceOf(
        WordListUiState.Loading,
        WordListUiState.Failed,
        WordListUiState.Content(words = previewWords, keptCount = 2, listen = previewListen),
        WordListUiState.Content(words = emptyList(), keptCount = 3, listen = previewListen),
        WordListUiState.Content(words = emptyList(), keptCount = 0, listen = previewListen),
    )
}

@PreviewMyGame
@Composable
private fun WordListScreenPreview(@PreviewParameter(WordListStates::class) state: WordListUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)) {
        MyGamePreviewSurface {
            WordListScreen(group = WordGroup.ToWorkOn, state = state, onIntent = {})
        }
    }
}
