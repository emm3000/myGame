import { en, es } from '@mygame/catalog'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { renderToString } from 'react-dom/server'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import SignedInLayout from '@/app/(signed-in)/layout'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import AppFailed from './error'

const useBrowserIn = (language: string): void => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue(language)
}

beforeEach(() => {
  useBrowserIn('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
})

const tryAgainButton = (): HTMLElement => screen.getByRole('button', { name: es.lessonsTryAgain() })

const tryAgain = (): Promise<void> => act(async () => void fireEvent.click(tryAgainButton()))

const openFailed = (): void => {
  const { rerender } = render(<AppFailed retry={() => void readAgain()} />)
  const readAgain = async (): Promise<void> =>
    rerender(await SignedInLayout({ children: <p>The open screen</p> }))
}

it.each([
  ['es-MX', es],
  ['en-US', en],
  ['fr-FR', en],
])('speaks the language of a browser in %s', (browserLanguage, catalog) => {
  useBrowserIn(browserLanguage)

  render(<AppFailed retry={vi.fn()} />)

  expect(screen.getByRole('alert').textContent).toBe(catalog.refusalUnexpected())
  expect(screen.getByRole('button', { name: catalog.lessonsTryAgain() })).toBeDefined()
})

it('speaks the language picked while signed out over the one of the browser', () => {
  localStorage.setItem('myGame.signedOutLanguage', 'en')

  render(<AppFailed retry={vi.fn()} />)

  expect(screen.getByRole('alert').textContent).toBe(en.refusalUnexpected())
})

it('speaks the language of the browser when its storage is blocked', () => {
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('blocked', 'SecurityError')
  })

  render(<AppFailed retry={vi.fn()} />)

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('draws nothing on the server, which does not know the language', () => {
  expect(renderToString(<AppFailed retry={vi.fn()} />)).toBe('')
})

it('titles the app and draws no navigation bar', () => {
  render(<AppFailed retry={vi.fn()} />)

  expect(screen.getByRole('heading', { level: 1, name: es.shellTitle() })).toBeDefined()
  expect(screen.queryByRole('navigation')).toBeNull()
})

it('opens the page at a try once the api is back', async () => {
  const api = startFakeApi({ isStopped: true })
  openFailed()
  api.isStopped = false

  await tryAgain()

  expect(await screen.findByText('The open screen')).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it('opens the page when the player comes back to the tab once the api is back', async () => {
  const api = startFakeApi({ isStopped: true })
  openFailed()
  api.isStopped = false

  await comeBackToTheTab()

  expect(await screen.findByText('The open screen')).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it.each([
  ['at a try', tryAgain],
  ['when the player comes back to the tab', comeBackToTheTab],
])('keeps the message and the focus %s while the api is still stopped', async (_case, tryOrReturn) => {
  startFakeApi({ isStopped: true })
  openFailed()
  const message = screen.getByRole('alert')
  tryAgainButton().focus()

  await tryOrReturn()

  expect(screen.getByRole('alert')).toBe(message)
  expect(document.activeElement).toBe(tryAgainButton())
  expect(tryAgainButton().getAttribute('aria-busy')).toBeNull()
})

it('reads again at a try with no session, for the read to send the player to sign in', async () => {
  startFakeApi({ player: 'signedOut' })
  const retry = vi.fn()
  render(<AppFailed retry={retry} />)

  await tryAgain()

  expect(retry).toHaveBeenCalledOnce()
})

it('shows its button working while a try is unanswered', async () => {
  vi.stubGlobal('fetch', () => new Promise(() => undefined))
  render(<AppFailed retry={vi.fn()} />)

  await tryAgain()

  expect(tryAgainButton().getAttribute('aria-busy')).toBe('true')
})

it('asks the api for nothing at a return to the tab once the error is gone', async () => {
  const api = startFakeApi()
  const { unmount } = render(<AppFailed retry={vi.fn()} />)
  unmount()

  await comeBackToTheTab()

  expect(api.asked).toEqual([])
})

it('asks the api for nothing until a try or a return to the tab', () => {
  const api = startFakeApi()

  render(<AppFailed retry={vi.fn()} />)

  expect(api.asked).toEqual([])
})
