import { en, es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { lessonRow, openLearn, secondLessonNext, showLessonOfRow } from './openLearn.testSupport'

it('names its lesson in the address', async () => {
  startFakeApi({ learner: secondLessonNext() })
  await openLearn()

  await showLessonOfRow(3)

  expect(window.location.pathname + window.location.search).toBe('/learn?lesson=lesson-3')
})

it('shows its lesson with no trip to the server', async () => {
  startFakeApi({ learner: secondLessonNext() })
  await openLearn()

  await showLessonOfRow(3)

  expect(fakeRouter.push).not.toHaveBeenCalled()
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('is not prefetched, since its page is never asked for', async () => {
  startFakeApi({ learner: secondLessonNext() })

  await openLearn()

  expect(fakeRouter.prefetch).toHaveBeenCalledWith('/me')
  expect(fakeRouter.prefetch).not.toHaveBeenCalledWith('/learn?lesson=lesson-3')
})

it('is marked, and leads nowhere, once its lesson is studied', async () => {
  startFakeApi({ learner: secondLessonNext() })

  await openLearn()

  expect(within(lessonRow(1)).getByText(es.lessonsLessonStudied())).toBeDefined()
  expect(within(lessonRow(1)).queryByRole('link')).toBeNull()
  expect(within(lessonRow(1)).queryByRole('button')).toBeNull()
})

it('is not marked while its lesson is to study', async () => {
  startFakeApi({ learner: secondLessonNext() })

  await openLearn()

  expect(within(lessonRow(3)).getByText('Theme 3').lang).toBe('en')
  expect(within(lessonRow(3)).queryByText(es.lessonsLessonStudied())).toBeNull()
})

it('is written in English alone in the English phase', async () => {
  startFakeApi({ learner: secondLessonNext({ chromePhase: 'english' }) })

  await openLearn()

  const row = screen.getByRole('listitem', { name: en.lessonsLessonTitle({ number: 1 }) })
  expect(within(row).getByText(en.lessonsLessonStudied()).lang).toBe('en')
  expect(within(row).queryByText(es.lessonsLessonStudied())).toBeNull()
})

it('is listed under a heading in English over Spanish in the both phase', async () => {
  startFakeApi({ learner: secondLessonNext({ chromePhase: 'both' }) })

  await openLearn()

  const lessons = `${en.lessonsLessons()} ${es.lessonsLessons()}`
  expect(screen.getByRole('region', { name: lessons })).toBeDefined()
})
