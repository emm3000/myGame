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

        fun atNextWord(): Open

        fun withVoice(voice: VoiceControlsState): Open

        fun withSupport(support: ShownSupport?): Open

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
        val keptCount: Int,
        override val shownSupport: ShownSupport?,
        override val voice: VoiceControlsState,
    ) : Open {

        override val spokenFrame: SpokenFrame
            get() = SpokenFrame(wordBefore = word.word, text = word.sentence())

        override fun atNextWord(): Reading = copy(index = index + 1, shownSupport = null)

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

        fun resumedFrom(left: OutLoud): OutLoud {
            val readIds: List<WordId> = words.map(LearnerSnapshot.WordReading::id)
            val resumed: WordId? = left.words.drop(left.index)
                .map(LearnerSnapshot.WordReading::id)
                .firstOrNull(readIds::contains)
            return copy(
                index = if (resumed == null) words.lastIndex else readIds.indexOf(resumed),
                isSaid = left.isSaid && resumed == left.word.id,
                isQuiet = left.isQuiet,
            )
        }

        fun withoutKeptAhead(read: LessonWordsUiState): OutLoud = when (read) {
            is OutLoud -> withAheadIn(read.words.map(LearnerSnapshot.WordReading::id))
            is NothingToPractice -> withAheadIn(emptyList())
            Loading, Failed, NothingToRead, is EveryWordKept, is Reading -> this
        }

        private fun withAheadIn(sent: List<WordId>): OutLoud {
            val ahead: List<LearnerSnapshot.WordReading> =
                words.drop(index + 1).filter { word: LearnerSnapshot.WordReading -> word.id in sent }
            return copy(words = words.take(index + 1) + ahead)
        }

        override fun withVoice(voice: VoiceControlsState): OutLoud = copy(voice = voice)

        override fun withSupport(support: ShownSupport?): OutLoud = copy(shownSupport = support)
    }

    sealed interface ShownSupport {

        data object Word : ShownSupport

        data class Frame(val spanIndex: Int) : ShownSupport
    }
}
