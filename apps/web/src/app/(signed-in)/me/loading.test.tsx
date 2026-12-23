import { en, es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import MeLoading from './loading'

const openLoading = (): Promise<void> => openSignedIn('/me', async () => <MeLoading />)

it('says under the title that the settings are being read', async () => {
  startFakeApi()

  await openLoading()

  expect(screen.getByRole('heading', { level: 1, name: es.settingsTitle() })).toBeDefined()
  expect(screen.getByRole('status').textContent).toBe(es.settingsLoading())
})

it('says it in English without Spanish help', async () => {
  startFakeApi({ learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' } })

  await openLoading()

  expect(screen.getByRole('status').textContent).toBe(en.settingsLoading())
})
