import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openLearn, secondLessonNext } from './openLearn.testSupport'

const textOf = (number: number): LearnerOverview['texts'][number] => ({
  id: `text-${number}`,
  title: `Text ${number}`,
  fromLessonId: `lesson-${number}`,
})

it('opens its text, titled in English', async () => {
  startFakeApi({ learner: secondLessonNext({ texts: [textOf(1)] }) })

  await openLearn()

  const link = screen.getByRole('link', { name: 'Text 1' })
  expect(link.getAttribute('href')).toBe('/learn/texts/text-1')
  expect(within(link).getByText('Text 1').lang).toBe('en')
})

it('is listed in the order of the api, the newest first', async () => {
  startFakeApi({ learner: secondLessonNext({ texts: [textOf(3), textOf(2), textOf(1)] }) })

  await openLearn()

  const texts = within(screen.getByRole('region', { name: es.lessonsTexts() }))
  expect(texts.getAllByRole('link').map(({ textContent }) => textContent)).toEqual([
    'Text 3',
    'Text 2',
    'Text 1',
  ])
})

it('has no list while no text is open', async () => {
  startFakeApi({ learner: secondLessonNext({ texts: [] }) })

  await openLearn()

  expect(screen.queryByRole('region', { name: es.lessonsTexts() })).toBeNull()
})

it('is listed under a heading in English under none', async () => {
  startFakeApi({
    learner: secondLessonNext({ texts: [textOf(1)], scaffold: 'none', chromePhase: 'english' }),
  })

  await openLearn()

  expect(screen.getByRole('region', { name: en.lessonsTexts() })).toBeDefined()
})
