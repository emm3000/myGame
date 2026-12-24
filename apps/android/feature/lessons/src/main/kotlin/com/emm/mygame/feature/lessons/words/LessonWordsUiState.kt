package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.voice.SpokenFrame
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence

sealed interface LessonWordsUiState {

    data object Loading : LessonWordsUiState

    data object Failed : LessonWordsUiState

    data object NothingToRead : LessonWordsUiState

    data class EveryWordKept(val number: Int, val theme: String) : LessonWordsUiState

    data class NothingToPractice(val keptCount: Int) : LessonWordsUiState

    sealed interface Open : LessonWordsUiState {

        val words: List<LearnerSnapshot.WordReading>

        val index: Int

        val shownSupport: ShownSupport?

        val voice: VoiceControlsState

        val spokenFrame: SpokenFrame?

        val word: LearnerSnapshot.WordReading
            get() = words[index]

        val isLastWord: Boolean
            get() = index == words.lastIndex

        val openSupport: WordSupport?
            get() = shownSupportOf()?.takeIf { support: WordSupport -> support.shown == WordSupport.Shown.OnTap }

        val hasWordsAhead: Boolean
            get() = !isLastWord

        val wordIds: Set<WordId>
            get() = words.map(LearnerSnapshot.WordReading::id).toSet()

        fun atNextWord(): Open

        fun withAheadIn(shown: Set<WordId>): Open

        fun withVoice(voice: VoiceControlsState): Open

        fun withSupport(support: ShownSupport?): Open

        fun wordsWithAheadIn(shown: Set<WordId>): List<LearnerSnapshot.WordReading> =
            words.filterIndexed { place: Int, held: LearnerSnapshot.WordReading -> place <= index || held.id in shown }

        fun indexResumedFrom(left: Open): Int {
            val resumed: LearnerSnapshot.WordReading? =
                left.words.drop(left.index).firstOrNull { held: LearnerSnapshot.WordReading -> held.id in wordIds }
            if (resumed == null) return words.lastIndex
            return words.indexOfFirst { read: LearnerSnapshot.WordReading -> read.id == resumed.id }
        }

        private fun shownSupportOf(): WordSupport? = when (val shown: ShownSupport? = shownSupport) {
            null -> null
            ShownSupport.Word -> word.support
            is ShownSupport.Frame -> word.frame.getOrNull(shown.spanIndex)?.span?.support
        }
    }

    data class Reading(
        val number: Int,
        val theme: String,
        override val words: List<LearnerSnapshot.WordReading>,
        override val index: Int,
        val outLoudWords: List<LearnerSnapshot.WordReading>,
        val keptCount: Int,
        override val shownSupport: ShownSupport?,
        override val voice: VoiceControlsState,
    ) : Open {

        override val spokenFrame: SpokenFrame
            get() = SpokenFrame(wordBefore = word.word, text = word.sentence())

        override val hasWordsAhead: Boolean
            get() = !isLastWord || outLoudWords.isNotEmpty()

        override fun atNextWord(): Reading = copy(index = index + 1, shownSupport = null)

        override fun withAheadIn(shown: Set<WordId>): Reading {
            val stillDrawn: List<LearnerSnapshot.WordReading> = wordsWithAheadIn(shown)
            return copy(
                words = stillDrawn,
                outLoudWords = outLoudWords.filter { held: LearnerSnapshot.WordReading -> held.id in shown },
                keptCount = keptCount + words.size - stillDrawn.size,
            )
        }

        override fun withVoice(voice: VoiceControlsState): Reading = copy(voice = voice)

        override fun withSupport(support: ShownSupport?): Reading = copy(shownSupport = support)
    }

    data class OutLoud(
        override val words: List<LearnerSnapshot.WordReading>,
        override val index: Int,
        val isSaid: Boolean,
        val isQuiet: Boolean,
        override val shownSupport: ShownSupport?,
        override val voice: VoiceControlsState,
        val ownSentence: OwnSentence?,
        val offersOwnSentence: Boolean,
    ) : Open {

        val isSentenceShown: Boolean
            get() = isSaid || isQuiet

        override val spokenFrame: SpokenFrame?
            get() = if (isSentenceShown) SpokenFrame(wordBefore = null, text = word.sentence()) else null

        override fun atNextWord(): OutLoud =
            copy(index = index + 1, isSaid = false, shownSupport = null, ownSentence = null)

        override fun withAheadIn(shown: Set<WordId>): OutLoud = copy(words = wordsWithAheadIn(shown))

        fun resumedFrom(left: OutLoud): OutLoud {
            val resumed: OutLoud = copy(index = indexResumedFrom(left), isQuiet = left.isQuiet)
            if (resumed.word.id != left.word.id) return resumed
            return resumed.copy(isSaid = left.isSaid, ownSentence = left.ownSentence)
        }

        fun withAnswer(asked: WordId, answer: OwnSentence.Check.Answered): OutLoud {
            if (word.id != asked) return this
            return copy(ownSentence = ownSentence?.copy(check = answer))
        }

        override fun withVoice(voice: VoiceControlsState): OutLoud = copy(voice = voice)

        override fun withSupport(support: ShownSupport?): OutLoud = copy(shownSupport = support)
    }

    sealed interface ShownSupport {

        data object Word : ShownSupport

        data class Frame(val spanIndex: Int) : ShownSupport
    }
}
