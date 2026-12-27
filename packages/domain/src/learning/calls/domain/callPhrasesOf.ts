import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson } from '../../domain/Lesson'
import { type WordStanding, wordStandingOf } from '../../retention/domain/wordStandingOf'
import { type KeptWordTerms, wordsKeptForReviewOf } from '../../reviews/domain/wordsKeptForReviewOf'
import type { RepliedCall } from './Call'
import type { Story, StoryUnit } from './Story'

export type CallPhrases = readonly [StoryUnit, StoryUnit, StoryUnit]

export type CallLearner = {
  readonly lessons: ReadonlyArray<Lesson>
  readonly cards: ReadonlyArray<HeldCard>
  readonly repliedCalls: ReadonlyArray<RepliedCall>
}

const askableStandings: ReadonlySet<WordStanding> = new Set(['recall', 'hold', 'retained'])

const inCurriculumOrder = (
  units: ReadonlyArray<StoryUnit>,
  lessons: ReadonlyArray<Lesson>,
): ReadonlyArray<StoryUnit> =>
  lessons.flatMap(({ words }) =>
    words.flatMap(({ id }) => units.find(({ wordId }) => wordId === id) ?? []),
  )

const lastAskedAtOf = (
  { wordId }: StoryUnit,
  repliedCalls: ReadonlyArray<RepliedCall>,
): number | undefined => {
  const askedAt = repliedCalls
    .filter(({ phraseWordIds }) => phraseWordIds.includes(wordId))
    .map(({ firstReplyAt }) => firstReplyAt.epochMilliseconds)
  return askedAt.length === 0 ? undefined : Math.max(...askedAt)
}

const longestUnaskedFirst = (
  units: ReadonlyArray<StoryUnit>,
  repliedCalls: ReadonlyArray<RepliedCall>,
): ReadonlyArray<StoryUnit> => {
  const asked = units.flatMap((unit) => {
    const lastAskedAt = lastAskedAtOf(unit, repliedCalls)
    return lastAskedAt === undefined ? [] : [{ unit, lastAskedAt }]
  })
  const neverAsked = units.filter((unit) => lastAskedAtOf(unit, repliedCalls) === undefined)
  return [
    ...neverAsked,
    ...asked
      .toSorted((earlier, later) => earlier.lastAskedAt - later.lastAskedAt)
      .map(({ unit }) => unit),
  ]
}

export const callPhrasesOf = (
  { units }: Story,
  { lessons, cards, repliedCalls }: CallLearner,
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
  const [first, second, third] = longestUnaskedFirst(
    inCurriculumOrder(units, lessons).filter(({ wordId }) => askable.has(wordId)),
    repliedCalls,
  )
  if (first === undefined || second === undefined || third === undefined) {
    return err({ kind: 'NotEnoughCallPhrases' })
  }
  return ok([first, second, third])
}
