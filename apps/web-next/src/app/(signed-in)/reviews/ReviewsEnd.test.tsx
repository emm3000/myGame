import { en, es } from '@mygame/catalog'
import type { LearnerOverview, Reviews } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { knownLearner, nothingDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { finishSeparator } from '@/time/finishSeparator'
import { formatTimeLeft } from '@/time/formatTimeLeft'
import { openReviews, secondsAfterRead, sentenceDue } from './openReviews.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const oneDay = 24 * 60 * 60

const openWith = async (
  reviews: Partial<Reviews>,
  learner: Partial<LearnerOverview> = {},
): Promise<void> => {
  startFakeApi({
    learner: { ...knownLearner, ...learner },
    reviews: { ...nothingDue, ...reviews },
  })
  await openReviews()
}

const reviewsRegion = (): HTMLElement => screen.getByRole('region', { name: es.reviewTitle() })

it('says nothing is due and counts down to the next review', async () => {
  await openWith({ nextDueAt: secondsAfterRead(540) })

  expect(screen.getByText(es.reviewNothingDue())).toBeDefined()
  expect(screen.getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
})

it('tells a player with no words to review yet, with no countdown', async () => {
  await openWith({ nextDueAt: null })

  expect(screen.getByText(es.reviewNoCards())).toBeDefined()
  expect(screen.queryByRole('timer')).toBeNull()
})

it('sends the player to the phone when only sentences are left, with no countdown', async () => {
  await openWith({ due: [sentenceDue], nextDueAt: secondsAfterRead(540) })

  expect(screen.getByText(es.reviewSentencesOnPhone())).toBeDefined()
  expect(screen.queryByRole('timer')).toBeNull()
  expect(within(reviewsRegion()).queryByRole('textbox')).toBeNull()
})

it.each<[string, Partial<Reviews>]>([
  ['nothing is due', { nextDueAt: secondsAfterRead(540) }],
  ['there are no words to review', { nextDueAt: null }],
  ['only sentences are left', { due: [sentenceDue] }],
])('offers only the way back to Today when %s', async (_case, reviews) => {
  await openWith(reviews)

  const inReviews = within(reviewsRegion())
  expect(inReviews.getAllByRole('link').map((link) => link.getAttribute('href'))).toEqual(['/'])
  expect(inReviews.getByRole('link', { name: es.reviewBackToToday() })).toBeDefined()
  expect(inReviews.queryByRole('button')).toBeNull()
})

it('is written in English without Spanish help', async () => {
  await openWith(
    { nextDueAt: secondsAfterRead(oneDay) },
    { scaffold: 'none', chromePhase: 'english' },
  )

  const tomorrow = `${formatTimeLeft(oneDay)} ${finishSeparator} ${en.statusTomorrow({ time: '10:00' })}`
  for (const line of [
    en.reviewNothingDue(),
    en.reviewNextReview(),
    tomorrow,
    en.reviewBackToToday(),
  ]) {
    expect(shownLinesDrawnAlone(line, 'en')).toHaveLength(1)
  }
})

it('is written in English over Spanish in the both phase', async () => {
  await openWith({ nextDueAt: null }, { chromePhase: 'both' })

  expect(screen.getByText(en.reviewNoCards()).getAttribute('lang')).toBe('en')
  expect(screen.getByText(es.reviewNoCards()).getAttribute('lang')).toBe('es')
})
