import type { LessonLibrary } from '#content/domain/LessonLibrary'
import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { LessonWord } from '../../domain/Lesson'
import { anchorFrameOf } from '../../frames/domain/anchorFrameOf'
import type { FrameToken } from '../../frames/domain/FrameToken'
import { tokensOrWholeFrameOf } from '../../frames/domain/frameSpansOf'
import { type WordStanding, wordStandingOf } from '../../retention/domain/wordStandingOf'
import { wordsKeptForReviewOf } from '../../reviews/domain/wordsKeptForReviewOf'
import { glossOf } from '../../scaffold/domain/glossOf'
import type { Scaffold } from '../../scaffold/domain/Scaffold'
import type { CardWithReviews } from './CardWithReviews'
import type { KeptCounts, LearnerWord, LearnerWords, SentenceSpan } from './LearnerWords'
import type { StoredLearnerWords } from './LearnerWordsReader'
import { learnedLastOf } from './learnedLastOf'
import { wordsToWorkOnOf } from './wordsToWorkOnOf'

export type LearnerWordsLibrary = Pick<
  LessonLibrary,
  'lessons' | 'frameTokensOf' | 'keptSecondsBeforeDue' | 'wordsToWorkOnTerms'
>

type StudiedWord = {
  readonly word: LessonWord
  readonly held: CardWithReviews
}

const studiedWordsOf = (
  cards: ReadonlyArray<CardWithReviews>,
  library: LearnerWordsLibrary,
): ReadonlyArray<StudiedWord> => {
  const cardsByWord = new Map(cards.map((held) => [held.wordId, held]))
  return library
    .lessons()
    .flatMap(({ words }) => words)
    .flatMap((word) => {
      const held = cardsByWord.get(word.id)
      return held === undefined ? [] : [{ word, held }]
    })
}

const sentenceOf = (word: LessonWord, library: LearnerWordsLibrary): LearnerWord['sentence'] => {
  const { frame } = anchorFrameOf(word)
  const spanOf = ({ text, wordId }: FrameToken): SentenceSpan => ({
    text,
    isReadWord: wordId === word.id,
  })
  const [first, ...rest] = tokensOrWholeFrameOf(frame, library.frameTokensOf(word.id, frame))
  return [spanOf(first), ...rest.map(spanOf)]
}

const learnerWordOf = (
  { word, held }: StudiedWord,
  scaffold: Scaffold,
  library: LearnerWordsLibrary,
): LearnerWord => ({
  wordId: word.id,
  standing: wordStandingOf(held),
  word: word.acceptedForms[0],
  meaning: glossOf(word, scaffold),
  sentence: sentenceOf(word, library),
})

const keptCountsOf = (kept: ReadonlyArray<StudiedWord>): KeptCounts => {
  const countOf = (standing: WordStanding): number =>
    kept.filter(({ held }) => wordStandingOf(held) === standing).length
  return { recall: countOf('recall'), hold: countOf('hold'), retained: countOf('retained') }
}

export const learnerWordsOf = (
  { cards, scaffold }: StoredLearnerWords,
  library: LearnerWordsLibrary,
  readAt: Instant,
  memory: MemoryTerms,
): Result<LearnerWords, DomainError> => {
  const studied = studiedWordsOf(cards, library)
  const heldCards = studied.map(({ held }) => held)
  const kept = wordsKeptForReviewOf(heldCards, readAt, {
    memory,
    keptSecondsBeforeDue: library.keptSecondsBeforeDue(),
  })
  if (!kept.ok) {
    return kept
  }
  const shown = studied.filter(({ word }) => !kept.value.has(word.id))
  const toWorkOn = wordsToWorkOnOf(heldCards, kept.value, library.wordsToWorkOnTerms())
  return ok({
    words: shown.map((shownWord) => learnerWordOf(shownWord, scaffold, library)),
    toWorkOn: toWorkOn.shown,
    toWorkOnKeptCount: toWorkOn.keptCount,
    learnedLast: learnedLastOf(shown.map(({ held }) => held)),
    keptCounts: keptCountsOf(studied.filter(({ word }) => kept.value.has(word.id))),
  })
}
