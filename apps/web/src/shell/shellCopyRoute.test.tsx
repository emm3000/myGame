import { en, es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { assert, expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

const servingLearnerIn = (language: CopyLanguage): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, learner: learnerReadIn(language) })

const shellHeader = async (): Promise<HTMLElement> => {
  const [header] = await screen.findAllByRole('banner')
  assert(header !== undefined)
  return header
}

const backLinkNamed = async (name: string): Promise<HTMLElement> =>
  within(await shellHeader()).findByRole('link', { name })

const ringNamed = (name: string): Promise<HTMLElement> => screen.findByRole('img', { name })

const holdingThreeOfFiveIn = (language: CopyLanguage): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    learner: async () => ({
      ok: true,
      value: {
        ...knownLearner,
        ...language,
        learning: { retainedWords: { count: 3, total: 5 } },
      },
    }),
  })

it('names the way back to Learn in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/learn/texts/text-1', servingLearnerIn(spanishPhase))

  expect(await backLinkNamed(es.shellNavigationLearn())).toBeDefined()
})

it('names the way back to Learn in English over Spanish in the both phase', async () => {
  renderAppAt('/learn/texts/text-1', servingLearnerIn(bothPhase))

  expect(
    await backLinkNamed(`${en.shellNavigationLearn()} ${es.shellNavigationLearn()}`),
  ).toBeDefined()
})

it('names the way back to Learn in English alone in the English phase', async () => {
  renderAppAt('/learn/texts/text-1', servingLearnerIn(englishPhase))

  expect(await backLinkNamed(en.shellNavigationLearn())).toBeDefined()
})

it('names the way back to Learn in English under none', async () => {
  renderAppAt('/learn/texts/text-1', servingLearnerIn(noScaffold))

  expect(await backLinkNamed(en.shellNavigationLearn())).toBeDefined()
})

it('names the retained words in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/', holdingThreeOfFiveIn(spanishPhase))

  expect(await ringNamed(es.shellRetainedWords({ count: 3, total: 5 }))).toBeDefined()
})

it('names the retained words in English and in Spanish in the both phase', async () => {
  renderAppAt('/', holdingThreeOfFiveIn(bothPhase))

  const english = en.shellRetainedWords({ count: 3, total: 5 })
  const spanish = es.shellRetainedWords({ count: 3, total: 5 })

  expect(await ringNamed(`${english} ${spanish}`)).toBeDefined()
})

it('names the retained words in English alone in the English phase', async () => {
  renderAppAt('/', holdingThreeOfFiveIn(englishPhase))

  expect(await ringNamed(en.shellRetainedWords({ count: 3, total: 5 }))).toBeDefined()
})

it('names the retained words in English under none', async () => {
  renderAppAt('/', holdingThreeOfFiveIn(noScaffold))

  expect(await ringNamed(en.shellRetainedWords({ count: 3, total: 5 }))).toBeDefined()
})

it('marks the retained words as Spanish in the Spanish phase', async () => {
  renderAppAt('/', holdingThreeOfFiveIn(spanishPhase))

  const ring = await ringNamed(es.shellRetainedWords({ count: 3, total: 5 }))

  expect(ring.getAttribute('lang')).toBe('es')
})

it('marks the retained words as English under none', async () => {
  renderAppAt('/', holdingThreeOfFiveIn(noScaffold))

  const ring = await ringNamed(en.shellRetainedWords({ count: 3, total: 5 }))

  expect(ring.getAttribute('lang')).toBe('en')
})

it('draws the phase the player signed in with while the learner is still loading', async () => {
  renderAppAt(
    '/learn/texts/text-1',
    stubApiClient({
      currentPlayer: async () => ({ ...knownPlayer, ...englishPhase }),
      learner: () => new Promise(() => {}),
    }),
  )

  expect(await backLinkNamed(en.shellNavigationLearn())).toBeDefined()
})
