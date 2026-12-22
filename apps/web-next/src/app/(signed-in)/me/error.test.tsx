import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import MeFailed from './error'
import MePage from './page'

const openFailed = (retry: () => void): Promise<void> =>
  openSignedIn('/me', async () => <MeFailed retry={retry} />)

const tryAgainButton = (): HTMLElement => screen.getByRole('button', { name: es.lessonsTryAgain() })

const tryAgain = (): Promise<void> => act(async () => void fireEvent.click(tryAgainButton()))

it('is reached when the help language cannot be read', async () => {
  startFakeApi({ sessionStatus: 500 })

  await expect(MePage()).rejects.toThrow('the api answered 500 to /auth/session')
})

it('says under the title that the server could not be reached', async () => {
  startFakeApi()

  await openFailed(vi.fn())

  expect(screen.getByRole('heading', { level: 1, name: es.settingsTitle() })).toBeDefined()
  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('reads Me again at a try', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await tryAgain()

  expect(retry).toHaveBeenCalledOnce()
})

it('reads Me again when the player comes back to the tab', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await comeBackToTheTab()

  expect(retry).toHaveBeenCalledOnce()
})

it('says the settings are being read while a try is unanswered', async () => {
  startFakeApi()
  await openFailed(vi.fn())
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await tryAgain()

  expect(tryAgainButton().getAttribute('aria-busy')).toBe('true')
  expect(screen.getByText(es.settingsLoading())).toBeDefined()
})

it('draws no sign-out', async () => {
  startFakeApi()

  await openFailed(vi.fn())

  expect(screen.queryByRole('button', { name: es.shellSignOut() })).toBeNull()
})
