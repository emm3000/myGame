package com.emm.mygame.feature.learning.wordlist

import com.emm.mygame.core.model.learning.WordId

sealed interface WordListIntent {

    data object ScreenShown : WordListIntent

    data object ScreenHidden : WordListIntent

    data object RetryTapped : WordListIntent

    data class ListenTapped(val word: WordId) : WordListIntent
}
