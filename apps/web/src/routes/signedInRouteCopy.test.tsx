import { en, es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

const neverAnswering = <Answer,>(): Promise<Answer> => new Promise(() => undefined)

const servingLearnerIn = (language: CopyLanguage, overrides: Partial<ApiClient> = {}): ApiClient =>
  stubApiClient({
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    learner: learnerReadIn(language),
    ...overrides,
  })

const signedInWhileLearnerLoads = (language: CopyLanguage): ApiClient =>
  stubApiClient({
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    learner: neverAnswering,
  })

const loadingLine = async (): Promise<string | null> =>
  (await screen.findByRole('status')).textContent

it('reads Today in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/', signedInWhileLearnerLoads(spanishPhase))

  expect(await loadingLine()).toBe(es.lessonsLoading())
})

it('reads Today in English under none', async () => {
  renderAppAt('/', signedInWhileLearnerLoads(noScaffold))

  expect(await loadingLine()).toBe(en.lessonsLoading())
})

it('reads the lessons in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', signedInWhileLearnerLoads(bothPhase))

  expect(await loadingLine()).toBe(`${en.lessonsLoading()} ${es.lessonsLoading()}`)
})

it('reads a lesson in English under none', async () => {
  renderAppAt('/learn/lessons/lesson-1', signedInWhileLearnerLoads(noScaffold))

  expect(await loadingLine()).toBe(en.lessonsLoading())
})

it('reads a text in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/learn/texts/text-1', servingLearnerIn(spanishPhase, { text: neverAnswering }))

  expect(await loadingLine()).toBe(es.lessonsLoading())
})

it('reads a lesson in English alone in the English phase while its way on loads', async () => {
  renderAppAt(
    '/learn/lessons/lesson-1',
    servingLearnerIn(englishPhase, { reviews: neverAnswering }),
  )

  expect(await loadingLine()).toBe(en.lessonsLoading())
})

it('reads a lesson in English under none while its way on loads', async () => {
  renderAppAt('/learn/lessons/lesson-1', servingLearnerIn(noScaffold, { reviews: neverAnswering }))

  expect(await loadingLine()).toBe(en.lessonsLoading())
})

it('keeps the placement loading line in Spanish in the English phase', async () => {
  renderAppAt('/placement', servingLearnerIn(englishPhase, { placement: neverAnswering }))

  expect(await loadingLine()).toBe(es.placementLoading())
})

it('reads the placement in English under none', async () => {
  renderAppAt('/placement', servingLearnerIn(noScaffold, { placement: neverAnswering }))

  expect(await loadingLine()).toBe(en.placementLoading())
})
