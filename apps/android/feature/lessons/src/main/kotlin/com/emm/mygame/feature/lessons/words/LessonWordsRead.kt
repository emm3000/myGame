package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.WordId

sealed interface LessonWordsRead {

    data class Opened(val firstPart: LessonWordsUiState) : LessonWordsRead

    data class StillShown(val words: Set<WordId>) : LessonWordsRead
}
