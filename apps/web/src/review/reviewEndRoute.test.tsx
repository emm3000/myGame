import { es } from '@mygame/catalog'
import type { DueReview, LearnerOverview, Reviews } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { goControls } from '../lessons/goControls.testSupport'
import { correctVerdictOf } from './verdicts.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

type Lesson = LearnerOverview['lessons'][number]

const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  topic: 'dayToDay',
  isStudied: true,
  isRetained: false,
  words: Array.from({ length: 5 }, (_, index) => ({
    wordId: `lesson-${number}-${index + 1}`,
    word: null,
    standing: 'recognize',
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  })),
  enteringWordCount: 5,
  ...overrides,
})

const learnerWith = (overrides: Partial<LearnerOverview>): LearnerOverview => ({
  ...knownLearner,
  lessons: [lessonOf(1), lessonOf(2)],
  ...overrides,
})

const recallOf = (lessonId: string, word: string): DueReview => ({
  wordId: `${lessonId}-${word}`,
  lessonId,
  dueAt: knownLearner.readAt,
  mode: 'recall',
  gloss: `gloss of ${word}`,
  gappedFrame: [{ text: 'I walk to ____ every day.', support: null }],
})

const reviewsOf = (
  due: ReadonlyArray<DueReview>,
  readFirst: ReadonlyArray<string>,
  nextDueAt: string | null = null,
): Reviews => ({ due: [...due], readFirst: [...readFirst], nextDueAt, readAt: knownLearner.readAt })

const correctSchool = correctVerdictOf({
  word: 'school',
  gloss: 'escuela',
  dueAt: '2026-11-12T09:00:00.000Z',
  stableWordCount: 0,
  retainedWordCount: 0,
  retainedLesson: null,
})

const readingInTurn = (...answers: ReadonlyArray<Reviews>): ApiClient['reviews'] => {
  const reviews = vi.fn<ApiClient['reviews']>()
  for (const answer of answers) {
    reviews.mockResolvedValueOnce({ ok: true, value: answer })
  }
  const last = answers.at(-1)
  return last === undefined ? reviews : reviews.mockResolvedValue({ ok: true, value: last })
}

