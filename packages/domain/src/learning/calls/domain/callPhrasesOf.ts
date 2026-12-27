import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson } from '../../domain/Lesson'
import { type WordStanding, wordStandingOf } from '../../retention/domain/wordStandingOf'
import { type KeptWordTerms, wordsKeptForReviewOf } from '../../reviews/domain/wordsKeptForReviewOf'
import type { Story, StoryUnit } from './Story'

export type CallPhrases = readonly [StoryUnit, StoryUnit, StoryUnit]

export type CallLearner = {
  readonly lessons: ReadonlyArray<Lesson>
  readonly cards: ReadonlyArray<HeldCard>
}

const askableStandings: ReadonlySet<WordStanding> = new Set(['recall', 'hold', 'retained'])

const inCurriculumOrder = (
  units: ReadonlyArray<StoryUnit>,
  lessons: ReadonlyArray<Lesson>,
): ReadonlyArray<StoryUnit> =>
  lessons.flatMap(({ words }) =>
    words.flatMap(({ id }) => units.find(({ wordId }) => wordId === id) ?? []),
  )

export const callPhrasesOf = (
  { units }: Story,
  { lessons, cards }: CallLearner,
  readAt: Instant,
  terms: KeptWordTerms,
): Result<CallPhrases, DomainError> => {
  const kept = wordsKeptForReviewOf(cards, readAt, terms)
  if (!kept.ok) {
    return kept
  }
  const askable = new Set(
    cards
      .filter((held) => askableStandings.has(wordStandingOf(held)) && !kept.value.has(held.wordId))
      .map(({ wordId }) => wordId),
  )
  const [first, second, third] = inCurriculumOrder(units, lessons).filter(({ wordId }) =>
    askable.has(wordId),
  )
  if (first === undefined || second === undefined || third === undefined) {
    return err({ kind: 'NotEnoughCallPhrases' })
  }
  return ok([first, second, third])
}
