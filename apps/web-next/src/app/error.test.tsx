import { en, es } from '@mygame/catalog'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { renderToString } from 'react-dom/server'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import SignedInLayout from '@/app/(signed-in)/layout'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import SignedInFailed from './error'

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
  const { rerender } = render(<SignedInFailed retry={() => void readAgain()} />)
  const readAgain = async (): Promise<void> =>
    rerender(await SignedInLayout({ children: <p>The open screen</p> }))
}

it.each([
  ['es-MX', es],
  ['en-US', en],
  ['fr-FR', en],
])('speaks the language of a browser in %s', (browserLanguage, catalog) => {
  useBrowserIn(browserLanguage)

  render(<SignedInFailed retry={vi.fn()} />)

  expect(screen.getByRole('alert').textContent).toBe(catalog.refusalUnexpected())
  expect(screen.getByRole('button', { name: catalog.lessonsTryAgain() })).toBeDefined()
})

it('speaks the language picked while signed out over the one of the browser', () => {
  localStorage.setItem('myGame.signedOutLanguage', 'en')

  render(<SignedInFailed retry={vi.fn()} />)

  expect(screen.getByRole('alert').textContent).toBe(en.refusalUnexpected())
})

it('speaks the language of the browser when its storage is blocked', () => {
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('blocked', 'SecurityError')
  })

  render(<SignedInFailed retry={vi.fn()} />)

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('draws nothing on the server, which does not know the language', () => {
  expect(renderToString(<SignedInFailed retry={vi.fn()} />)).toBe('')
})

it('titles the app and draws no navigation bar', () => {
  render(<SignedInFailed retry={vi.fn()} />)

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

it('keeps the message and the focus at a try while the api is still stopped', async () => {
  startFakeApi({ isStopped: true })
  openFailed()
  const message = screen.getByRole('alert')
  tryAgainButton().focus()

  await tryAgain()

  expect(screen.getByRole('alert')).toBe(message)
  expect(document.activeElement).toBe(tryAgainButton())
  expect(tryAgainButton().getAttribute('aria-busy')).toBeNull()
})

it('reads again at a try with no session, for the read to send the player to sign in', async () => {
  startFakeApi({ player: 'signedOut' })
  const retry = vi.fn()
  render(<SignedInFailed retry={retry} />)

  await tryAgain()

  expect(retry).toHaveBeenCalledOnce()
})

it('shows its button working while a try is unanswered', async () => {
  vi.stubGlobal('fetch', () => new Promise(() => undefined))
  render(<SignedInFailed retry={vi.fn()} />)

  await tryAgain()

  expect(tryAgainButton().getAttribute('aria-busy')).toBe('true')
})

it('asks the api for nothing until a try', () => {
  const api = startFakeApi()
  render(<SignedInFailed retry={vi.fn()} />)

  window.dispatchEvent(new Event('focus'))

  expect(api.asked).toEqual([])
})
