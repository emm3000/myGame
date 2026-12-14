import { en, es } from '@mygame/catalog'
import type { LearnerOverview, TownOverview } from '@mygame/contracts'
import { fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import {
  knownLearner,
  knownPlayer,
  knownTown,
  stubApiClient,
} from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

const servingTownIn = (
  language: CopyLanguage,
  town: Partial<TownOverview> = {},
  learner: Partial<LearnerOverview> = {},
): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    town: async () => ({ ok: true, value: { ...knownTown, ...language, ...town } }),
    learner: async () => ({ ok: true, value: { ...knownLearner, ...language, ...learner } }),
  })

const servingLearnerIn = (language: CopyLanguage, learner: Partial<LearnerOverview>): ApiClient =>
  servingTownIn(language, {}, learner)

const both = (english: string, spanish: string): string => `${english} ${spanish}`

const _headingNamed = (name: string): Promise<HTMLElement> => screen.findByRole('heading', { name })

const paragraphReading = (text: string): Promise<HTMLElement> =>
  screen.findByText((_, element) => element?.tagName === 'P' && element.textContent === text)

const caughtUpWithNewestText: Pick<LearnerOverview, 'nextStep'> = {
  nextStep: {
    kind: 'caughtUp',
    reason: 'lessonsDone',
    text: { id: 'text-31', title: 'The New Shop' },
  },
}

const oneLessonStudied: Pick<LearnerOverview, 'lessons'> = {
  lessons: [
    {
      id: 'lesson-1',
      theme: 'A day in town',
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
    await screen.findByRole('region', { name: both(en.townNextTitle(), es.townNextTitle()) }),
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

const farmBuilt: ApiClient['report'] = async () => ({
  ok: true,
  value: {
    dueCount: 0,
    due: [],
    readFirst: [],
    nextDueAt: null,
    readAt: knownTown.readAt,
    news: [
      {
        kind: 'buildingWorkFinished',
        params: { building: 'farm', level: 2 },
        occurredAt: knownTown.readAt,
      },
    ],
  },
})

it('names the news, its close and its door in English alone in the English phase', async () => {
  renderAppAt('/', { ...servingTownIn(englishPhase), report: farmBuilt })

  expect(await screen.findByRole('region', { name: en.reportNewsTitle() })).toBeDefined()
  expect(screen.getByRole('button', { name: en.reportNewsClose() })).toBeDefined()
  expect(screen.getByRole('link', { name: en.reportNewsAll() })).toBeDefined()
})

it('refuses the close of the news in English under none', async () => {
  renderAppAt('/', {
    ...servingTownIn(noScaffold),
    report: farmBuilt,
    closeReport: async () => 'Unexpected',
  })

  fireEvent.click(await screen.findByRole('button', { name: en.reportNewsClose() }))

  expect(await screen.findByText(en.refusalUnexpected())).toBeDefined()
})

it('writes a caught-up next step in English over Spanish in the both phase', async () => {
  renderAppAt('/', servingTownIn(bothPhase))

  expect(
    await paragraphReading(both(en.reportNoReviewsDue(), es.reportNoReviewsDue())),
  ).toBeDefined()
})

it('counts down to the next review in English over Spanish in the both phase', async () => {
  const nextDueAt = new Date(Date.parse(knownTown.readAt) + 540_000).toISOString()
  renderAppAt('/', servingLearnerIn(bothPhase, { nextDueAt }))

  const timer = await screen.findByRole('timer')

  expect(timer.textContent).toContain(both(en.reviewNextReview(), es.reviewNextReview()))
})

it('keeps Start here in Spanish in the English phase', async () => {
  renderAppAt('/', servingTownIn(englishPhase))

  expect(await screen.findByRole('region', { name: es.todayStartHere() })).toBeDefined()
})
