import type { LearnerWords } from '@mygame/contracts'
import type { LearnerWords as LearnerWordsView } from '@mygame/domain'

export const presentLearnerWords = ({
  words,
  toWorkOn,
  toWorkOnKeptCount,
  learnedLast,
  keptCounts,
}: LearnerWordsView): LearnerWords => ({
  words: words.map(({ wordId, standing, word, meaning, sentence }) => ({
    wordId,
    standing,
    word,
    meaning,
    sentence: [...sentence],
  })),
  toWorkOn: [...toWorkOn],
  toWorkOnKeptCount,
  learnedLast: [...learnedLast],
  keptCounts,
})
