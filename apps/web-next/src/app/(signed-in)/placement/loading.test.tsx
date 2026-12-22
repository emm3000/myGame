import { en, es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import PlacementLoading from './loading'

const openLoading = (): Promise<void> =>
  openSignedIn('/placement', async () => <PlacementLoading />)

const loadingLine = (line: string): string | null | undefined =>
  screen.getByText(line).closest('[role="status"]')?.textContent

it('says the placement is loading in Spanish, in the English phase too', async () => {
  startFakeApi({ learner: { ...knownLearner, chromePhase: 'english' } })

  await openLoading()

  expect(loadingLine(es.placementLoading())).toBe(es.placementLoading())
  expect(screen.getByRole('heading', { level: 1, name: es.placementTitle() })).toBeDefined()
})

it('says it in English without Spanish help', async () => {
  startFakeApi({ learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' } })

  await openLoading()

  expect(loadingLine(en.placementLoading())).toBe(en.placementLoading())
})
