package com.emm.mygame.feature.school.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.model.town.LessonName
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.guidance.NextStepCard
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.school.SchoolLanguages
import com.emm.mygame.core.ui.voice.VoiceControlsState
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val previewNextStep: NextStepCard = NextStepCard(
    line = NextStepCard.Line.Lesson(number = 2),
    detail = null,
    countdown = null,
    action = NextStepCard.Action.Study(number = 2),
)

private val previewReading: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
    name = LessonName.Shelved(number = 1),
    theme = "A day in town",
    words = listOf(
        TownSnapshot.WordReading(
            id = WordId("word-home"),
            word = "home",
            frame = listOf(
                FrameSpan(text = "This ", support = null),
                FrameSpan(text = "is", support = previewSupport(WordSupport.Shown.OnTap, "es")),
                FrameSpan(text = " my home.", support = null),
            ),
            support = previewSupport(WordSupport.Shown.Beside, "hogar"),
        ),
        TownSnapshot.WordReading(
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
    remaining = 3.minutes,
    wayOn = null,
    shownSupport = null,
    voice = VoiceControlsState(
        canListen = true,
        recorder = VoiceControlsState.Recorder.Ready,
        hasTake = false,
        sounding = null,
    ),
    isNextStepThisLesson = false,
    nextStep = previewNextStep,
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
        previewReading.copy(index = 1, remaining = null, wayOn = LessonWordsUiState.WayOn.Reviews),
        previewReading.copy(index = 1, shownSupport = LessonWordsUiState.ShownSupport.Word),
        previewReading.copy(shownSupport = LessonWordsUiState.ShownSupport.Frame(spanIndex = 1)),
        previewReading.copy(
            words = previewReading.words.map { word: TownSnapshot.WordReading ->
                word.copy(support = previewDefinition)
            },
            shownSupport = LessonWordsUiState.ShownSupport.Word,
        ),
        previewReading.copy(name = LessonName.Released(PlacementBand.Second, set = 1), theme = null),
        LessonWordsUiState.NothingToRead(previewNextStep),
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
    @PreviewParameter(SchoolLanguages::class) language: CopyLanguage,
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
private fun LessonWordsScreenReleasedBothPreview() {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)) {
        MyGamePreviewSurface {
            LessonWordsScreen(
                state = previewReading.copy(name = LessonName.Released(PlacementBand.Second, set = 1), theme = null),
                onIntent = {},
                onWayOn = {},
                onDone = {},
            )
        }
    }
}
