package com.emm.mygame.core.model.learning.words

import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

data class LearnerWords(
    val words: List<Word>,
    val toWorkOn: List<WordToWorkOn>,
    val toWorkOnKeptCount: Int,
    val learnedLast: List<Word>,
    val keptCounts: KeptCounts,
) {

    data class Word(
        val id: WordId,
        val standing: LearnerSnapshot.WordStanding?,
        val word: String,
        val meaning: Meaning,
        val sentence: List<KeepGoingSpan>,
    )

    data class Meaning(val text: String, val language: WordSupport.Language?)

    data class WordToWorkOn(val word: Word, val missedCount: Int, val reviewCount: Int)

    data class KeptCounts(val recall: Int, val hold: Int, val retained: Int)
}
