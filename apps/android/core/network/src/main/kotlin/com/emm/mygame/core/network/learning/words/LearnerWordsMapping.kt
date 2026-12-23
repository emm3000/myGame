package com.emm.mygame.core.network.learning.words

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.network.generated.models.KeptCounts as WireKeptCounts
import com.emm.mygame.core.network.generated.models.LearnerWord as WireLearnerWord
import com.emm.mygame.core.network.generated.models.LearnerWords as WireLearnerWords
import com.emm.mygame.core.network.generated.models.SentenceSpan
import com.emm.mygame.core.network.generated.models.WordToWorkOn as WireWordToWorkOn

internal fun WireLearnerWords.toLearnerWords(scaffold: PlayerScaffold?): LearnerWords? {
    val meaningLanguage: WordSupport.Language? = scaffold.meaningLanguage()
    val held: List<LearnerWords.Word> = words.map { word: WireLearnerWord -> word.toWord(meaningLanguage) }
    val heldById: Map<WordId, LearnerWords.Word> = held.associateBy(LearnerWords.Word::id)
    return LearnerWords(
        words = held,
        toWorkOn = toWorkOn.map { listed: WireWordToWorkOn ->
            listed.toWordToWorkOn(word = heldById[WordId(listed.wordId)] ?: return null)
        },
        toWorkOnKeptCount = toWorkOnKeptCount,
        learnedLast = learnedLast.map { id: String -> heldById[WordId(id)] ?: return null },
        keptCounts = keptCounts.toKeptCounts(),
    )
}

private fun PlayerScaffold?.meaningLanguage(): WordSupport.Language? = when (this) {
    null -> null
    PlayerScaffold.Spanish -> WordSupport.Language.Spanish
    PlayerScaffold.None -> WordSupport.Language.English
}

private fun WireLearnerWord.toWord(meaningLanguage: WordSupport.Language?): LearnerWords.Word = LearnerWords.Word(
    id = WordId(wordId),
    standing = standing.toWordStanding(),
    word = word,
    meaning = LearnerWords.Meaning(text = meaning, language = meaningLanguage),
    sentence = sentence.map(::toKeepGoingSpan),
)

private fun toKeepGoingSpan(span: SentenceSpan): KeepGoingSpan =
    KeepGoingSpan(span = FrameSpan(text = span.text, support = null), isReadWord = span.isReadWord)

private fun WireWordToWorkOn.toWordToWorkOn(word: LearnerWords.Word): LearnerWords.WordToWorkOn =
    LearnerWords.WordToWorkOn(word = word, missedCount = missed, reviewCount = of)

private fun WireKeptCounts.toKeptCounts(): LearnerWords.KeptCounts =
    LearnerWords.KeptCounts(recall = recall, hold = hold, retained = retained)

private fun WireLearnerWord.Standing.toWordStanding(): LearnerSnapshot.WordStanding? = when (this) {
    WireLearnerWord.Standing.notStarted -> LearnerSnapshot.WordStanding.NotStarted
    WireLearnerWord.Standing.recognize -> LearnerSnapshot.WordStanding.Recognize
    WireLearnerWord.Standing.recall -> LearnerSnapshot.WordStanding.Recall
    WireLearnerWord.Standing.hold -> LearnerSnapshot.WordStanding.Hold
    WireLearnerWord.Standing.retained -> LearnerSnapshot.WordStanding.Retained
    WireLearnerWord.Standing.unknown_default_open_api -> null
}
