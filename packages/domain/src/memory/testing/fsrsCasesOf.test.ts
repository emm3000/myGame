import { assert, describe, expect, it } from 'vitest'
import { Instant } from '#time/Instant'
import type { MemoryRating } from '../domain/MemoryRating'
import { defaultMemoryTerms } from '../domain/MemoryTerms'
import { fsrsCasesOf } from './fsrsCasesOf'
import type { FsrsChain, FsrsStep } from './fsrsChainOf'

const SECONDS_PER_DAY = 86_400

const firstEntry = Instant.fromEpochMilliseconds(1_669_725_000_000)

type ReviewedStep = {
  readonly chain: FsrsChain
  readonly before: FsrsStep | undefined
  readonly after: FsrsStep
}

const builtChains = (): ReadonlyArray<FsrsChain> => {
  const chains = fsrsCasesOf(defaultMemoryTerms, firstEntry)
  assert(chains.ok)
  return chains.value
}

const reviewedStepsOf = (chains: ReadonlyArray<FsrsChain>): ReadonlyArray<ReviewedStep> =>
  chains.flatMap((chain) =>
    chain.steps.map((after, index) => ({ chain, before: chain.steps[index - 1], after })),
  )

const daysSinceReviewBefore = ({ before, after }: ReviewedStep): number =>
  before === undefined ? 0 : after.reviewedAt.secondsSince(before.reviewedAt) / SECONDS_PER_DAY

const waitSecondsOf = ({ after }: ReviewedStep): number =>
  after.dueAt.secondsSince(after.reviewedAt)

const isHardOnStepZero = ({ after }: ReviewedStep): boolean =>
  after.rating === 'hard' && after.step === 0

const isReviewBeside = (
  { chain, after }: ReviewedStep,
  isInside: (fromHalf: number) => boolean,
): boolean =>
  after.state === 'review' &&
  after.stability !== null &&
  after.stability > 1 &&
  chain.terms.desiredRetention === 0.9 &&
  isInside((after.stability % 1) - 0.5)

const ratings: ReadonlyArray<MemoryRating> = ['again', 'hard', 'good', 'easy']

const statesBefore = ['entered', 'learning', 'relearning', 'review'] as const

const ratingBranches = Object.fromEntries(
  statesBefore.flatMap((state) =>
    ratings.map((rating) => [
      `${rating} from ${state}`,
      ({ before, after }: ReviewedStep): boolean =>
        (before?.state ?? 'entered') === state && after.rating === rating,
    ]),
  ),
)

const branches: Readonly<Record<string, (reviewed: ReviewedStep) => boolean>> = {
  ...ratingBranches,
  'hard at learning step 0 waits 330 s': (reviewed) =>
    isHardOnStepZero(reviewed) &&
    reviewed.after.state === 'learning' &&
    waitSecondsOf(reviewed) === 330,
  'hard at relearning step 0 waits 900 s': (reviewed) =>
    isHardOnStepZero(reviewed) &&
    reviewed.after.state === 'relearning' &&
    waitSecondsOf(reviewed) === 900,
  'a review on the same day as the one before': (reviewed) =>
    reviewed.before?.state === 'review' && daysSinceReviewBefore(reviewed) < 1,
  'a lapse a day or more after the review before': (reviewed) =>
    reviewed.before?.state === 'review' &&
    reviewed.after.state === 'relearning' &&
    daysSinceReviewBefore(reviewed) >= 1,
  'an interval capped at 36,500 days': ({ after, chain }) =>
    after.stability !== null &&
    after.stability > 36_501 &&
    chain.terms.maximumIntervalDays === 36_500 &&
    after.dueAt.secondsSince(after.reviewedAt) === 36_500 * SECONDS_PER_DAY,
  'stability at its floor': ({ after }) => after.stability === 0.001,
  'difficulty at 1': ({ after }) => after.difficulty === 1,
  'difficulty at 10': ({ after }) => after.difficulty === 10,
  'retained by a good recall after 7 days': (reviewed) =>
    reviewed.after.retainedAt !== null && daysSinceReviewBefore(reviewed) === 7,
  'not retained by a good recall just short of 7 days': (reviewed) =>
    reviewed.before?.state === 'review' &&
    reviewed.after.rating === 'good' &&
    reviewed.after.retainedAt === null &&
    daysSinceReviewBefore(reviewed) > 6.99,
  'an interval just under a half day': (reviewed) =>
    isReviewBeside(reviewed, (fromHalf) => fromHalf < 0 && fromHalf > -0.001),
  'an interval just over a half day': (reviewed) =>
    isReviewBeside(reviewed, (fromHalf) => fromHalf > 0 && fromHalf < 0.001),
}

describe('fsrsCasesOf', () => {
  it('reaches every branch of the schedule', () => {
    const reviewedSteps = reviewedStepsOf(builtChains())

    const missingBranches = Object.entries(branches)
      .filter(([, isReached]) => !reviewedSteps.some((reviewed) => isReached(reviewed)))
      .map(([name]) => name)

    expect(missingBranches).toEqual([])
  })

  it('stays within 100 chains of 20 steps', () => {
    const chains = builtChains()

    expect(chains.length).toBeLessThanOrEqual(100)
    expect(Math.max(...chains.map(({ steps }) => steps.length))).toBeLessThanOrEqual(20)
  })

  it('keeps every interval too far from a half day for the last bits to move its due instant', () => {
    const movedByLastBits = reviewedStepsOf(builtChains()).filter((reviewed) =>
      isReviewBeside(reviewed, (fromHalf) => Math.abs(fromHalf) < 1e-6),
    )

    expect(movedByLastBits).toEqual([])
  })
})
