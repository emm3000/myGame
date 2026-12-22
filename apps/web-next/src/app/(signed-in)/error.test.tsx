import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import type { ReactElement } from 'react'
import { expect, it, vi } from 'vitest'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import SignedInFailed from './error'

const openFailed = (retry: () => void): Promise<void> =>
  openSignedIn('/', async (): Promise<ReactElement> => <SignedInFailed retry={retry} />)

const tryAgainButton = (): HTMLElement => screen.getByRole('button', { name: es.lessonsTryAgain() })

const tryAgain = (): Promise<void> => act(async () => void fireEvent.click(tryAgainButton()))

it('says the lessons could not be read, inside the shell', async () => {
  startFakeApi()

  await openFailed(vi.fn())

  expect(screen.getByRole('main').textContent).toContain(es.todayFailed())
  expect(screen.getByRole('navigation')).toBeDefined()
})

it('reads the screen again at a try', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await tryAgain()

  expect(retry).toHaveBeenCalledOnce()
})

it('reads the screen again when the player comes back to the tab', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await comeBackToTheTab()

  expect(retry).toHaveBeenCalledOnce()
})

it('shows its button working while a try is unanswered', async () => {
  startFakeApi()
  await openFailed(vi.fn())
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await tryAgain()

  expect(tryAgainButton().getAttribute('aria-busy')).toBe('true')
})

it('reads nothing at a try while the api is stopped, and keeps the focus', async () => {
  const api = startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)
  api.isStopped = true
  tryAgainButton().focus()

  await tryAgain()

  expect(retry).not.toHaveBeenCalled()
  expect(document.activeElement).toBe(tryAgainButton())
})
