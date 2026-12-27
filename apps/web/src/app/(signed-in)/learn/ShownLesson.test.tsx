import { en, es } from '@mygame/catalog'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { lessonOf, wordsAt } from '@/learner/learnerAt.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { holdAnswer } from '@/testing/heldAnswer.testSupport'
import { openTab } from '@/testing/openTab.testSupport'
import { type FakeApi, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openLearn, secondLessonNext, showLessonOfRow, shownLesson } from './openLearn.testSupport'

const startWithSecondLessonNext = (start: Partial<FakeApi> = {}): FakeApi =>
  startFakeApi({ learner: secondLessonNext(), ...start })

const studyButton = (number: number): HTMLElement =>
  within(shownLesson(number)).getByRole('button', { name: es.lessonsLessonStudy({ number }) })

const study = (number: number): Promise<void> =>
  act(async () => void fireEvent.click(studyButton(number)))

const alreadyStudied = (): Response =>
  Response.json({ kind: 'LessonAlreadyStudied' }, { status: 409 })

it('shows the theme of the next lesson in English', async () => {
  startWithSecondLessonNext()

  await openLearn()

  expect(within(shownLesson(2)).getByText('Theme 2').lang).toBe('en')
})

it('counts the words of the lesson', async () => {
  const words = wordsAt('notStarted', 'notStarted', 'notStarted', 'notStarted', 'notStarted')
  startFakeApi({ learner: secondLessonNext({ lessons: [lessonOf(1, { words })] }) })

  await openLearn()

  expect(within(shownLesson(1)).getByText(es.lessonsLessonWords({ count: 5 }))).toBeDefined()
})

it('counts the words in English under none', async () => {
  const learner = secondLessonNext({
    lessons: [lessonOf(1, { words: wordsAt('notStarted', 'notStarted') })],
    scaffold: 'none',
    chromePhase: 'english',
  })
  startFakeApi({ learner })

  await openLearn()

  expect(screen.getByText(en.lessonsLessonWords({ count: 2 })).lang).toBe('en')
})

it('starts the lesson it shows', async () => {
  const startLesson = vi.fn((_request: unknown) => Response.json(secondLessonNext()))
  startWithSecondLessonNext({ startLessonAnswer: startLesson })
  await openLearn()

  await study(2)

  expect(startLesson.mock.calls).toEqual([[{ lessonId: 'lesson-2' }]])
})

it('goes to the words of the lesson once it is started', async () => {
  startWithSecondLessonNext()
  await openLearn()

  await study(2)

  expect(window.location.pathname).toBe('/learn/lessons/lesson-2')
})

it('goes to the lesson it started even when another is shown before the api answers', async () => {
  const start = holdAnswer(secondLessonNext())
  startWithSecondLessonNext({ startLessonAnswer: start.answer })
  await openLearn()
  await study(2)
  await showLessonOfRow(3)

  await start.arrive()

  expect(window.location.pathname).toBe('/learn/lessons/lesson-2')
})

it('opens nothing when the lesson starts after the learner left Learn', async () => {
  const start = holdAnswer(secondLessonNext())
  startWithSecondLessonNext({ startLessonAnswer: start.answer })
  await openLearn()
  await study(2)
  await openTab('me')

  await start.arrive()

  expect(window.location.pathname).toBe('/me')
})

it('opens nothing when the learner showed another lesson, left Learn and came back', async () => {
  const start = holdAnswer(secondLessonNext())
  startWithSecondLessonNext({ startLessonAnswer: start.answer })
  await openLearn()
  await study(2)
  await showLessonOfRow(3)
  await openTab('me')
  await openTab('learn')

  await start.arrive()

  expect(window.location.pathname).toBe('/learn')
})

it('has the ring and the due count read again once the lesson is started', async () => {
  startWithSecondLessonNext()
  await openLearn()

  await study(2)

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
})

it('sends one request for a double click', async () => {
  const startLesson = vi.fn(() => new Promise<Response>(() => undefined))
  startWithSecondLessonNext({ startLessonAnswer: startLesson })
  await openLearn()

  act(() => {
    studyButton(2).click()
    studyButton(2).click()
  })

  expect(startLesson).toHaveBeenCalledOnce()
  expect(studyButton(2).getAttribute('aria-busy')).toBe('true')
})

it.each([
  ['refuses it', { startLessonAnswer: alreadyStudied }, es.refusalLessonAlreadyStudied()],
  [
    'fails',
    { startLessonAnswer: () => new Response(null, { status: 500 }) },
    es.refusalUnexpected(),
  ],
])('says why under the lesson and stays on Learn when the api %s', async (_case, start, line) => {
  startWithSecondLessonNext(start)
  await openLearn()

  await study(2)

  expect(within(shownLesson(2)).getByRole('alert').textContent).toBe(line)
  expect(window.location.pathname).toBe('/learn')
})

it('forgets the refusal of one lesson when another is shown', async () => {
  startWithSecondLessonNext({ startLessonAnswer: alreadyStudied })
  await openLearn()
  await study(2)

  await showLessonOfRow(3)

  expect(shownLesson(3)).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it('starts the lesson picked from its row', async () => {
  const startLesson = vi.fn((_request: unknown) => Response.json(secondLessonNext()))
  startWithSecondLessonNext({ startLessonAnswer: startLesson })
  await openLearn()

  await showLessonOfRow(3)
  await study(3)

  expect(startLesson.mock.calls).toEqual([[{ lessonId: 'lesson-3' }]])
})

it('names its button in English over Spanish in the both phase', async () => {
  startWithSecondLessonNext({ learner: secondLessonNext({ chromePhase: 'both' }) })

  await openLearn()

  const english = en.lessonsLessonStudy({ number: 2 })
  const spanish = es.lessonsLessonStudy({ number: 2 })
  expect(screen.getByRole('button', { name: `${english} ${spanish}` })).toBeDefined()
})
