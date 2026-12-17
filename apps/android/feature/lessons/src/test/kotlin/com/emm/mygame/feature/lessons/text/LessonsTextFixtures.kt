package com.emm.mygame.feature.lessons.text

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.texts.OpenText
import com.emm.mygame.core.model.learning.texts.TextResult
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTextRepository
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.feature.lessons.readInstant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal val courseTextId: TextId = TextId("text-1")

internal val riverGloss: WordSupport =
    WordSupport(shown = WordSupport.Shown.Beside, text = "río", language = WordSupport.Language.Spanish)

internal val houseOnTap: WordSupport =
    WordSupport(shown = WordSupport.Shown.OnTap, text = "casa", language = WordSupport.Language.Spanish)

internal val fieldDefinition: WordSupport =
    WordSupport(shown = WordSupport.Shown.OnTap, text = "open land", language = WordSupport.Language.English)

internal val courseText: OpenText = OpenText(
    id = courseTextId,
    title = "A New Course",
    sentences = listOf(
        listOf(FrameSpan("I live by the ", null), FrameSpan("river", riverGloss), FrameSpan(".", null)),
        listOf(FrameSpan("The ", null), FrameSpan("house", houseOnTap), FrameSpan(" is my own.", null)),
        listOf(FrameSpan("I went through the ", null), FrameSpan("field", fieldDefinition), FrameSpan(".", null)),
    ),
)

internal val houseTap: ReadingSpan = ReadingSpan(sentence = 1, span = 1)

internal val fieldTap: ReadingSpan = ReadingSpan(sentence = 2, span = 1)

internal fun TestScope.lessonsTextViewModelOf(
    texts: FakeTextRepository,
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true),
): LessonsTextViewModel {
    val viewModel = LessonsTextViewModel(courseTextId, texts, voice, recorder, TestClock(testScheduler, readInstant))
    runCurrent()
    return viewModel
}

internal fun TestScope.lessonsTextReadingFrom(texts: FakeTextRepository, text: OpenText): LessonsTextViewModel {
    texts.answerText(TextResult.Read(text))
    return lessonsTextViewModelOf(texts)
}

internal const val RIVER_SENTENCE: String = "I live by the river."

internal const val HOUSE_SENTENCE: String = "The house is my own."
