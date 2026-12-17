package com.emm.mygame.feature.lessons.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.texts.OpenText
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.voice.OpenSentence
import com.emm.mygame.core.ui.voice.VoiceControlsState

private fun previewSupport(shown: WordSupport.Shown, text: String, language: WordSupport.Language): WordSupport =
    WordSupport(shown = shown, text = text, language = language)

private val previewText: OpenText = OpenText(
    id = TextId("text-1"),
    title = "A New Course",
    sentences = listOf(
        listOf(
            FrameSpan(text = "I live in a little old ", support = null),
            FrameSpan(
                text = "house",
                support = previewSupport(WordSupport.Shown.Beside, "casa", WordSupport.Language.Spanish),
            ),
            FrameSpan(text = " by the river.", support = null),
        ),
        listOf(
            FrameSpan(text = "This fall I started a ", support = null),
            FrameSpan(
                text = "course",
                support = previewSupport(WordSupport.Shown.OnTap, "curso", WordSupport.Language.Spanish),
            ),
            FrameSpan(text = " at the school.", support = null),
        ),
        listOf(
            FrameSpan(text = "I went through the ", support = null),
            FrameSpan(
                text = "field",
                support = previewSupport(WordSupport.Shown.OnTap, "open land", WordSupport.Language.English),
            ),
            FrameSpan(text = ".", support = null),
        ),
    ),
)

private val previewOpenSentence: OpenSentence = OpenSentence(
    text = "This fall I started a course at the school.",
    voice = VoiceControlsState(
        canListen = true,
        recorder = VoiceControlsState.Recorder.Ready,
        hasTake = true,
        sounding = null,
    ),
)

private class LessonsTextUiStates : PreviewParameterProvider<LessonsTextUiState> {

    override val values: Sequence<LessonsTextUiState> = sequenceOf(
        LessonsTextUiState.Reading(previewText, tapped = null, open = null),
        LessonsTextUiState.Reading(previewText, tapped = ReadingSpan(sentence = 1, span = 1), open = null),
        LessonsTextUiState.Reading(previewText, tapped = ReadingSpan(sentence = 2, span = 1), open = null),
        LessonsTextUiState.Reading(previewText, tapped = null, open = previewOpenSentence),
        LessonsTextUiState.NotOpen,
        LessonsTextUiState.Loading,
        LessonsTextUiState.Failed,
    )
}

@PreviewMyGame
@Composable
private fun LessonsTextScreenPreview(@PreviewParameter(LessonsTextUiStates::class) state: LessonsTextUiState) {
    MyGamePreviewSurface {
        LessonsTextScreen(state = state, onIntent = {}, onLessonsOpen = {})
    }
}
