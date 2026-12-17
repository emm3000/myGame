import { assert, describe, expect, it } from 'vitest'
import type { MemoryRating } from '#memory/domain/MemoryRating'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { Instant } from '#time/Instant'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import { inMemoryFrames } from '../../frames/testing/inMemoryFrames'
import { cardReviewedAtEachDue } from '../testing/cardReviewedAtEachDue'
import { inMemoryLearnerWords } from '../testing/inMemoryLearnerWords'
import { ReadLearnerWords } from './ReadLearnerWords'

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const firstDay = instantOf('2026-12-16T09:00:00Z')

const ratingsToTheThirdMiss: ReadonlyArray<MemoryRating> = [
  ...(['good', 'good', 'again', 'good'] as const),
  ...(['again', 'good', 'good', 'again', 'good'] as const),
]

const readerOf = (ratings: ReadonlyArray<MemoryRating>, readAt: string): ReadLearnerWords =>
  new ReadLearnerWords({
    learnerWords: inMemoryLearnerWords([
      {
        playerId: 'ana',
        scaffold: 'es',
        cards: [cardReviewedAtEachDue('school', firstDay, ratings)],
      },
    ]),
    lessons: {
      ...inMemoryFrames([], new Map()),
      lessons: () => [{ ...lessonOne, theme: 'Around town', topic: 'dayToDay' }],
      keptSecondsBeforeDue: () => 28_800,
      wordsToWorkOnTerms: () => ({ misses: 2, lastReviews: 6, wordsPerRead: 10 }),
    },
    memoryTerms: defaultMemoryTerms,
    clock: { now: () => instantOf(readAt) },
  })

describe('ReadLearnerWords', () => {
  it('counts the misses of the last six reviews alone', async () => {
    const read = await readerOf(ratingsToTheThirdMiss, '2026-12-21T10:00:00Z').execute('ana')

    assert(read.ok)
    expect(read.value.toWorkOn).toEqual([{ wordId: 'school', missed: 2, of: 6 }])
  })

  it('no longer lists a word whose second miss left its last six reviews', async () => {
    const ratings = [...ratingsToTheThirdMiss, 'good', 'good'] as const

    const read = await readerOf(ratings, '2026-12-23T10:00:00Z').execute('ana')

    assert(read.ok)
    expect(read.value.words.map(({ wordId }) => wordId)).toEqual(['school'])
    expect(read.value.toWorkOn).toEqual([])
  })

  it('answers the refusal of the store', async () => {
    const read = await readerOf([], '2026-12-16T09:00:00Z').execute('nobody')

    expect(read).toEqual({ ok: false, error: { kind: 'AccountNotFound', playerId: 'nobody' } })
  })
})
