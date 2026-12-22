import { en, es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { skeletonBlocks } from '@/design-system/loadingSkeleton.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import ReviewsLoading from './loading'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const openLoading = (): Promise<void> => openSignedIn('/reviews', async () => <ReviewsLoading />)

const loadingLine = (line: string): string | null | undefined =>
  screen.getByText(line).closest('[role="status"]')?.textContent

it('says under the title that the reviews are being read', async () => {
  startFakeApi()

  await openLoading()

  expect(screen.getByRole('heading', { level: 1, name: es.reviewTitle() })).toBeDefined()
  expect(loadingLine(es.reviewLoading())).toBe(es.reviewLoading())
})

it('says it in English without Spanish help', async () => {
  startFakeApi({ learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' } })

  await openLoading()

  expect(loadingLine(en.reviewLoading())).toBe(en.reviewLoading())
})

it('draws the shape of a review: its count, its card, its answer and its button', async () => {
  startFakeApi()
  await openLoading()

  await act(() => vi.advanceTimersByTimeAsync(1000))

  const heights = skeletonBlocks().map((block) =>
    block.className.split(' ').find((name) => /^(min-h|size)-/.test(name)),
  )
  expect(heights).toEqual(['min-h-control', 'size-place-card', 'size-thumbnail', 'min-h-action'])
})
