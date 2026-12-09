package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.readInstant
import com.emm.mygame.feature.school.slotOf
import com.emm.mygame.feature.school.townOf
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsOwnSentenceViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository()

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord, waterWord))))

    private val homeSentence: String = "I go home after work."

    private fun TestScope.reading(
        voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
        recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true),
    ): LessonWordsViewModel =
        lessonWordsReadingFrom(towns, learning, town, feedback = feedback, voice = voice, recorder = recorder)

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun TestScope.checked(viewModel: LessonWordsViewModel, sentence: String) {
        tap(viewModel, LessonWordsIntent.OwnSentenceChanged(sentence), LessonWordsIntent.CheckSentenceTapped)
    }

    private fun TestScope.answered(viewModel: LessonWordsViewModel, result: SentenceFeedbackResult): OwnSentence {
        checked(viewModel, homeSentence)
        feedback.answer(result)
        runCurrent()
        return readingOf(viewModel).ownSentence
    }

    private fun TestScope.studying(): LessonWordsViewModel =
        lessonWordsReadingFrom(towns, learning, town.copy(lessonSlot = slotOf()), feedback = feedback)

    private fun TestScope.readAtLessonEnd(readings: List<TownSnapshot.WordReading>) {
        val ended: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = readings)))
        towns.answerRead(TownReadResult.Read(ended.copy(readAt = readInstant + 150.seconds)))
        learning.answerRead(readReviewsOf())
        advanceTimeBy(150.seconds)
        runCurrent()
    }

    @Test
    fun `a read that changes the word shown while a check is out opens an empty field`() = runTest {
        val viewModel: LessonWordsViewModel = studying()
        checked(viewModel, homeSentence)

        readAtLessonEnd(readings = listOf(waterWord))

        val shown: LessonWordsUiState.Reading = readingOf(viewModel)
        assertEquals(waterWord to OwnSentence.empty, shown.word to shown.ownSentence)
    }

    @Test
    fun `a read that only fades the shown word's support keeps the sentence`() = runTest {
        val viewModel: LessonWordsViewModel = studying()
        tap(viewModel, LessonWordsIntent.OwnSentenceChanged(homeSentence))
        val fadedHome: TownSnapshot.WordReading =
            homeWord.copy(support = homeWord.support?.copy(shown = WordSupport.Shown.OnTap))

        readAtLessonEnd(readings = listOf(fadedHome, waterWord))

        assertEquals(homeSentence, readingOf(viewModel).ownSentence.text)
    }

    @Test
    fun `Check sends the sentence with the word it was written at`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        checked(viewModel, homeSentence)

        assertEquals(listOf(FakeSentenceFeedbackRepository.Check(homeWord.id, homeSentence)), feedback.checks)
    }

    @Test
    fun `a sentence over 200 characters is not sent`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        checked(viewModel, "a".repeat(201))

        assertEquals(emptyList<FakeSentenceFeedbackRepository.Check>(), feedback.checks)
    }

    @Test
    fun `a sentence over 200 characters draws the refusal of a long sentence`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        checked(viewModel, "a".repeat(201))

        assertEquals(
            OwnSentence.Check.Answered(SentenceFeedbackResult.Refused(OwnSentenceFault.TooLong), readInstant),
            readingOf(viewModel).ownSentence.check,
        )
    }

    @Test
    fun `a sentence of 200 characters outside the basic plane is sent`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        checked(viewModel, "🏠".repeat(200))

        assertEquals(1, feedback.checks.size)
    }

    @Test
    fun `the check draws sending while its request is out`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        checked(viewModel, homeSentence)

        assertEquals(OwnSentence(homeSentence, OwnSentence.Check.Sending), readingOf(viewModel).ownSentence)
    }

    @Test
    fun `Check sends nothing more while its request is out`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        checked(viewModel, homeSentence)
        tap(viewModel, LessonWordsIntent.CheckSentenceTapped)

        assertEquals(1, feedback.checks.size)
    }

    @Test
    fun `a natural answer is drawn under the sentence`() = runTest {
        val sentence: OwnSentence = answered(reading(), SentenceFeedbackResult.Natural)

        assertEquals(OwnSentence.Check.Answered(SentenceFeedbackResult.Natural, readInstant), sentence.check)
    }

    @Test
    fun `a corrected answer holds the correction under the sentence`() = runTest {
        val corrected: SentenceFeedbackResult = SentenceFeedbackResult.Corrected("I go home after my work.")

        val sentence: OwnSentence = answered(reading(), corrected)

        assertEquals(OwnSentence(homeSentence, OwnSentence.Check.Answered(corrected, readInstant)), sentence)
    }

    @Test
    fun `an unclear answer is drawn under the sentence`() = runTest {
        val sentence: OwnSentence = answered(reading(), SentenceFeedbackResult.Unclear)

        assertEquals(OwnSentence.Check.Answered(SentenceFeedbackResult.Unclear, readInstant), sentence.check)
    }

    @Test
    fun `an unavailable check keeps the sentence in the field`() = runTest {
        val sentence: OwnSentence = answered(reading(), SentenceFeedbackResult.Unavailable)

        assertEquals(homeSentence, sentence.text)
    }

    @Test
    fun `a spent budget keeps the sentence in the field`() = runTest {
        val sentence: OwnSentence = answered(reading(), SentenceFeedbackResult.BudgetSpent(readInstant + 5.hours))

        assertEquals(homeSentence, sentence.text)
    }

    @Test
    fun `a spent budget holds the instant the next check opens`() = runTest {
        val nextAt: Instant = readInstant + 5.hours

        val sentence: OwnSentence = answered(reading(), SentenceFeedbackResult.BudgetSpent(nextAt))

        assertEquals(
            OwnSentence.Check.Answered(SentenceFeedbackResult.BudgetSpent(nextAt), readInstant),
            sentence.check,
        )
    }

    @Test
    fun `editing the sentence clears its answer`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        answered(viewModel, SentenceFeedbackResult.Natural)

        tap(viewModel, LessonWordsIntent.OwnSentenceChanged("I go home now."))

        assertEquals(OwnSentence("I go home now.", OwnSentence.Check.Unasked), readingOf(viewModel).ownSentence)
    }

    @Test
    fun `Listen speaks the frame while a check is out`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = reading(voice = voice)
        checked(viewModel, homeSentence)

        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertTrue(voice.isSpeaking)
    }

    @Test
    fun `Record starts a take while a check is out`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = reading(recorder = recorder)
        checked(viewModel, homeSentence)

        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertTrue(recorder.isRecording)
    }

    @Test
    fun `Next word moves on while a check is out`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        checked(viewModel, homeSentence)

        tap(viewModel, LessonWordsIntent.NextWordTapped)

        assertEquals(waterWord, readingOf(viewModel).word)
    }

    @Test
    fun `the next word opens with an empty field`() = runTest {
        val viewModel: LessonWordsViewModel = studying()
        tap(viewModel, LessonWordsIntent.OwnSentenceChanged(homeSentence))

        tap(viewModel, LessonWordsIntent.NextWordTapped)

        assertEquals(OwnSentence.empty, readingOf(viewModel).ownSentence)
    }

    @Test
    fun `an answer that lands after Next word draws on no other word`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        checked(viewModel, homeSentence)
        tap(viewModel, LessonWordsIntent.NextWordTapped)

        feedback.answer(SentenceFeedbackResult.Corrected("I go home after my work."))
        runCurrent()

        assertEquals(OwnSentence.empty, readingOf(viewModel).ownSentence)
    }
}
