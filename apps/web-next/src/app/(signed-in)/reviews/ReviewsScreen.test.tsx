import { es } from '@mygame/catalog'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import {
  type FakeApi,
  knownLearner,
  nothingDue,
  startFakeApi,
} from '@/testing/startFakeApi.testSupport'
import {
  comeBackAfterASecond,
  openReviews,
  recallDue,
  secondsAfterRead,
  sentenceDue,
} from './openReviews.testSupport'
import ReviewsPage from './page'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = (seconds: number): Promise<unknown> =>
  act(() => vi.advanceTimersByTimeAsync(seconds * 1000))

const retryButton = (): HTMLElement => screen.getByRole('button', { name: es.reviewRetry() })

const pressRetry = (): Promise<void> => act(async () => void fireEvent.click(retryButton()))

const openWithFailedRead = async (): Promise<FakeApi> => {
  const api = startFakeApi({ reviewsStatus: 500 })
  await openReviews()
  return api
}

const readsOfReviews = ({ asked }: FakeApi): number =>
  asked.filter((address) => address.endsWith('/reviews')).length

it.each([
  ['in step with the server', 0],
  ['3 seconds behind it', -3],
  ['3 seconds ahead of it', 3],
  ['an hour ahead of it', 3600],
])(
  'reads the reviews again when the next one comes due, on a device clock %s',
  async (_clock, secondsAhead) => {
    vi.setSystemTime(secondsAfterRead(secondsAhead))
    const nextDueAt = secondsAfterRead(30)
    const api = startFakeApi({
      learner: { ...knownLearner, nextDueAt },
      reviews: { ...nothingDue, nextDueAt },
    })
    await openReviews()
    await passSeconds(29)
    const readsBefore = readsOfReviews(api)

    await passSeconds(1)

    expect([readsBefore, readsOfReviews(api)]).toEqual([1, 2])
  },
)

it('does not draw the end while a review can be answered here', async () => {
  startFakeApi({ reviews: { ...nothingDue, due: [sentenceDue, recallDue] } })

  await openReviews()

  expect(screen.queryByText(es.reviewSentencesOnPhone())).toBeNull()
  expect(screen.queryByRole('link', { name: es.reviewBackToToday() })).toBeNull()
})

it('keeps the shell and the title when only the reviews cannot be read', async () => {
  await openWithFailedRead()

  expect(screen.getByRole('banner')).toBeDefined()
  const reviews = within(screen.getByRole('region', { name: es.reviewTitle() }))
  expect(reviews.getByRole('alert').textContent).toBe(es.reviewFailed())
})

it('draws the reviews at a try, once the api can give them', async () => {
  const api = await openWithFailedRead()
  api.reviewsStatus = 200

  await pressRetry()

  expect(screen.getByText(es.reviewNoCards())).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it('draws the reviews when the player comes back to the tab, once the api can give them', async () => {
  const api = await openWithFailedRead()
  api.reviewsStatus = 200

  await comeBackAfterASecond()

  expect(screen.getByText(es.reviewNoCards())).toBeDefined()
  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
})

it('says the reviews are being read while a try is unanswered', async () => {
  await openWithFailedRead()
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await pressRetry()

  expect(screen.getByRole('alert').textContent).toBe(es.reviewFailed())
  expect(retryButton().getAttribute('aria-busy')).toBe('true')
  expect(screen.getByText(es.reviewLoading())).toBeDefined()
})

it('sends a player with no session to sign in, not to a failed read', async () => {
  startFakeApi({ player: 'signedOut' })

  await expect(ReviewsPage()).rejects.toThrow('redirected to /sign-in')
})
