import { en } from '@mygame/catalog'
import type { LearnerOverview, Reviews } from '@mygame/contracts'
import { act } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { shownLinesDrawnAlone } from '../copy/lineDrawnAlone.testSupport'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'
import { finishSeparator } from '../time/finishSeparator'
import { formatTimeLeft } from '../time/formatTimeLeft'

const readAt = Date.parse(knownLearner.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const noScaffold: Pick<LearnerOverview, 'scaffold' | 'chromePhase'> = {
  scaffold: 'none',
  chromePhase: 'english',
}

const nothingDueTillTomorrow: Reviews = {
  due: [],
  readFirst: [],
  nextDueAt: new Date(readAt + 86_400_000).toISOString(),
  readAt: knownLearner.readAt,
}

it('counts down to the next review in English under none', async () => {
  renderAppAt(
    '/reviews',
    stubApiClient({
      currentPlayer: async () => ({ ...knownPlayer, ...noScaffold }),
      learner: learnerReadIn(noScaffold),
      reviews: async () => ({ ok: true, value: nothingDueTillTomorrow }),
    }),
  )
  await act(() => vi.advanceTimersByTimeAsync(0))

  const nextReview = `${formatTimeLeft(86_400)} ${finishSeparator} ${en.statusTomorrow({ time: '10:00' })}`

  expect(shownLinesDrawnAlone(nextReview, 'en')).not.toHaveLength(0)
})
