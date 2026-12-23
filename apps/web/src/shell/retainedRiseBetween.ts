import type { LearnerOverview } from '@mygame/contracts'

export interface RetainedRise {
  readonly countBefore: number
  readonly count: number
  readonly total: number
}

export function retainedRiseBetween(
  previous: LearnerOverview,
  next: LearnerOverview,
): RetainedRise | undefined {
  const before = previous.learning.retainedWords
  const after = next.learning.retainedWords
  if (before === null || after === null || before.total !== after.total) {
    return undefined
  }
  return after.count > before.count
    ? { countBefore: before.count, count: after.count, total: after.total }
    : undefined
}
