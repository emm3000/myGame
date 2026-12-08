import type { Reviews } from '@mygame/contracts'
import { act } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'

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

const noReviewAhead: Reviews = {
  due: [],
  readFirst: [],
  nextDueAt: null,
  readAt: knownTown.readAt,
}

const showReviews = async (
  nextReviewInSeconds: number,
): Promise<ReturnType<typeof vi.fn<ApiClient['reviews']>>> => {
  const nextDueAt = new Date(readAt + nextReviewInSeconds * 1000).toISOString()
  const reviews = vi
    .fn<ApiClient['reviews']>()
    .mockResolvedValue({ ok: true, value: noReviewAhead })
    .mockResolvedValueOnce({ ok: true, value: { ...noReviewAhead, nextDueAt } })
  renderAppAt(
    '/reviews',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: knownTown }),
      reviews,
    }),
  )
  await passSeconds(0)
  return reviews
}

it('reads the reviews once with the next review past the longest timer', async () => {
  const reviews = await showReviews(30 * 24 * 3600)

  await passSeconds(60)

  expect(reviews).toHaveBeenCalledTimes(1)
})

it('reads the reviews once when the next review already passed at the read', async () => {
  const reviews = await showReviews(-30)

  await passSeconds(60)

  expect(reviews).toHaveBeenCalledTimes(1)
})

it('reads the reviews again when the next review comes due', async () => {
  const reviews = await showReviews(30)
  await passSeconds(29)
  const readsBefore = reviews.mock.calls.length

  await passSeconds(1)

  expect([readsBefore, reviews.mock.calls.length]).toEqual([1, 2])
})
