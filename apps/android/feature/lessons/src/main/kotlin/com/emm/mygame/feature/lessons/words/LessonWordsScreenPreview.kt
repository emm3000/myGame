package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.LessonsLanguages
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence
import kotlin.time.Instant

private val previewWords: List<LearnerSnapshot.WordReading> = listOf(
    LearnerSnapshot.WordReading(
        id = WordId("word-home"),
        word = "home",
        frame = listOf(
            previewSpan(text = "This "),
            previewSpan(text = "is", support = previewSupport(WordSupport.Shown.OnTap, "es")),
            previewSpan(text = " my "),
            previewSpan(text = "home", isReadWord = true),
            previewSpan(text = "."),
        ),
        support = previewSupport(WordSupport.Shown.Beside, "hogar"),
    ),
    LearnerSnapshot.WordReading(
        id = WordId("word-water"),
        word = "water",
        frame = listOf(
            previewSpan(text = "I "),
            previewSpan(text = "drink", support = previewSupport(WordSupport.Shown.Beside, "beber")),
            previewSpan(text = " "),
            previewSpan(text = "water", isReadWord = true),
            previewSpan(text = "."),
        ),
        support = previewSupport(WordSupport.Shown.OnTap, "agua"),
    ),
)

private val previewReading: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
    number = 1,
    theme = "A day at work",
    words = previewWords,
    index = 0,
    outLoudWords = previewWords,
    keptCount = 0,
    shownSupport = null,
    voice = VoiceControlsState(
        canListen = true,
        recorder = VoiceControlsState.Recorder.Ready,
        hasTake = false,
        sounding = null,
    ),
)

private val previewStudy: LessonVisit = LessonVisit.Study(LessonId("lesson-1"))

private val previewAgain: LessonVisit.Again =
    LessonVisit.Again(LessonId("lesson-1"), number = 1, theme = "A day at work")

private val previewOutLoud: LessonWordsUiState.OutLoud = previewReading.outLoud()

private fun previewSpan(text: String, support: WordSupport? = null, isReadWord: Boolean = false): KeepGoingSpan =
    KeepGoingSpan(span = FrameSpan(text = text, support = support), isReadWord = isReadWord)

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
        previewOutLoud,
        previewOutLoud.copy(isSaid = true),
        previewOutLoud.copy(isQuiet = true),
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
        previewOutLoud.copy(
            isSaid = true,
            ownSentence = OwnSentence("I go home after work.", OwnSentence.Check.Sending),
        ),
        previewOutLoud.copy(
            isSaid = true,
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
            visit = previewStudy,
            onIntent = {},
            onReviewsOpen = {},
            onHomeOpen = {},
            onClose = {},
        )
    }
}

private class StudyAgainUiStates : PreviewParameterProvider<LessonWordsUiState> {

    override val values: Sequence<LessonWordsUiState> = sequenceOf(
        previewReading.copy(keptCount = 3),
        previewOutLoud.copy(index = 1, isSaid = true),
        LessonWordsUiState.EveryWordKept(number = previewAgain.number, theme = previewAgain.theme),
    )
}

@PreviewMyGame
@Composable
private fun LessonWordsScreenAgainPreview(@PreviewParameter(StudyAgainUiStates::class) state: LessonWordsUiState) {
    MyGamePreviewSurface {
        LessonWordsScreen(
            state = state,
            visit = previewAgain,
            onIntent = {},
            onReviewsOpen = {},
            onHomeOpen = {},
            onClose = {},
        )
    }
}

private class PracticeUiStates : PreviewParameterProvider<LessonWordsUiState> {

    override val values: Sequence<LessonWordsUiState> = sequenceOf(
        previewOutLoud.copy(offersOwnSentence = false),
        previewOutLoud.copy(index = 1, isSaid = true, offersOwnSentence = false),
        LessonWordsUiState.NothingToPractice(keptCount = 2),
        LessonWordsUiState.Failed,
    )
}

@PreviewMyGame
@Composable
private fun LessonWordsScreenPracticePreview(@PreviewParameter(PracticeUiStates::class) state: LessonWordsUiState) {
    MyGamePreviewSurface {
        LessonWordsScreen(
            state = state,
            visit = LessonVisit.Practice,
            onIntent = {},
            onReviewsOpen = {},
            onHomeOpen = {},
            onClose = {},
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
                visit = previewStudy,
                onIntent = {},
                onReviewsOpen = {},
                onHomeOpen = {},
                onClose = {},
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
                visit = previewStudy,
                onIntent = {},
                onReviewsOpen = {},
                onHomeOpen = {},
                onClose = {},
            )
        }
    }
}
