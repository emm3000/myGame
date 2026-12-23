import { es } from '@mygame/catalog'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { learnerAt, studyLesson } from '@/learner/learnerAt.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { type FakeApi, reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openToday } from './openToday.testSupport'

const startWithLessonToStudy = (start: Partial<FakeApi> = {}): FakeApi =>
  startFakeApi({ learner: learnerAt(studyLesson(1)), ...start })

const studyButton = (number = 1): HTMLElement =>
  screen.getByRole('button', { name: es.lessonsLessonStudy({ number }) })

const study = (): Promise<void> => act(async () => void fireEvent.click(studyButton()))

const alreadyStudied = (): Response =>
  Response.json({ kind: 'LessonAlreadyStudied' }, { status: 409 })

it('starts the lesson and draws the next step', async () => {
  const startLesson = vi.fn((_request: unknown) => {
    api.learner = learnerAt(reviewsDue(1, 'lesson-1'))
    return Response.json(api.learner)
  })
  const api = startWithLessonToStudy({ startLessonAnswer: startLesson })
  await openToday()

  await study()

  expect(startLesson.mock.calls).toEqual([[{ lessonId: 'lesson-1' }]])
  expect(screen.getByRole('link', { name: es.lessonsLessonReadWords() })).toBeDefined()
})

it('sends one request for a double click', async () => {
  const startLesson = vi.fn(() => new Promise<Response>(() => undefined))
  startWithLessonToStudy({ startLessonAnswer: startLesson })
  await openToday()

  act(() => {
    studyButton().click()
    studyButton().click()
  })

  expect(startLesson).toHaveBeenCalledOnce()
  expect(studyButton().getAttribute('aria-busy')).toBe('true')
})

it('says why inside the card and keeps the screen when the api is stopped', async () => {
  const api = startWithLessonToStudy()
  await openToday()
  api.isStopped = true

  await study()

  const card = screen.getByRole('region', { name: es.todayStartHere() })
  expect(within(card).getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(studyButton()).toBeDefined()
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('says the lesson was already studied when the api refuses it', async () => {
  startWithLessonToStudy({ startLessonAnswer: alreadyStudied })
  await openToday()

  await study()

  expect(screen.getByRole('alert').textContent).toBe(es.refusalLessonAlreadyStudied())
})

it('forgets the refusal of one lesson at the next', async () => {
  const api = startWithLessonToStudy({ startLessonAnswer: alreadyStudied })
  await openToday()
  await study()
  api.learner = learnerAt(studyLesson(2))

  await act(async () => fakeRouter.refresh())

  expect(studyButton(2)).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})
