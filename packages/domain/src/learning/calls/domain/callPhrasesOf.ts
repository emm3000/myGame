import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson, LessonWord } from '../../domain/Lesson'
import { type WordStanding, wordStandingOf } from '../../retention/domain/wordStandingOf'
import { type KeptWordTerms, wordsKeptForReviewOf } from '../../reviews/domain/wordsKeptForReviewOf'
import type { RepliedCall } from './Call'
import type { Story } from './Story'

export type CallPhrases = readonly [LessonWord, LessonWord, LessonWord]

export type CallLearner = {
  readonly lessons: ReadonlyArray<Lesson>
  readonly cards: ReadonlyArray<HeldCard>
  readonly repliedCalls: ReadonlyArray<RepliedCall>
}

const askableStandings: ReadonlySet<WordStanding> = new Set(['recall', 'hold', 'retained'])

const storyWordsOf = (
  { units }: Story,
  lessons: ReadonlyArray<Lesson>,
): ReadonlyArray<LessonWord> => {
  const unitIds = new Set(units.map(({ wordId }) => wordId))
  return lessons.flatMap(({ words }) => words.filter(({ id }) => unitIds.has(id)))
}

const lastAskedAtOf = (
  { id }: LessonWord,
  repliedCalls: ReadonlyArray<RepliedCall>,
): number | undefined => {
  const askedAt = repliedCalls
    .filter(({ phraseWordIds }) => phraseWordIds.includes(id))
    .map(({ firstReplyAt }) => firstReplyAt.epochMilliseconds)
  return askedAt.length === 0 ? undefined : Math.max(...askedAt)
}

const longestUnaskedFirst = (
  words: ReadonlyArray<LessonWord>,
  repliedCalls: ReadonlyArray<RepliedCall>,
): ReadonlyArray<LessonWord> => {
  const asked = words.flatMap((word) => {
    const lastAskedAt = lastAskedAtOf(word, repliedCalls)
    return lastAskedAt === undefined ? [] : [{ word, lastAskedAt }]
  })
  const neverAsked = words.filter((word) => lastAskedAtOf(word, repliedCalls) === undefined)
  return [
    ...neverAsked,
    ...asked
      .toSorted((earlier, later) => earlier.lastAskedAt - later.lastAskedAt)
      .map(({ word }) => word),
  ]
}

export const callPhrasesOf = (
  story: Story,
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
    storyWordsOf(story, lessons).filter(({ id }) => askable.has(id)),
    repliedCalls,
  )
  if (first === undefined || second === undefined || third === undefined) {
    return err({ kind: 'NotEnoughCallPhrases' })
  }
  return ok([first, second, third])
}
