import { es } from '@mygame/catalog'
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { onRouterTransitionStart } from '@/instrumentation-client'
import { learnerAt, studyLesson } from '@/learner/learnerAt.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { holdAnswer } from '@/testing/heldAnswer.testSupport'
import { openTab } from '@/testing/openTab.testSupport'
import { type FakeApi, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openToday } from './openToday.testSupport'

const startWithLessonToStudy = (start: Partial<FakeApi> = {}): FakeApi =>
  startFakeApi({ learner: learnerAt(studyLesson(1)), ...start })

const studyButton = (number = 1): HTMLElement =>
  screen.getByRole('button', { name: es.lessonsLessonStudy({ number }) })

const study = (): Promise<void> => act(async () => void fireEvent.click(studyButton()))

const alreadyStudied = (): Response =>
  Response.json({ kind: 'LessonAlreadyStudied' }, { status: 409 })

it('starts the lesson it names', async () => {
  const startLesson = vi.fn((_request: unknown) => Response.json(learnerAt(studyLesson(1))))
  startWithLessonToStudy({ startLessonAnswer: startLesson })
  await openToday()

  await study()

  expect(startLesson.mock.calls).toEqual([[{ lessonId: 'lesson-1' }]])
})

it('goes to the words of the lesson once it is started', async () => {
  startWithLessonToStudy()
  await openToday()

  await study()

  expect(window.location.pathname).toBe('/learn/lessons/lesson-1')
})

it('opens nothing when the lesson starts after the learner left Today', async () => {
  const start = holdAnswer(learnerAt(studyLesson(1)))
  startWithLessonToStudy({ startLessonAnswer: start.answer })
  await openToday()
  await study()
  await openTab('me')

  await start.arrive()

  expect(window.location.pathname).toBe('/me')
})

it('opens nothing when the lesson starts after the learner left Today and came back', async () => {
  const start = holdAnswer(learnerAt(studyLesson(1)))
  startWithLessonToStudy({ startLessonAnswer: start.answer })
  await openToday()
  await study()
  await openTab('me')
  await openTab('today')

  await start.arrive()

  expect(window.location.pathname).toBe('/')
})

it('opens nothing when the lesson starts after the learner pressed Back', async () => {
  const start = holdAnswer(learnerAt(studyLesson(1)))
  startWithLessonToStudy({ startLessonAnswer: start.answer })
  fakeRouter.push('/me')
  await openToday()
  await study()
  await act(async () => window.history.back())
  await waitFor(() => expect(window.location.pathname).toBe('/me'))

  await start.arrive()

  expect(window.location.pathname).toBe('/me')
})

it('opens nothing when the lesson starts while the screen of another tab is still on its way', async () => {
  const start = holdAnswer(learnerAt(studyLesson(1)))
  startWithLessonToStudy({ startLessonAnswer: start.answer })
  await openToday()
  await study()
  fakeRouter.push.mockImplementationOnce(onRouterTransitionStart)
  await openTab('me')

  await start.arrive()

  expect(window.location.pathname).toBe('/')
})

it('still goes to the words when the learner pressed the tab already open', async () => {
  const start = holdAnswer(learnerAt(studyLesson(1)))
  startWithLessonToStudy({ startLessonAnswer: start.answer })
  await openToday()
  await study()
  await openTab('today')

  await start.arrive()

  expect(window.location.pathname).toBe('/learn/lessons/lesson-1')
})

it('has the screens read again when the lesson starts after the learner left Today', async () => {
  const start = holdAnswer(learnerAt(studyLesson(1)))
  startWithLessonToStudy({ startLessonAnswer: start.answer })
  await openToday()
  await study()
  await openTab('me')

  await start.arrive()

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
})

it('has the ring and the due count read again once the lesson is started', async () => {
  startWithLessonToStudy()
  await openToday()

  await study()

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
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

it('says why inside the card and stays on Today when the api is stopped', async () => {
  const api = startWithLessonToStudy()
  await openToday()
  api.isStopped = true

  await study()

  const card = screen.getByRole('region', { name: es.todayStartHere() })
  expect(within(card).getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(studyButton()).toBeDefined()
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
  expect(window.location.pathname).toBe('/')
})

it('says the lesson was already studied and stays on Today when the api refuses it', async () => {
  startWithLessonToStudy({ startLessonAnswer: alreadyStudied })
  await openToday()

  await study()

  expect(screen.getByRole('alert').textContent).toBe(es.refusalLessonAlreadyStudied())
  expect(window.location.pathname).toBe('/')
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
