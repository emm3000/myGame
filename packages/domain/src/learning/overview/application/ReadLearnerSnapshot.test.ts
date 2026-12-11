import { assert, describe, expect, it } from 'vitest'
import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import { err, ok } from '#Result'
import { Instant } from '#time/Instant'
import type { LearnerReader, StoredLearner } from '../domain/LearnerReader'
import { ReadLearnerSnapshot } from './ReadLearnerSnapshot'

const readAt = Instant.fromEpochMilliseconds(1_780_000_000_000)

const frozenClock: Clock = { now: () => readAt }

const newLearner: StoredLearner = {
  cards: [],
  retainedLessons: [],
  bandStarts: [],
  placementScores: [],
  scaffold: 'es',
  scaffoldVersion: 1,
}

const readerAnswering = (
  answer: Awaited<ReturnType<LearnerReader['storedLearnerOf']>>,
): LearnerReader => ({
  storedLearnerOf: () => Promise.resolve(answer),
})

describe('ReadLearnerSnapshot', () => {
  it('reads the stored learner at the clock’s instant', async () => {
    const read = new ReadLearnerSnapshot({
      learners: readerAnswering(ok(newLearner)),
      clock: frozenClock,
    })

    const snapshot = await read.execute('learner-1')

    assert(snapshot.ok)
    expect(snapshot.value).toEqual({ ...newLearner, at: readAt })
  })

  it('answers the reader’s refusal', async () => {
    const refusal: DomainError = { kind: 'AccountNotFound', playerId: 'learner-1' }
    const read = new ReadLearnerSnapshot({
      learners: readerAnswering(err(refusal)),
      clock: frozenClock,
    })

    expect(await read.execute('learner-1')).toEqual(err(refusal))
  })
})
