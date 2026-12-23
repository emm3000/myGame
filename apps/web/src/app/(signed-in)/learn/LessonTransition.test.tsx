import { cleanup } from '@testing-library/react'
import type { ReactElement, ViewTransitionProps } from 'react'
import { expect, it, vi } from 'vitest'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  learnerWith,
  openLesson,
  twoWordLesson,
  wordBlock,
} from './lessons/[lessonId]/openLesson.testSupport'
import { openLearn, secondLessonNext, shownLesson } from './openLearn.testSupport'

vi.mock('react', async (importReact) => ({
  ...(await importReact<typeof import('react')>()),
  ViewTransition: ({
    name,
    share,
    default: other,
    children,
  }: ViewTransitionProps): ReactElement => (
    <div data-transition={name} data-as-pair={share} data-otherwise={other}>
      {children}
    </div>
  ),
}))

const transitionAround = (element: HTMLElement): DOMStringMap | undefined =>
  element.closest<HTMLElement>('[data-transition]')?.dataset

const cardTransition = async (number: number): Promise<DOMStringMap | undefined> => {
  startFakeApi({ learner: secondLessonNext() })
  await openLearn(`/learn?lesson=lesson-${number}`)
  const transition = transitionAround(shownLesson(number))
  cleanup()
  return transition
}

const screenTransition = async (number: number): Promise<DOMStringMap | undefined> => {
  startFakeApi({ learner: learnerWith([twoWordLesson(number)]) })
  await openLesson(number)
  const transition = transitionAround(wordBlock(`first${number}`))
  cleanup()
  return transition
}

it('gives the card and the screen of a lesson one name, which no other lesson has', async () => {
  expect((await cardTransition(2))?.transition).toBe('lesson-2')
  expect((await screenTransition(2))?.transition).toBe('lesson-2')
  expect((await cardTransition(3))?.transition).toBe('lesson-3')
  expect((await screenTransition(3))?.transition).toBe('lesson-3')
})

it('moves only when the card becomes the screen', async () => {
  const movesOnlyAsAPair = { asPair: 'auto', otherwise: 'none' }

  expect(await cardTransition(2)).toMatchObject(movesOnlyAsAPair)
  expect(await screenTransition(2)).toMatchObject(movesOnlyAsAPair)
})
