package com.emm.mygame.feature.lessons.words

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLessonReadingRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.firstLesson
import com.emm.mygame.feature.lessons.readInstant
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal val homeWord: LearnerSnapshot.WordReading =
    wordReadingOf(word = "home", gloss = "hogar", frame = "This is my home.")

internal val waterWord: LearnerSnapshot.WordReading =
    wordReadingOf(word = "water", gloss = "agua", frame = "I drink water.")

internal val farmWord: LearnerSnapshot.WordReading =
    wordReadingOf(word = "farm", gloss = "granja", frame = "The farm is big.")

internal val firstStudy: LessonVisit = LessonVisit.Study(firstLesson)

internal val studyAgain: LessonVisit.Again =
    LessonVisit.Again(lesson = firstLesson, number = 3, theme = "A day at work")

internal val quietVoice: VoiceControlsState = VoiceControlsState(
    canListen = true,
    recorder = VoiceControlsState.Recorder.Ready,
    hasTake = false,
    sounding = null,
)

internal fun wordReadingOf(word: String, gloss: String, frame: String): LearnerSnapshot.WordReading =
    LearnerSnapshot.WordReading(
        id = WordId("word-$word"),
        word = word,
        frame = markedFrameOf(frame = frame, readWord = word),
        support = WordSupport(shown = WordSupport.Shown.Beside, text = gloss, language = WordSupport.Language.Spanish),
    )

internal fun markedFrameOf(frame: String, readWord: String): List<KeepGoingSpan> {
    val (before: String, after: String) = frame.split(readWord, limit = 2)
    return listOf(
        plainSpanOf(before),
        KeepGoingSpan(span = FrameSpan(text = readWord, support = null), isReadWord = true),
        plainSpanOf(after),
    )
}

internal fun plainSpanOf(text: String, support: WordSupport? = null): KeepGoingSpan =
    KeepGoingSpan(span = FrameSpan(text = text, support = support), isReadWord = false)

internal fun readingOf(viewModel: LessonWordsViewModel): LessonWordsUiState.Reading =
    viewModel.state.value as LessonWordsUiState.Reading

internal fun outLoudOf(viewModel: LessonWordsViewModel): LessonWordsUiState.OutLoud =
    viewModel.state.value as LessonWordsUiState.OutLoud

internal fun TestScope.lessonWordsViewModelOf(
    learner: FakeLearnerRepository,
    feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository(),
    visit: LessonVisit = firstStudy,
    readings: FakeLessonReadingRepository = FakeLessonReadingRepository(),
    words: FakeLearnerWordsRepository = FakeLearnerWordsRepository(),
    start: Instant = readInstant,
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: PhoneRecorder = FakePhoneRecorder(isAllowed = true),
    clock: Clock = TestClock(testScheduler, start),
): LessonWordsViewModel {
    val reads = LessonWordsReads(learner, readings, words, clock)
    val viewModel: LessonWordsViewModel = LessonWordsViewModel(visit, reads, feedback, voice, recorder, clock)
    backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
    return viewModel
}

internal fun TestScope.lessonWordsReadingFrom(
    learner: FakeLearnerRepository,
    read: LearnerSnapshot,
    feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository(),
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: PhoneRecorder = FakePhoneRecorder(isAllowed = true),
    clock: Clock = TestClock(testScheduler, readInstant),
): LessonWordsViewModel {
    learner.answerRead(LearnerReadResult.Read(read))
    val viewModel: LessonWordsViewModel =
        lessonWordsViewModelOf(
            learner,
            feedback = feedback,
            voice = voice,
            recorder = recorder,
            clock = clock,
        )
    runCurrent()
    return viewModel
}

internal fun TestScope.lessonWordsOutLoudFrom(
    learner: FakeLearnerRepository,
    read: LearnerSnapshot,
    feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository(),
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: PhoneRecorder = FakePhoneRecorder(isAllowed = true),
    clock: Clock = TestClock(testScheduler, readInstant),
): LessonWordsViewModel {
    val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, read, feedback, voice, recorder, clock)
    repeat(readingOf(viewModel).words.lastIndex) { viewModel.onIntent(LessonWordsIntent.NextWordTapped) }
    viewModel.onIntent(LessonWordsIntent.OutLoudTapped)
    viewModel.onIntent(LessonWordsIntent.SaidTapped)
    runCurrent()
    return viewModel
}
