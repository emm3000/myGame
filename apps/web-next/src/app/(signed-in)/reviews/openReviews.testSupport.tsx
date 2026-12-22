import { es } from '@mygame/catalog'
import type { DueReview, ReviewAnswer, Reviews, ReviewVerdict } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { type ReactElement, startTransition, useEffect } from 'react'
import { vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { type FakeApi, knownLearner, nothingDue } from '@/testing/startFakeApi.testSupport'
import ReviewsPage from './page'

const readsNotDrawn: Array<() => void> = []

function EndReads(): null {
  useEffect(() => {
    for (const end of readsNotDrawn.splice(0)) {
      end()
    }
  })
  return null
}

const drawReviews = async (): Promise<ReactElement> => (
  <>
    {await ReviewsPage()}
    <EndReads />
  </>
)

let slowRead: Promise<void> = Promise.resolve()

const readAgainAsNextDoes = (): void => {
  const readAgain = fakeRouter.refresh.getMockImplementation()
  fakeRouter.refresh.mockImplementation(() =>
    startTransition(async () => {
      await slowRead
      const drawn = new Promise<void>((resolve) => readsNotDrawn.push(resolve))
      readAgain?.()
      await drawn
    }),
  )
}

export const openReviews = async (): Promise<void> => {
  await openSignedIn('/reviews', drawReviews)
  readAgainAsNextDoes()
}

const drawWhatArrived = (): Promise<unknown> => act(() => vi.advanceTimersByTimeAsync(0))

export const settle = async (): Promise<void> => {
  await drawWhatArrived()
  await drawWhatArrived()
}

export const holdNextRead = (): (() => Promise<void>) => {
  let finish = (): void => undefined
  slowRead = new Promise((resolve) => {
    finish = resolve
  })
  return () => {
    slowRead = Promise.resolve()
    finish()
    return settle()
  }
}

export const comeBackAfterASecond = async (): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(1000))
  window.dispatchEvent(new Event('focus'))
  await settle()
}

export const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const schoolDue = {
  wordId: 'word-school',
  lessonId: 'lesson-1',
  dueAt: secondsAfterRead(-60),
  gloss: 'escuela',
  gappedFrame: [{ text: "We're at ____.", support: null }],
}

export const recallDue: DueReview = { ...schoolDue, mode: 'recall' }

export const sentenceDue: DueReview = { ...schoolDue, mode: 'sentence', comparison: null }

export const recognitionOf = (
  word: string,
  gloss: string,
  overrides: Partial<Extract<DueReview, { readonly mode: 'recognition' }>> = {},
): DueReview => ({
  wordId: `word-${word}`,
  lessonId: 'lesson-1',
  dueAt: secondsAfterRead(-60),
  mode: 'recognition',
  word,
  frame: [
    { text: `We have a ${word} in this `, support: null },
    { text: 'town', support: { shown: 'beside', text: 'pueblo', language: 'es' } },
    { text: '.', support: null },
  ],
  choices: [
    { choiceId: `choice-${word}`, gloss },
    { choiceId: 'choice-money', gloss: 'dinero' },
  ],
  ...overrides,
})

export const homeDue = recognitionOf('home', 'hogar')
export const farmDue = recognitionOf('farm', 'granja')
export const roadDue = recognitionOf('road', 'camino')

export const reviewsOf = (...due: ReadonlyArray<DueReview>): Reviews => ({
  ...nothingDue,
  due: [...due],
})

const rated = {
  word: 'school',
  gloss: 'escuela',
  dueAt: secondsAfterRead(600),
  stableWordCount: 0,
  retainedWordCount: 0,
}

type VerdictOf<Kind extends ReviewVerdict['kind']> = Extract<ReviewVerdict, { readonly kind: Kind }>

export const right: VerdictOf<'correct'> = { ...rated, kind: 'correct', retainedLesson: null }

export const wrong: VerdictOf<'wrong'> = { ...rated, kind: 'wrong' }

export const graded = (verdict: ReviewVerdict): Response => {
  const answer: ReviewAnswer = { verdict }
  return Response.json(answer)
}

export const answersOnce = (
  api: FakeApi,
  verdict: ReviewVerdict,
  ...dueAfter: ReadonlyArray<DueReview>
): void => {
  api.answerReviewAnswer = () => {
    api.reviews = reviewsOf(...dueAfter)
    return graded(verdict)
  }
}

export const button = (name: string): HTMLElement => screen.getByRole('button', { name })

export const press = async (name: string): Promise<void> => {
  fireEvent.click(button(name))
  await settle()
}

export const answerField = (): HTMLElement => screen.getByLabelText(es.reviewAnswerField())

export const type = (typed: string): boolean =>
  fireEvent.change(answerField(), { target: { value: typed } })

export const typeAndCheck = async (typed: string): Promise<void> => {
  type(typed)
  await press(es.reviewCheck())
}

export const chooseAndCheck = async (gloss: string): Promise<void> => {
  fireEvent.click(screen.getByRole('radio', { name: gloss }))
  await press(es.reviewCheck())
}

export const sentTo = (api: FakeApi, ending: string): number =>
  api.asked.filter((address) => address.startsWith('/api/') && address.endsWith(ending)).length
