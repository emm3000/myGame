package com.emm.mygame.feature.school.words

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.guidance.NextStepCard
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.school.firstLesson
import com.emm.mygame.feature.school.readInstant
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal val homeWord: TownSnapshot.WordReading =
    wordReadingOf(word = "home", gloss = "hogar", frame = "This is my home.")

internal val waterWord: TownSnapshot.WordReading =
    wordReadingOf(word = "water", gloss = "agua", frame = "I drink water.")

internal val farmWord: TownSnapshot.WordReading =
    wordReadingOf(word = "farm", gloss = "granja", frame = "The farm is big.")

internal val quietVoice: VoiceControlsState = VoiceControlsState(
    canListen = true,
    recorder = VoiceControlsState.Recorder.Ready,
    hasTake = false,
    sounding = null,
)

internal fun wordReadingOf(word: String, gloss: String, frame: String): TownSnapshot.WordReading =
    TownSnapshot.WordReading(
        id = WordId("word-$word"),
        word = word,
        frame = listOf(FrameSpan(text = frame, support = null)),
        support = WordSupport(shown = WordSupport.Shown.Beside, text = gloss, language = WordSupport.Language.Spanish),
    )

internal fun readReviewsOf(readFirst: List<LessonId> = emptyList()): ReviewsReadResult =
    ReviewsReadResult.Read(DueReviews(due = emptyList(), readFirst = readFirst, nextDueAt = null, readAt = readInstant))

internal fun readingOf(viewModel: LessonWordsViewModel): LessonWordsUiState.Reading =
    viewModel.state.value as LessonWordsUiState.Reading

internal fun TestScope.lessonWordsViewModelOf(
    towns: FakeTownRepository,
    learning: FakeLearningRepository,
    feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository(),
    lesson: LessonId = firstLesson,
    walked: List<LessonId> = emptyList(),
    start: Instant = readInstant,
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: PhoneRecorder = FakePhoneRecorder(isAllowed = true),
    clock: Clock = TestClock(testScheduler, start),
): LessonWordsViewModel {
    val viewModel: LessonWordsViewModel =
        LessonWordsViewModel(LessonWalk(lesson, walked), towns, learning, feedback, voice, recorder, clock)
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
    towns: FakeTownRepository,
    learning: FakeLearningRepository,
    town: TownSnapshot,
    feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository(),
    readFirst: List<LessonId> = emptyList(),
    walked: List<LessonId> = emptyList(),
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: PhoneRecorder = FakePhoneRecorder(isAllowed = true),
    clock: Clock = TestClock(testScheduler, readInstant),
): LessonWordsViewModel {
    towns.answerRead(TownReadResult.Read(town))
    learning.answerRead(readReviewsOf(readFirst))
    val viewModel: LessonWordsViewModel =
        lessonWordsViewModelOf(
            towns,
            learning,
            feedback = feedback,
            walked = walked,
            voice = voice,
            recorder = recorder,
            clock = clock,
        )
    runCurrent()
    return viewModel
}

internal val studyLessonTwo: NextStepCard = NextStepCard(
    line = NextStepCard.Line.Lesson(number = 2),
    detail = null,
    countdown = null,
    action = NextStepCard.Action.Study(number = 2),
)