const showReviews = async (
  reviews: ApiClient['reviews'],
  overrides: Partial<ApiClient> = {},
): Promise<void> => {
  renderAppAt(
    '/reviews',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      learner: async () => ({ ok: true, value: learnerWith({}) }),
      reviews,
      answerReview: async () => ({ ok: true, value: { verdict: correctSchool } }),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

const answerAndGoOn = async (): Promise<void> => {
  fireEvent.change(screen.getByLabelText(es.reviewAnswerField()), { target: { value: 'school' } })
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)
  fireEvent.click(screen.getByRole('button', { name: es.reviewNext() }))
  await passSeconds(0)
}

it('sends the player to the words when a lesson finishes during the reviews', async () => {
  await showReviews(
    readingInTurn(
      reviewsOf([recallOf('lesson-1', 'school')], []),
      reviewsOf([recallOf('lesson-2', 'farm')], ['lesson-2']),
    ),
  )

  await answerAndGoOn()

  expect(screen.getByRole('heading', { name: es.reviewLessonReady({ number: 2 }) })).toBeTruthy()
  expect(screen.getByRole('link', { name: es.lessonsLessonReadWords() }).getAttribute('href')).toBe(
    '/learn/lessons/lesson-2',
  )
  expect(screen.queryByLabelText(es.reviewAnswerField())).toBeNull()
})

it('never sends back a player who walked the words', async () => {
  await showReviews(readingInTurn(reviewsOf([recallOf('lesson-2', 'farm')], ['lesson-2'])))

  expect(screen.getByLabelText(es.reviewAnswerField())).toBeTruthy()
  expect(screen.queryByRole('link', { name: es.lessonsLessonReadWords() })).toBeNull()
})

it('reviews the earlier cards before it stops at the finished lesson', async () => {
  await showReviews(
    readingInTurn(
      reviewsOf([recallOf('lesson-1', 'school'), recallOf('lesson-1', 'home')], []),
      reviewsOf([recallOf('lesson-1', 'home'), recallOf('lesson-2', 'farm')], ['lesson-2']),
    ),
  )

  await answerAndGoOn()

  expect(screen.getByLabelText(es.reviewAnswerField())).toBeTruthy()
  expect(screen.getByText('gloss of home')).toBeTruthy()
})

it('stops at the finished lesson with no line while the learner is unread', async () => {
  await showReviews(
    readingInTurn(
      reviewsOf([recallOf('lesson-1', 'school')], []),
      reviewsOf([recallOf('lesson-2', 'farm')], ['lesson-2']),
    ),
    { learner: async () => ({ ok: false, refusal: 'Unexpected' }) },
  )

  await answerAndGoOn()

  expect(goControls()).toEqual([es.lessonsLessonReadWords()])
  expect(screen.queryByRole('heading', { level: 2 })).toBeNull()
})

it("offers a way back at the review's end", async () => {
  await showReviews(readingInTurn(reviewsOf([], [], '2026-11-10T10:00:00.000Z')))

  expect(goControls()).toEqual([es.reviewBackToToday()])
  expect(screen.getByRole('link', { name: es.reviewBackToToday() }).getAttribute('href')).toBe('/')
})

it('offers a way back when the player holds no cards', async () => {
  await showReviews(readingInTurn(reviewsOf([], [])))

  expect(goControls()).toEqual([es.reviewBackToToday()])
})

const laterReview = '2026-11-10T10:00:00.000Z'

const retainedLessonOne = lessonOf(1, {
  isRetained: true,
  words: lessonOf(1).words.map((word) => ({ ...word, standing: 'retained' as const })),
})

const pathSection = (number: number): HTMLElement =>
  screen.getByRole('region', { name: es.lessonsLessonTitle({ number }) })

const showEndWith = (learner: LearnerOverview): Promise<void> =>
  showReviews(readingInTurn(reviewsOf([], [], laterReview)), {
    learner: async () => ({ ok: true, value: learner }),
  })

it("shows the lesson path at the review's end", async () => {
  await showEndWith(learnerWith({ lessons: [retainedLessonOne, lessonOf(2)] }))

  const path = within(pathSection(2))
  expect(path.getByText(es.lessonsPathStudied())).toBeTruthy()
  expect(path.getAllByText(es.lessonsPathCount({ count: 5, total: 5 }))).toHaveLength(1)
})

it('skips a retained lesson on the path even when a word of it slipped back', async () => {
  const slippedBack = { ...retainedLessonOne, words: lessonOf(1).words }
  await showEndWith(learnerWith({ lessons: [slippedBack, lessonOf(2)] }))

  expect(pathSection(2)).toBeTruthy()
  expect(screen.queryByRole('region', { name: es.lessonsLessonTitle({ number: 1 }) })).toBeNull()
})

it('shows no lesson path once every studied lesson is retained', async () => {
  const notStarted = lessonOf(2, {
    isStudied: false,
    words: lessonOf(2).words.map((word, index) => ({
      ...word,
      word: `word ${index + 1}`,
      standing: 'notStarted' as const,
    })),
  })
  await showEndWith(learnerWith({ lessons: [retainedLessonOne, notStarted] }))

  expect(screen.queryByRole('region', { name: es.lessonsLessonTitle({ number: 2 }) })).toBeNull()
})

it('shows no lesson path while the learner is unread', async () => {
  await showReviews(readingInTurn(reviewsOf([], [], laterReview)), {
    learner: async () => ({ ok: false, refusal: 'Unexpected' }),
  })

  expect(screen.queryByText(es.lessonsPathStudied())).toBeNull()
  expect(goControls()).toEqual([es.reviewBackToToday()])
})
