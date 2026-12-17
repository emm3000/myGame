import { es } from '@mygame/catalog'
import type { DueReview, ReviewVerdict } from '@mygame/contracts'
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

const typedCue = {
  lessonId: 'lesson-1',
  dueAt: '2026-12-15T11:58:00.000Z',
  gloss: 'escuela',
  gappedFrame: [{ text: "We're at ____.", support: null }],
}

const schoolSentence: DueReview = {
  ...typedCue,
  wordId: 'lesson-1-2',
  mode: 'sentence',
  comparison: null,
}

const schoolRecall: DueReview = { ...typedCue, wordId: 'lesson-1-2', mode: 'recall' }

const homeRecall: DueReview = {
  ...typedCue,
  wordId: 'lesson-1-1',
  mode: 'recall',
  gloss: 'hogar',
  gappedFrame: [{ text: 'This is my ____.', support: null }],
}

const comparisonOfSchool: ReviewVerdict = {
  kind: 'comparison',
  word: 'school',
  frame: [{ text: "We're", isMissed: true }],
  typed: [{ text: 'school', isExtra: false }],
}

const readingDue = (first: ReadonlyArray<DueReview>, later = first): ApiClient['reviews'] => {
  const readOf = (due: ReadonlyArray<DueReview>) => ({
    ok: true as const,
    value: { due: [...due], readFirst: [], nextDueAt: null, readAt: '2026-12-15T12:00:00.000Z' },
  })
  return vi
    .fn<ApiClient['reviews']>()
    .mockResolvedValue(readOf(later))
    .mockResolvedValueOnce(readOf(first))
}

const showReview = async (
  reviews: ApiClient['reviews'],
  overrides: Partial<ApiClient> = {},
): Promise<HTMLElement> => {
  renderAppAt(
    '/reviews',
    stubApiClient({ currentPlayer: async () => knownPlayer, reviews, ...overrides }),
  )
  const region = await screen.findByRole('region', { name: es.reviewTitle() })
  await waitFor(() => expect(within(region).queryByText(es.reviewLoading())).toBeNull())
  return region
}

it('draws the recall behind a sentence recall, counting both as due', async () => {
  await showReview(readingDue([schoolSentence, homeRecall]))

  expect(screen.getByText('hogar')).toBeTruthy()
  expect(screen.queryByText('escuela')).toBeNull()
  expect(screen.getByText(es.reviewDueCount({ count: 2 }))).toBeTruthy()
})

it('sends the learner to the phone when only sentence recalls are due, with a link back and no field', async () => {
  const review = await showReview(readingDue([schoolSentence]))

  expect(within(review).getByText(es.reviewSentencesOnPhone())).toBeTruthy()
  expect(
    within(review).getByRole('link', { name: es.reviewBackToToday() }).getAttribute('href'),
  ).toBe('/')
  expect(within(review).queryByRole('textbox')).toBeNull()
})

it('leaves a word to the phone when its answer comes back compared', async () => {
  const answerReview = vi.fn(async () => ({
    ok: true as const,
    value: { verdict: comparisonOfSchool },
  }))
  const review = await showReview(readingDue([schoolRecall], [schoolSentence]), { answerReview })

  fireEvent.change(screen.getByLabelText(es.reviewAnswerField()), { target: { value: 'school' } })
  await act(async () => {
    fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  })

  expect(await within(review).findByText(es.reviewSentencesOnPhone())).toBeTruthy()
})
