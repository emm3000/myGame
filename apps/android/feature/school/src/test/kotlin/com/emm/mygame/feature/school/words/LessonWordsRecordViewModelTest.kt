package com.emm.mygame.feature.school.words

import app.cash.turbine.test
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.townOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsRecordViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.readingWith(recorder: FakePhoneRecorder): LessonWordsViewModel =
        lessonWordsReadingFrom(towns, learning, town, recorder = recorder)

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    @Test
    fun `Record starts a take`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertEquals(
            listOf(true, LessonWordsUiState.Recorder.Recording),
            listOf(recorder.isRecording, readingOf(viewModel).recorder),
        )
    }

    @Test
    fun `Stop ends the take and holds it`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)

        assertEquals(
            listOf(false, LessonWordsUiState.Recorder.TakeHeld),
            listOf(recorder.isRecording, readingOf(viewModel).recorder),
        )
    }

    @Test
    fun `Play yours plays the last take`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a new take replaces the last one`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(2), recorder.played)
    }

    @Test
    fun `recording and playing read nothing from the api`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = true))
        val townReads: Int = towns.readCount
        val reviewReads: Int = learning.readCount

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(townReads, reviewReads), listOf(towns.readCount, learning.readCount))
    }

    @Test
    fun `recording and playing answer no review`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = true))

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
    }

    @Test
    fun `the first Record tap asks for the microphone when the phone has not allowed it`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = false))

        viewModel.effects.test {
            tap(viewModel, LessonWordsIntent.RecordTapped)

            assertEquals(LessonWordsEffect.AskToRecord, awaitItem())
        }
    }

    @Test
    fun `an allowed microphone starts the take the player asked for`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped)
        recorder.allow(isAllowed = true)
        tap(viewModel, LessonWordsIntent.RecordAnswered(isGranted = true))

        assertTrue(recorder.isRecording)
    }

    @Test
    fun `a refused permission leaves Record denied`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))

        assertEquals(LessonWordsUiState.Recorder.Denied, readingOf(viewModel).recorder)
    }

    @Test
    fun `a denied Record records nothing when tapped`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
        recorder.allow(isAllowed = true)
        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertFalse(recorder.isRecording)
    }

    @Test
    fun `the settings button opens the phone's settings for the app`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = false))

        viewModel.effects.test {
            tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
            skipItems(1)
            tap(viewModel, LessonWordsIntent.RecordSettingsTapped)

            assertEquals(LessonWordsEffect.OpenRecordSettings, awaitItem())
        }
    }

    @Test
    fun `a microphone allowed in the phone's settings readies Record on return`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))

        tap(viewModel, LessonWordsIntent.ScreenHidden)
        recorder.allow(isAllowed = true)
        tap(viewModel, LessonWordsIntent.ScreenShown)

        assertEquals(LessonWordsUiState.Recorder.Ready, readingOf(viewModel).recorder)
    }

    @Test
    fun `hiding the screen while recording ends the take and holds it`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ScreenHidden)

        assertEquals(
            listOf(false, LessonWordsUiState.Recorder.TakeHeld),
            listOf(recorder.isRecording, readingOf(viewModel).recorder),
        )
    }

    @Test
    fun `the next word stops recording and holds no take for it`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.NextWordTapped)

        assertEquals(
            listOf(false, LessonWordsUiState.Recorder.Ready),
            listOf(recorder.isRecording, readingOf(viewModel).recorder),
        )
    }

    @Test
    fun `a denied microphone stays denied on the next word`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = false))

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
        tap(viewModel, LessonWordsIntent.NextWordTapped)

        assertEquals(LessonWordsUiState.Recorder.Denied, readingOf(viewModel).recorder)
    }
}
