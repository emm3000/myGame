import type { WordId } from '../../domain/Lesson'
import type { WordStanding } from '../../retention/domain/wordStandingOf'
import type { WordToWorkOn } from './wordsToWorkOnOf'

export type SentenceSpan = {
  readonly text: string
  readonly isReadWord: boolean
}

export type LearnerWord = {
  readonly wordId: WordId
  readonly standing: WordStanding
  readonly word: string
  readonly meaning: string
  readonly sentence: readonly [SentenceSpan, ...ReadonlyArray<SentenceSpan>]
}

export type KeptCounts = Readonly<Record<'recall' | 'hold' | 'retained', number>>

export type LearnerWords = {
  readonly words: ReadonlyArray<LearnerWord>
  readonly toWorkOn: ReadonlyArray<WordToWorkOn>
  readonly toWorkOnKeptCount: number
  readonly learnedLast: ReadonlyArray<WordId>
  readonly keptCounts: KeptCounts
}
