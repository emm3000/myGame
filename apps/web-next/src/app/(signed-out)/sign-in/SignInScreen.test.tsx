import { es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openSignIn, press, signInButton, typeAccount } from '../accountForms.testSupport'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

it('says in Spanish that the email or the password is wrong', async () => {
  startFakeApi({
    player: 'signedOut',
    signInAnswer: () => refusedWith({ kind: 'InvalidCredentials' }, 401),
  })
  await openSignIn()
  typeAccount('aldonza@example.com', 'piedra-equivocada')

  await press(signInButton())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalInvalidCredentials())
  expect(shownLinesDrawnAlone(es.refusalInvalidCredentials(), 'es')).toHaveLength(1)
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
