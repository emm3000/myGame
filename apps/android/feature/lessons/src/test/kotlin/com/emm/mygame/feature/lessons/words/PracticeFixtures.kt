package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult

internal fun learnerWordOf(
    reading: LearnerSnapshot.WordReading,
    meaning: LearnerWords.Meaning =
        LearnerWords.Meaning(text = reading.support?.text.orEmpty(), language = WordSupport.Language.Spanish),
): LearnerWords.Word = LearnerWords.Word(
    id = reading.id,
    standing = LearnerSnapshot.WordStanding.Recall,
    word = reading.word,
    meaning = meaning,
    sentence = reading.frame,
)

internal fun wordsToWorkOnOf(
    vararg toWorkOn: LearnerWords.Word,
    others: List<LearnerWords.Word> = emptyList(),
    keptCount: Int = 0,
): LearnerWordsResult = LearnerWordsResult.Read(
    LearnerWords(
        words = others + toWorkOn,
        toWorkOn = toWorkOn.map { word: LearnerWords.Word ->
            LearnerWords.WordToWorkOn(word = word, missedCount = 2, reviewCount = 6)
        },
        toWorkOnKeptCount = keptCount,
        learnedLast = emptyList(),
        keptCounts = LearnerWords.KeptCounts(recall = keptCount, hold = 0, retained = 0),
    ),
)
