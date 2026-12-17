package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.voice.VoiceControlsState

sealed interface LessonWordsUiState {

    data object Loading : LessonWordsUiState

    data object Failed : LessonWordsUiState

    data object NothingToRead : LessonWordsUiState

    data class Reading(
        val number: Int,
        val theme: String,
        val words: List<LearnerSnapshot.WordReading>,
        val index: Int,
        val wayOn: WayOn,
        val shownSupport: ShownSupport?,
        val voice: VoiceControlsState,
        val ownSentence: OwnSentence = OwnSentence.empty,
    ) : LessonWordsUiState {

        val word: LearnerSnapshot.WordReading
            get() = words[index]

        val isLastWord: Boolean
            get() = index == words.lastIndex

        val openSupport: WordSupport?
            get() = shownSupportOf()?.takeIf { support: WordSupport -> support.shown == WordSupport.Shown.OnTap }

        private fun shownSupportOf(): WordSupport? = when (shownSupport) {
            null -> null
            ShownSupport.Word -> word.support
            is ShownSupport.Frame -> word.frame.getOrNull(shownSupport.spanIndex)?.support
        }
    }

    sealed interface ShownSupport {

        data object Word : ShownSupport

        data class Frame(val spanIndex: Int) : ShownSupport
    }

    sealed interface WayOn {

        data class Lesson(val lesson: LessonId) : WayOn

        data object Reviews : WayOn
    }
}
