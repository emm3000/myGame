package com.emm.mygame.feature.learning.me

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords

internal val noneKept: LearnerWords.KeptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0)

internal val example: LearnerWords.Word =
    wordIn(LearnerSnapshot.WordStanding.Retained, "example", before = "Can you give me an ", after = "?")

internal val pickUp: LearnerWords.Word = wordIn(
    LearnerSnapshot.WordStanding.Retained,
    "pick up",
    before = "Can you ",
    after = " the kids from school?",
)

internal fun wordIn(
    standing: LearnerSnapshot.WordStanding,
    word: String = "word-$standing",
    before: String = "",
    after: String = "",
): LearnerWords.Word = LearnerWords.Word(
    id = WordId(word),
    standing = standing,
    word = word,
    meaning = LearnerWords.Meaning(text = "significado", language = WordSupport.Language.Spanish),
    sentence = listOf(before to false, word to true, after to false).map { (text: String, isReadWord: Boolean) ->
        KeepGoingSpan(span = FrameSpan(text = text, support = null), isReadWord = isReadWord)
    },
)

internal fun wordsOf(
    vararg words: LearnerWords.Word,
    toWorkOn: List<LearnerWords.Word> = emptyList(),
    toWorkOnKeptCount: Int = 0,
    learnedLast: List<LearnerWords.Word> = emptyList(),
    keptCounts: LearnerWords.KeptCounts = noneKept,
): LearnerWords = LearnerWords(
    words = words.toList(),
    toWorkOn = toWorkOn.map { word: LearnerWords.Word ->
        LearnerWords.WordToWorkOn(word = word, missedCount = 2, reviewCount = 6)
    },
    toWorkOnKeptCount = toWorkOnKeptCount,
    learnedLast = learnedLast,
    keptCounts = keptCounts,
)
