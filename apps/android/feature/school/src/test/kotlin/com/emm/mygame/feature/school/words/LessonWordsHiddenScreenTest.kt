package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.townOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsHiddenScreenTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord))))

    private fun TestScope.readingAfter(vararg intents: LessonWordsIntent) {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(
            FakeTownRepository(),
            FakeLearningRepository(),
            town,
            voice = voice,
            recorder = recorder,
        )
        intents.forEach { intent: LessonWordsIntent ->
            viewModel.onIntent(intent)
            runCurrent()
        }
    }

    @Test
    fun `Listen says nothing once the screen is hidden`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ListenTapped)

        assertEquals(emptyList<List<String>>(), voice.said)
    }

    @Test
    fun `Record opens no microphone once the screen is hidden`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.RecordTapped)

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `Play yours plays nothing once the screen is hidden`() = runTest {
        recorder.holdTake("This is my home.")

        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.PlayTakeTapped)

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `Listen speaks again once the screen is shown`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(listOf("home", "This is my home.")), voice.said)
    }

    @Test
    fun `Record starts a take again once the screen is shown`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown, LessonWordsIntent.RecordTapped)

        assertTrue("the microphone is closed", recorder.isRecording)
    }

    @Test
    fun `Play yours plays again once the screen is shown`() = runTest {
        recorder.holdTake("This is my home.")

        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a microphone granted before the screen is shown again starts the take`() = runTest {
        recorder.allow(isAllowed = false)

        readingAfter(
            LessonWordsIntent.RecordTapped,
            LessonWordsIntent.ScreenHidden,
            LessonWordsIntent.RecordAnswered(isGranted = true),
        )

        assertTrue("the microphone is closed", recorder.isRecording)
    }
}
