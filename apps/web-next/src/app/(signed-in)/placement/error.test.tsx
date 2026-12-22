import { es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import PlacementFailed from './error'
import { button, openPlacement, press } from './openPlacement.testSupport'

const openFailed = (retry: () => void): Promise<void> =>
  openSignedIn('/placement', async () => <PlacementFailed retry={retry} />)

it('is reached when the placement cannot be read', async () => {
  startFakeApi({ placementStatus: 500 })

  await expect(openPlacement()).rejects.toThrow('the api answered 500 to /placement')
})

it('says under the title that the placement could not be read', async () => {
  startFakeApi()

  await openFailed(vi.fn())

  expect(screen.getByRole('heading', { level: 1, name: es.placementTitle() })).toBeDefined()
  expect(screen.getByRole('alert').textContent).toBe(es.placementFailed())
})

it('reads the placement again at a try', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await press(es.placementRetry())

  expect(retry).toHaveBeenCalledOnce()
})

it('reads the placement again when the player comes back to the tab', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await comeBackToTheTab()

  expect(retry).toHaveBeenCalledOnce()
})

it('says the placement is being read while a try is unanswered', async () => {
  startFakeApi()
  await openFailed(vi.fn())
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await press(es.placementRetry())

  expect(button(es.placementRetry()).getAttribute('aria-busy')).toBe('true')
  expect(screen.getByText(es.placementLoading())).toBeDefined()
})
