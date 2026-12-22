import type { LearnerOverview } from '@mygame/contracts'
import { expect, it } from 'vitest'
import { knownLearner } from '@/testing/startFakeApi.testSupport'
import { retainedRiseBetween } from './retainedRiseBetween'

const withRetained = (count: number, total: number): LearnerOverview => ({
  ...knownLearner,
  learning: { retainedWords: { count, total } },
})

it('registers a word retained', () => {
  expect(retainedRiseBetween(withRetained(1, 5), withRetained(2, 5))).toEqual({
    countBefore: 1,
    count: 2,
    total: 5,
  })
})

it('registers no ring move when a retained word falls back', () => {
  expect(retainedRiseBetween(withRetained(2, 5), withRetained(1, 5))).toBeUndefined()
})

it('registers no ring move when the ring counts another lesson', () => {
  expect(retainedRiseBetween(withRetained(4, 5), withRetained(5, 6))).toBeUndefined()
})

it('registers no ring move while either read holds no ring', () => {
  expect(retainedRiseBetween(knownLearner, withRetained(1, 5))).toBeUndefined()
})
