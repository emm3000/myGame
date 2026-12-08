import type { Reviews, TownOverview } from '@mygame/contracts'
import { act } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { AppRouter } from '../router'

const readAt = Date.parse(knownTown.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const secondsAfterRead = (seconds: number): string =>
  new Date(readAt + seconds * 1000).toISOString()

const dueReview: Reviews['due'][number] = {
  wordId: 'word-1',
  lessonId: 'lesson-1',
  dueAt: secondsAfterRead(-60),
  mode: 'recall',
  gloss: 'río',
  gappedFrame: [{ text: 'The ____ is cold.', support: null }],
}

const reviewsReads = (
  overrides: Partial<Reviews>,
): ReturnType<typeof vi.fn<ApiClient['reviews']>> =>
  vi.fn<ApiClient['reviews']>().mockResolvedValue({
    ok: true,
    value: {
      due: [],
      readFirst: [],
      nextDueAt: null,
      readAt: knownTown.readAt,
      ...overrides,
    },
  })

const showLessonWords = async (
  reviews: ApiClient['reviews'],
  town: () => TownOverview = () => knownTown,
): Promise<AppRouter> => {
  const router = renderAppAt(
    '/learn/lessons/lesson-1',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: town() }),
      reviews,
    }),
  )
  await passSeconds(0)
  return router
}

it.each([
  ['in step with', 0],
  ['ahead of', 3000],
])('re-reads at the next review on a device clock %s the server', async (_clock, skewMs) => {
  vi.setSystemTime(readAt + skewMs)
  const reviews = reviewsReads({ nextDueAt: secondsAfterRead(30) })
  await showLessonWords(reviews)
  await passSeconds(29)
  const readsBefore = reviews.mock.calls.length

  await passSeconds(1)

  expect([readsBefore, reviews.mock.calls.length]).toEqual([1, 2])
})

it('cancels the re-read at the next review when the player leaves the words', async () => {
  const reviews = reviewsReads({ nextDueAt: secondsAfterRead(30) })
  const router = await showLessonWords(reviews)
  await act(() => router.navigate({ to: '/me' }))

  await passSeconds(30)

  expect(reviews).toHaveBeenCalledTimes(1)
})

it.each<[string, Partial<Reviews>]>([
  ['with reviews due', { due: [dueReview], nextDueAt: secondsAfterRead(30) }],
  ['with no review ahead', {}],
  ['when the next review already passed at the read', { nextDueAt: secondsAfterRead(-30) }],
  ['with a next review past the longest timer', { nextDueAt: secondsAfterRead(30 * 24 * 3600) }],
])('reads once %s', async (_state, overrides) => {
  const reviews = reviewsReads(overrides)
  await showLessonWords(reviews)

  await passSeconds(60)

  expect(reviews).toHaveBeenCalledTimes(1)
})

it("reads no more at a lesson's start", async () => {
  const lessonRunning: TownOverview = {
    ...knownTown,
    lessonSlot: {
      lessonId: 'lesson-2',
      startedAt: knownTown.readAt,
      finishesAt: secondsAfterRead(240),
    },
  }
  const reviews = reviewsReads({})
  await showLessonWords(reviews, () => (Date.now() < readAt + 60_000 ? knownTown : lessonRunning))

  await passSeconds(60)

  expect(reviews).toHaveBeenCalledTimes(1)
})
