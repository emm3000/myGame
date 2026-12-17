import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

const servingLearnerIn = (
  language: CopyLanguage,
  learner: Partial<LearnerOverview> = {},
): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    learner: async () => ({ ok: true, value: { ...knownLearner, ...language, ...learner } }),
  })

const both = (english: string, spanish: string): string => `${english} ${spanish}`

const paragraphReading = (text: string): Promise<HTMLElement> =>
  screen.findByText((_, element) => element?.tagName === 'P' && element.textContent === text)

const caughtUpWithNewestText: Pick<LearnerOverview, 'nextStep'> = {
  nextStep: {
    kind: 'caughtUp',
    reason: 'lessonsDone',
    text: { id: 'text-31', title: 'The New Shop', fromLessonId: 'lesson-31' },
  },
}

const oneLessonStudied: Pick<LearnerOverview, 'lessons'> = {
  lessons: [
    {
      id: 'lesson-1',
      theme: 'A day in town',
      topic: 'dayToDay',
      isStudied: true,
      isRetained: false,
      words: [],
      enteringWordCount: 0,
    },
  ],
}

it('titles the next step in English over Spanish in the both phase', async () => {
  renderAppAt('/', servingLearnerIn(bothPhase, oneLessonStudied))

  expect(
    await screen.findByRole('region', { name: both(en.todayNextTitle(), es.todayNextTitle()) }),
  ).toBeDefined()
})

it('titles Read more in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/', servingLearnerIn(spanishPhase, caughtUpWithNewestText))

  expect(await screen.findByRole('region', { name: es.todayKeepGoing() })).toBeDefined()
})

it('titles Read more in English under none', async () => {
  renderAppAt('/', servingLearnerIn(noScaffold, caughtUpWithNewestText))

  expect(await screen.findByRole('region', { name: en.todayKeepGoing() })).toBeDefined()
})

it('marks the newest text title as English in the Spanish phase', async () => {
  renderAppAt('/', servingLearnerIn(spanishPhase, caughtUpWithNewestText))

  expect((await screen.findByText('The New Shop')).getAttribute('lang')).toBe('en')
})

it('writes a caught-up next step in English over Spanish in the both phase', async () => {
  renderAppAt('/', servingLearnerIn(bothPhase))

  expect(await paragraphReading(both(en.reviewNoneDue(), es.reviewNoneDue()))).toBeDefined()
})

it('counts down to the next review in English over Spanish in the both phase', async () => {
  const nextDueAt = new Date(Date.parse(knownLearner.readAt) + 540_000).toISOString()
  renderAppAt('/', servingLearnerIn(bothPhase, { nextDueAt }))

  const timer = await screen.findByRole('timer')

  expect(timer.textContent).toContain(both(en.reviewNextReview(), es.reviewNextReview()))
})

it('keeps Start here in Spanish in the English phase', async () => {
  renderAppAt('/', servingLearnerIn(englishPhase))

  expect(await screen.findByRole('region', { name: es.todayStartHere() })).toBeDefined()
})
