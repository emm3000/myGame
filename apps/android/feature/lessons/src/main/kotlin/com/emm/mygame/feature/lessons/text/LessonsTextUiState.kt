package com.emm.mygame.feature.lessons.text

import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.texts.OpenText
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.supportOpenAt
import com.emm.mygame.core.ui.voice.OpenSentence

sealed interface LessonsTextUiState {

    data object Loading : LessonsTextUiState

    data object Failed : LessonsTextUiState

    data object NotOpen : LessonsTextUiState

    data class Reading(val text: OpenText, val tapped: ReadingSpan?, val open: OpenSentence?) : LessonsTextUiState {

        val openIndex: Int?
            get() = open?.indexIn(text.sentences)

        val openSupport: WordSupport?
            get() = text.sentences.supportOpenAt(tapped)
    }
}
