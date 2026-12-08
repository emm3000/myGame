package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.town.LessonName
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.guidance.NextStepCard
import kotlin.time.Duration

sealed interface LessonWordsUiState {

    data object Loading : LessonWordsUiState

    data object Failed : LessonWordsUiState

    data class NothingToRead(val nextStep: NextStepCard) : LessonWordsUiState

    data class Reading(
        val name: LessonName,
        val theme: String?,
        val words: List<TownSnapshot.WordReading>,
        val index: Int,
        val remaining: Duration?,
        val wayOn: WayOn?,
        val shownSupport: ShownSupport?,
        val canListen: Boolean,
        val recorder: Recorder,
        val hasTake: Boolean,
        val sounding: Sounding?,
        val isNextStepThisLesson: Boolean,
        val nextStep: NextStepCard,
    ) : LessonWordsUiState {

        val word: TownSnapshot.WordReading
            get() = words[index]

        val isLastWord: Boolean
            get() = index == words.lastIndex

        val isWaitingForLessonEnd: Boolean
            get() = isLastWord && remaining != null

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

    sealed interface Recorder {

        data object Ready : Recorder

        data object Asking : Recorder

        data class Recording(val left: Duration) : Recorder

        data object Denied : Recorder
    }

    sealed interface Sounding {

        data object Voice : Sounding

        data object Take : Sounding
    }

    sealed interface WayOn {

        data class Lesson(val lesson: LessonId) : WayOn

        data object Reviews : WayOn
    }
}
