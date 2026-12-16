import { es } from '@mygame/catalog'
import type { DueReview, LearnerOverview, ReviewAnswer } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

type RetainedWords = LearnerOverview['learning']['retainedWords']

const learnerHolding = (retainedWords: RetainedWords): LearnerOverview => ({
  ...knownLearner,
  learning: { retainedWords },
})

const signedInClient = (overrides: Partial<ApiClient>): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, ...overrides })

const showLearnerAt = async (path: string, retainedWords: RetainedWords): Promise<void> => {
  const learner = learnerHolding(retainedWords)
  renderAppAt(path, signedInClient({ learner: async () => ({ ok: true, value: learner }) }))
  await passSeconds(0)
}

const header = (): HTMLElement => screen.getByRole('banner')

const ringOf = (count: number, total: number): HTMLElement =>
  screen.getByRole('img', { name: es.shellRetainedWords({ count, total }) })

const schoolRecall: DueReview = {
  wordId: 'lesson-1-2',
  lessonId: 'lesson-1',
  dueAt: knownLearner.readAt,
  mode: 'recall',
  gloss: 'escuela',
  gappedFrame: [{ text: 'I walk to ____ every day.', support: null }],
}

const correctSchool: ReviewAnswer['verdict'] = {
  kind: 'correct',
  word: 'school',
  gloss: 'escuela',
  dueAt: knownLearner.readAt,
  stableWordCount: 0,
  retainedWordCount: 0,
  retainedLesson: null,
}

it('hides the ring while the count is null', async () => {
  await showLearnerAt('/', null)

  expect(within(header()).queryByRole('img')).toBeNull()
})

it('shows the retained words in the ring', async () => {
  await showLearnerAt('/', { count: 3, total: 5 })

  expect(ringOf(3, 5)).toBeTruthy()
})

it('shows the ring on Learn too', async () => {
  await showLearnerAt('/learn', { count: 3, total: 5 })

  expect(ringOf(3, 5)).toBeTruthy()
})

it('says the count to a screen reader', async () => {
  await showLearnerAt('/', { count: 3, total: 5 })

  expect(within(header()).getByRole('img').getAttribute('aria-label')).toBe(
    '3 de 5 palabras aprendidas',
  )
})

it('says a total of one word in the singular', async () => {
  await showLearnerAt('/', { count: 1, total: 1 })

  expect(within(header()).getByRole('img').getAttribute('aria-label')).toBe(
    '1 de 1 palabra aprendida',
  )
})

it('moves the ring on no answer short of retained', async () => {
  const learner = learnerHolding({ count: 2, total: 5 })
  renderAppAt(
    '/reviews',
    signedInClient({
      learner: async () => ({ ok: true, value: learner }),
      reviews: async () => ({
        ok: true,
        value: { due: [schoolRecall], readFirst: [], nextDueAt: null, readAt: knownLearner.readAt },
      }),
      answerReview: async () => ({ ok: true, value: { verdict: correctSchool } }),
    }),
  )
  await passSeconds(0)

  fireEvent.change(screen.getByLabelText(es.reviewAnswerField()), { target: { value: 'school' } })
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)

  expect(screen.getByText(es.reviewCorrect())).toBeTruthy()
  expect(ringOf(2, 5)).toBeTruthy()
})

const instantAfter = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const retainingAWordAfterAMinute: ApiClient['learner'] = async () => ({
  ok: true,
  value:
    Date.now() < Date.parse(instantAfter(60))
      ? { ...learnerHolding({ count: 1, total: 5 }), nextDueAt: instantAfter(60) }
      : {
          ...learnerHolding({ count: 2, total: 5 }),
          readAt: instantAfter(60),
          nextDueAt: instantAfter(660),
        },
})

const segmentsRising = (): ReadonlyArray<Element> => [
  ...header().querySelectorAll('[data-registers="ring"]'),
]

const spokenLines = (): ReadonlyArray<string> =>
  [...document.querySelectorAll('body > div > [aria-live="polite"]')]
    .map((region) => region.textContent ?? '')
    .filter((line) => line !== '')

it('moves the ring when a word is retained', async () => {
  renderAppAt('/me', signedInClient({ learner: retainingAWordAfterAMinute }))
  await passSeconds(0)
  const risingAtFirst = segmentsRising().length

  await passSeconds(60)

  expect(ringOf(2, 5)).toBeTruthy()
  expect([risingAtFirst, segmentsRising().length]).toEqual([0, 1])
})

it('moves the ring at once under reduced motion', async () => {
  renderAppAt('/me', signedInClient({ learner: retainingAWordAfterAMinute }))
  await passSeconds(0)
  await passSeconds(60)

  const motionClasses = segmentsRising()
    .flatMap((segment) => [...segment.classList])
    .filter((name) => name.includes('transition-'))

  expect(motionClasses).toEqual(['motion-safe:transition-ring'])
})

it('speaks a word retained once, through the repaints that follow', async () => {
  renderAppAt('/me', signedInClient({ learner: retainingAWordAfterAMinute }))
  await passSeconds(0)
  await passSeconds(60)
  const spokenAtTheRise = spokenLines()
  const line = document.querySelector('body > div > [aria-live="polite"] > span')

  await passSeconds(120)

  expect(spokenAtTheRise).toEqual([es.shellRetainedWords({ count: 2, total: 5 })])
  expect(document.querySelector('body > div > [aria-live="polite"] > span')).toBe(line)
})
