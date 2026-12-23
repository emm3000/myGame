import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { knownLearner, knownPlayer, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openMe } from './openMe.testSupport'

const openIn = async (
  language: Pick<LearnerOverview, 'scaffold' | 'chromePhase'>,
): Promise<void> => {
  startFakeApi({
    player: { ...knownPlayer, ...language },
    learner: { ...knownLearner, ...language },
  })
  await openMe()
}

it('stays in Spanish with Spanish help, in the English phase too', async () => {
  await openIn({ scaffold: 'es', chromePhase: 'english' })

  expect(shownLinesDrawnAlone(es.settingsTitle(), 'es')).toHaveLength(1)
  expect(shownLinesDrawnAlone(es.settingsCardsKept(), 'es')).toHaveLength(1)
  expect(shownLinesDrawnAlone(es.shellSignOut(), 'es')).toHaveLength(1)
  const group = screen.getByRole('group', { name: es.scaffoldLabel() })
  expect(group.closest('[lang]')?.getAttribute('lang')).toBe('es')
})

it('is in English without Spanish help', async () => {
  await openIn({ scaffold: 'none', chromePhase: 'english' })

  expect(shownLinesDrawnAlone(en.settingsTitle(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.settingsCardsKept(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.shellSignOut(), 'en')).toHaveLength(1)
  const group = screen.getByRole('group', { name: en.scaffoldLabel() })
  expect(group.closest('[lang]')?.getAttribute('lang')).toBe('en')
})

it('ends with the sign-out', async () => {
  startFakeApi()

  await openMe()

  expect(screen.getByRole('main').textContent).toMatch(new RegExp(`${es.shellSignOut()}$`))
})
