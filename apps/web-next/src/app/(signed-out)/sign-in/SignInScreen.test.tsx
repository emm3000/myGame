import { en, es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  emailField,
  openSignIn,
  passwordField,
  press,
  signInButton,
  typeAccount,
} from '../accountForms.testSupport'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

it.each([
  ['es-ES', es, 'es'],
  ['en-US', en, 'en'],
] as const)(
  'says that the email or the password is wrong in the language of a browser in %s',
  async (browser, catalog, language) => {
    vi.spyOn(navigator, 'language', 'get').mockReturnValue(browser)
    startFakeApi({
      player: 'signedOut',
      signInAnswer: () => refusedWith({ kind: 'InvalidCredentials' }, 401),
    })
    await openSignIn()

    await press(screen.getByRole('button', { name: catalog.authSignInSubmit() }))

    expect(screen.getByRole('alert').textContent).toBe(catalog.refusalInvalidCredentials())
    expect(shownLinesDrawnAlone(catalog.refusalInvalidCredentials(), language)).toHaveLength(1)
  },
)

it('lets the browser fill in a saved account', async () => {
  startFakeApi({ player: 'signedOut' })

  await openSignIn()

  expect(emailField().getAttribute('autocomplete')).toBe('email')
  expect(passwordField().getAttribute('autocomplete')).toBe('current-password')
})

it('says the server did not answer when the api is stopped', async () => {
  startFakeApi({ isStopped: true })
  await openSignIn()
  typeAccount('aldonza@example.com', 'piedra-y-lodo')

  await press(signInButton())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('sends one request for a double click and says it is being sent', async () => {
  const signIn = vi.fn(() => new Promise<Response>(() => undefined))
  startFakeApi({ player: 'signedOut', signInAnswer: signIn })
  await openSignIn()
  typeAccount('aldonza@example.com', 'piedra-y-lodo')

  act(() => {
    signInButton().click()
    signInButton().click()
  })

  expect(signIn).toHaveBeenCalledOnce()
  expect(
    screen.getByRole('button', { name: es.authSignInSubmit(), description: es.authSending() }),
  ).toBeDefined()
})

it('links to the reset of a forgotten password and to sign-up', async () => {
  startFakeApi({ player: 'signedOut' })

  await openSignIn()

  const links = screen.getAllByRole('link').map((link) => link.getAttribute('href'))
  expect(links).toEqual(['/forgot-password', '/sign-up'])
})
