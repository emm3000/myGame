import { en, es } from '@mygame/catalog'
import { cleanup, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import SignInPage from '@/app/(signed-out)/sign-in/page'
import SignUpPage from '@/app/(signed-out)/sign-up/page'
import { openSignedOut } from '@/testing/openSignedOut.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { shownLinesDrawnAlone } from './lineDrawnAlone.testSupport'

const useBrowserIn = (language: string): void => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue(language)
}

const blockStorage = (): void => {
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('The operation is insecure.', 'SecurityError')
  })
}

beforeEach(() => {
  startFakeApi({ player: 'signedOut' })
})

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
})

const title = (): string | null => screen.getByRole('heading', { level: 1 }).textContent

const press = (name: string): boolean => fireEvent.click(screen.getByRole('button', { name }))

it.each([
  ['es-MX', 'Entra', 'es'],
  ['es', 'Entra', 'es'],
  ['en-US', 'Sign in', 'en'],
  ['pt-BR', 'Sign in', 'en'],
  ['est', 'Sign in', 'en'],
])('draws the form and marks the page for a browser in %s', async (browser, line, language) => {
  useBrowserIn(browser)

  await openSignedOut(SignInPage)

  expect(title()).toBe(line)
  expect(document.documentElement.lang).toBe(language)
})

it('draws sign-up in English for an English browser', async () => {
  useBrowserIn('en-GB')

  await openSignedOut(SignUpPage)

  expect(title()).toBe('Create your account')
})

it.each([
  ['en-US', 'Español', 'Entra', 'es'],
  ['es-ES', 'English', 'Sign in', 'en'],
])('switches the language of a browser in %s', async (browser, name, line, language) => {
  useBrowserIn(browser)
  await openSignedOut(SignInPage)

  press(name)

  expect(title()).toBe(line)
  expect(document.documentElement.lang).toBe(language)
})

it('keeps the language picked for the next screen', async () => {
  useBrowserIn('en-US')
  await openSignedOut(SignInPage)
  press('Español')
  cleanup()

  await openSignedOut(SignUpPage)

  expect(title()).toBe('Crea tu cuenta')
})

it('ignores a stored value that names no language', async () => {
  useBrowserIn('es-MX')
  localStorage.setItem('myGame.signedOutLanguage', 'fr')

  await openSignedOut(SignInPage)

  expect(title()).toBe('Entra')
})

it('switches the language when the storage is blocked', async () => {
  useBrowserIn('es-AR')
  blockStorage()
  await openSignedOut(SignInPage)

  press('English')

  expect(title()).toBe('Sign in')
})

it('marks the page in English again once the account screens close', async () => {
  useBrowserIn('es-ES')
  await openSignedOut(SignInPage)

  cleanup()

  expect(document.documentElement.lang).toBe('en')
})

it.each([
  ['en-US', en.authEmail(), 'en', 'Español', 'es'],
  ['es-ES', es.authEmail(), 'es', 'English', 'en'],
] as const)(
  'marks each line for a browser in %s with the language it is in',
  async (browser, line, language, switchName, switchLanguage) => {
    useBrowserIn(browser)

    await openSignedOut(SignInPage)

    expect(shownLinesDrawnAlone(line, language)).toHaveLength(1)
    expect(shownLinesDrawnAlone(switchName, switchLanguage)).toHaveLength(1)
  },
)
