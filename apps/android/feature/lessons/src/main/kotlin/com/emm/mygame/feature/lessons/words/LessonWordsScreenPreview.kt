package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.lessons.LessonsLanguages
import com.emm.mygame.core.ui.voice.VoiceControlsState
import kotlin.time.Instant

private val previewReading: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
    number = 1,
    theme = "A day at work",
    words = listOf(
        LearnerSnapshot.WordReading(
            id = WordId("word-home"),
            word = "home",
            frame = listOf(
                FrameSpan(text = "This ", support = null),
                FrameSpan(text = "is", support = previewSupport(WordSupport.Shown.OnTap, "es")),
                FrameSpan(text = " my home.", support = null),
            ),
            support = previewSupport(WordSupport.Shown.Beside, "hogar"),
        ),
        LearnerSnapshot.WordReading(
            id = WordId("word-water"),
            word = "water",
            frame = listOf(
                FrameSpan(text = "I ", support = null),
                FrameSpan(text = "drink", support = previewSupport(WordSupport.Shown.Beside, "beber")),
                FrameSpan(text = " water.", support = null),
            ),
            support = previewSupport(WordSupport.Shown.OnTap, "agua"),
        ),
    ),
    index = 0,
    wayOn = LessonWordsUiState.WayOn.Reviews,
    shownSupport = null,
    voice = VoiceControlsState(
        canListen = true,
        recorder = VoiceControlsState.Recorder.Ready,
        hasTake = false,
        sounding = null,
    ),
)

private fun previewSupport(shown: WordSupport.Shown, text: String): WordSupport =
    WordSupport(shown = shown, text = text, language = WordSupport.Language.Spanish)

private val previewDefinition: WordSupport = WordSupport(
    shown = WordSupport.Shown.OnTap,
    text = "clear liquid that people drink",
    language = WordSupport.Language.English,
)

private class LessonWordsUiStates : PreviewParameterProvider<LessonWordsUiState> {

    override val values: Sequence<LessonWordsUiState> = sequenceOf(
        previewReading,
        previewReading.copy(index = 1, wayOn = LessonWordsUiState.WayOn.Lesson(LessonId("lesson-2"))),
        previewReading.copy(index = 1, shownSupport = LessonWordsUiState.ShownSupport.Word),
        previewReading.copy(shownSupport = LessonWordsUiState.ShownSupport.Frame(spanIndex = 1)),
        previewReading.copy(
            words = previewReading.words.map { word: LearnerSnapshot.WordReading ->
                word.copy(support = previewDefinition)
            },
            shownSupport = LessonWordsUiState.ShownSupport.Word,
        ),
        LessonWordsUiState.NothingToRead,
        previewReading.copy(index = 1),
        previewReading.copy(ownSentence = OwnSentence("I go home after work.", OwnSentence.Check.Sending)),
        previewReading.copy(
            ownSentence = OwnSentence(
                text = "I goes home after work.",
                check = OwnSentence.Check.Answered(
                    result = SentenceFeedbackResult.Corrected("I go home after work."),
                    answeredAt = Instant.parse("2026-12-09T14:00:00Z"),
                ),
            ),
        ),
        LessonWordsUiState.Loading,
        LessonWordsUiState.Failed,
    )
}

@PreviewMyGame
@Composable
private fun LessonWordsScreenPreview(@PreviewParameter(LessonWordsUiStates::class) state: LessonWordsUiState) {
    MyGamePreviewSurface {
        LessonWordsScreen(
            state = state,
            onIntent = {},
            onWayOn = {},
            onDone = {},
        )
    }
}

@PreviewMyGame
@Composable
private fun LessonWordsScreenLanguagePreview(
    @PreviewParameter(LessonsLanguages::class) language: CopyLanguage,
) {
    ProvideCopyLanguage(language = language) {
        MyGamePreviewSurface {
            LessonWordsScreen(
                state = previewReading,
                onIntent = {},
                onWayOn = {},
                onDone = {},
            )
        }
    }
}

@PreviewMyGame
@Composable
private fun LessonWordsScreenBothPreview() {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)) {
        MyGamePreviewSurface {
            LessonWordsScreen(
                state = previewReading,
                onIntent = {},
                onWayOn = {},
                onDone = {},
            )
        }
    }
}
