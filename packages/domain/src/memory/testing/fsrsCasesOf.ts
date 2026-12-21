import type { DomainError } from '#DomainError'
import { ok, type Result } from '#Result'
import { Instant } from '#time/Instant'
import type { MemoryRating } from '../domain/MemoryRating'
import type { FsrsParameters, MemoryTerms } from '../domain/MemoryTerms'
import { type FsrsChain, type FsrsChainPlan, fsrsChainOf, type PlannedReview } from './fsrsChainOf'

export const fsrsCasesEnteredAt = Instant.fromEpochMilliseconds(1_669_725_000_000)

const MILLISECONDS_PER_HOUR = 3_600_000

const MILLISECONDS_PER_DAY = 86_400_000

const INITIAL_DIFFICULTY_OVER_THE_BOUND = 12

const whenDue = (...ratings: ReadonlyArray<MemoryRating>): ReadonlyArray<PlannedReview> =>
  ratings.map((rating) => ({ rating, waitMilliseconds: 'untilDue' }))

const afterHours = (hours: number, rating: MemoryRating): PlannedReview => ({
  rating,
  waitMilliseconds: hours * MILLISECONDS_PER_HOUR,
})

const afterDays = (days: number, rating: MemoryRating): PlannedReview => ({
  rating,
  waitMilliseconds: days * MILLISECONDS_PER_DAY,
})

const justShortOfDays = (days: number, rating: MemoryRating): PlannedReview => ({
  rating,
  waitMilliseconds: days * MILLISECONDS_PER_DAY - 1,
})

const harderFromTheStart = (terms: MemoryTerms): MemoryTerms => {
  const [again, hard, good, easy, , ...rest] = terms.parameters
  const parameters: FsrsParameters = [
    again,
    hard,
    good,
    easy,
    INITIAL_DIFFICULTY_OVER_THE_BOUND,
    ...rest,
  ]
  return { ...terms, parameters }
}

const chainPlansOf = (terms: MemoryTerms): ReadonlyArray<FsrsChainPlan> => [
  {
    name: 'learning steps, again first',
    terms,
    reviews: whenDue('again', 'again', 'hard', 'good', 'hard', 'again', 'good', 'good', 'good'),
  },
  {
    name: 'learning steps, hard first',
    terms,
    reviews: whenDue('hard', 'hard', 'good', 'easy', 'good'),
  },
  {
    name: 'good at every due instant',
    terms,
    reviews: whenDue('good', 'good', 'good', 'good', 'good', 'good', 'good', 'good'),
  },
  {
    name: 'hard, good and easy in review',
    terms,
    reviews: whenDue('good', 'good', 'hard', 'good', 'hard', 'easy', 'hard'),
  },
  {
    name: 'lapses and relearning steps',
    terms,
    reviews: whenDue(
      'good',
      'good',
      'good',
      'again',
      'again',
      'hard',
      'good',
      'good',
      'again',
      'easy',
      'good',
      'again',
      'hard',
      'hard',
      'good',
    ),
  },
  {
    name: 'reviews on the same day',
    terms,
    reviews: [
      ...whenDue('good', 'good'),
      afterHours(1, 'good'),
      afterHours(2, 'hard'),
      afterHours(0, 'easy'),
      afterHours(23, 'again'),
      afterHours(1, 'good'),
    ],
  },
  {
    name: 'reviews before and after the due instant',
    terms,
    reviews: [
      ...whenDue('good', 'good', 'good'),
      afterDays(3, 'good'),
      afterDays(200, 'good'),
      afterDays(1, 'hard'),
      afterDays(400, 'again'),
      afterDays(30, 'easy'),
    ],
  },
  {
    name: 'retained after 7 days in review and in relearning',
    terms,
    reviews: [
      ...whenDue('good', 'good'),
      afterDays(7, 'good'),
      afterDays(1, 'good'),
      ...whenDue('again'),
      afterDays(7, 'good'),
      afterDays(7, 'hard'),
    ],
  },
  {
    name: 'one millisecond short of 7 days',
    terms,
    reviews: [
      ...whenDue('good', 'good'),
      justShortOfDays(7, 'good'),
      ...whenDue('again'),
      justShortOfDays(7, 'good'),
    ],
  },
  {
    name: 'easy up to the longest interval',
    terms,
    reviews: whenDue('easy', 'easy', 'easy', 'easy', 'easy', 'easy', 'easy', 'easy', 'again'),
  },
  {
    name: 'again down to the lowest stability',
    terms,
    reviews: whenDue(
      'again',
      'again',
      'again',
      'again',
      'again',
      'again',
      'again',
      'again',
      'again',
      'good',
      'good',
      'good',
    ),
  },
  {
    name: 'a late again at a low stability',
    terms,
    reviews: [
      ...whenDue('again', 'again', 'again', 'again', 'again', 'again', 'again'),
      afterDays(60, 'again'),
      ...whenDue('good', 'good'),
    ],
  },
  {
    name: 'an initial difficulty over 10',
    terms: harderFromTheStart(terms),
    reviews: whenDue('again', 'again', 'good', 'good', 'good', 'again', 'good'),
  },
  {
    name: 'an interval just under a half day',
    terms,
    reviews: whenDue('hard', 'hard', 'again', 'easy', 'hard', 'good'),
  },
  {
    name: 'an interval just over a half day',
    terms,
    reviews: whenDue('again', 'easy', 'good', 'easy', 'hard'),
  },
]

export const fsrsCasesOf = (
  terms: MemoryTerms,
  enteredAt: Instant,
): Result<ReadonlyArray<FsrsChain>, DomainError> => {
  const chains: FsrsChain[] = []
  for (const plan of chainPlansOf(terms)) {
    const chain = fsrsChainOf(plan, enteredAt)
    if (!chain.ok) {
      return chain
    }
    chains.push(chain.value)
  }
  return ok(chains)
}
