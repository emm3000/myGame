import { en, es } from '@mygame/catalog'
import type { ApiError } from '@mygame/contracts'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { keepTakes } from '@/testing/fakeTakes.testSupport'
import { refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import ResetPasswordPage, { metadata } from './page'

const useBrowserIn = (language: string): void => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue(language)
}

beforeEach(() => {
  useBrowserIn('es-ES')
  fakeRouter.refresh.mockReset()
})

afterEach(() => {
  vi.restoreAllMocks()
})

const openLink = async (address: { token?: string | string[] }): Promise<void> => {
  const page = await ResetPasswordPage({
    params: Promise.resolve({}),
    searchParams: Promise.resolve(address),
  })
  await act(async () => void render(page))
}

const passwordField = (): HTMLElement =>
  screen.getByLabelText(es.passwordResetNewPasswordPassword())

const choosePassword = async (password: string): Promise<void> => {
  fireEvent.change(passwordField(), { target: { value: password } })
  const button = screen.getByRole('button', { name: es.passwordResetNewPasswordSubmit() })
  await act(async () => void fireEvent.click(button))
}

const openLinkAndChoosePasswordRefusedWith = async (
  kind: 'WeakPassword' | 'TokenInvalid',
): Promise<void> => {
  const refusal: ApiError = { kind }
  startFakeApi({ resetPasswordAnswer: () => refusedWith(refusal) })
  await openLink({ token: 'link-token' })
  await choosePassword('piedra-nueva')
}

const title = (): string | null => screen.getByRole('heading', { level: 1 }).textContent

it('sets the new password with the token of the link', async () => {
  const resetPassword = vi.fn(() => new Response(null, { status: 204 }))
  startFakeApi({ resetPasswordAnswer: resetPassword })
  await openLink({ token: 'link-token' })

  await choosePassword('piedra-nueva')

  expect(screen.getByRole('status').textContent).toBe(
    'Tu contraseña ha cambiado y hemos cerrado todas tus sesiones.',
  )
  expect(screen.queryByLabelText(es.passwordResetNewPasswordPassword())).toBeNull()
  expect(resetPassword.mock.calls).toEqual([[{ token: 'link-token', password: 'piedra-nueva' }]])
})

it('leads to sign-in once the password is changed', async () => {
  startFakeApi()
  await openLink({ token: 'link-token' })

  await choosePassword('piedra-nueva')

  expect(screen.getByRole('link', { name: 'Entra' }).getAttribute('href')).toBe('/sign-in')
})

it('moves the focus to the confirmation', async () => {
  startFakeApi()
  await openLink({ token: 'link-token' })

  await choosePassword('piedra-nueva')

  expect(document.activeElement).toBe(screen.getByRole('status'))
  expect(screen.getByRole('status').getAttribute('tabindex')).toBe('-1')
})

it('says under the field how long the password must be', async () => {
  startFakeApi()

  await openLink({ token: 'link-token' })

  const hint = screen.getByText('Al menos 8 caracteres.').closest('[id]')
  expect(hint).not.toBeNull()
  expect(passwordField().getAttribute('aria-describedby')).toBe(hint?.id)
  expect(passwordField().getAttribute('autocomplete')).toBe('new-password')
})

it('refuses a short password without asking the api', async () => {
  const resetPassword = vi.fn(() => new Response(null, { status: 204 }))
  startFakeApi({ resetPasswordAnswer: resetPassword })
  await openLink({ token: 'link-token' })

  await choosePassword('siete12')

  expect(screen.getByRole('alert').textContent).toBe(
    'Tu contraseña necesita al menos 8 caracteres.',
  )
  expect(resetPassword).not.toHaveBeenCalled()
})

it('says the password is too short when the api answers so', async () => {
  await openLinkAndChoosePasswordRefusedWith('WeakPassword')

  expect(screen.getByRole('alert').textContent).toBe(es.refusalWeakPassword())
  expect(passwordField()).toHaveProperty('value', 'piedra-nueva')
})

it('stays on the form and says why when the api does not answer', async () => {
  startFakeApi({ isStopped: true })
  await openLink({ token: 'link-token' })

  await choosePassword('piedra-nueva')

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(passwordField()).toHaveProperty('value', 'piedra-nueva')
})

it('says on the button that the password is being sent', async () => {
  startFakeApi({ resetPasswordAnswer: () => new Promise(() => undefined) })
  await openLink({ token: 'link-token' })

  await choosePassword('piedra-nueva')

  expect(
    screen.getByRole('button', {
      name: es.passwordResetNewPasswordSubmit(),
      description: es.authSending(),
    }),
  ).toBeDefined()
})

it('offers a new link when the api refuses the link', async () => {
  await openLinkAndChoosePasswordRefusedWith('TokenInvalid')

  expect(screen.getByRole('alert').textContent).toBe(
    'Ese enlace no vale: ha caducado, ya se ha usado o nunca se envió. Pide otro.',
  )
  const link = screen.getByRole('link', { name: 'Pedir otro enlace' })
  expect(link.getAttribute('href')).toBe('/forgot-password')
  expect(screen.queryByLabelText(es.passwordResetNewPasswordPassword())).toBeNull()
})

it('asks for a new link with a full page load, so no old read sets the clock', async () => {
  startFakeApi()
  await openLink({})

  const isOpenedByTheBrowser = fireEvent.click(
    screen.getByRole('link', { name: es.passwordResetNewPasswordNewLink() }),
  )

  expect(isOpenedByTheBrowser).toBe(true)
})

it.each([
  ['no token', {}],
  ['an empty token', { token: '' }],
  ['two tokens', { token: ['first-token', 'second-token'] }],
])('refuses a link with %s without asking the api', async (_, address) => {
  const api = startFakeApi()

  await openLink(address)

  expect(screen.getByRole('alert').textContent).toBe(es.refusalTokenInvalid())
  expect(screen.queryByLabelText(es.passwordResetNewPasswordPassword())).toBeNull()
  expect(api.asked).toEqual([])
})

it('opens for a signed-in visitor too, who keeps the session and the takes', async () => {
  const api = startFakeApi()
  const takes = keepTakes('This is my home.')

  await openLink({ token: 'link-token' })

  expect(title()).toBe('Elige una contraseña nueva')
  expect(api.asked).toEqual([])
  expect([...takes.kept]).toEqual(['This is my home.'])
})

it('draws in English for an English browser', async () => {
  useBrowserIn('en-GB')
  startFakeApi()

  await openLink({ token: 'link-token' })

  expect(title()).toBe(en.passwordResetNewPasswordTitle())
})

it('puts the token in the body of one request, and nowhere else', async () => {
  const log = vi.spyOn(console, 'log')
  const error = vi.spyOn(console, 'error')
  const api = startFakeApi()
  await openLink({ token: 'link-token' })

  await choosePassword('piedra-nueva')

  const kept = JSON.stringify([api.asked, { ...localStorage }, { ...sessionStorage }])
  expect(api.asked).toEqual(['/api/auth/reset-password'])
  expect(kept).not.toMatch(/link-token|piedra-nueva/)
  expect(document.body.innerHTML).not.toContain('link-token')
  expect([...log.mock.calls, ...error.mock.calls]).toEqual([])
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('tells the browser never to send the address of the page, which holds the token', () => {
  expect(metadata.referrer).toBe('no-referrer')
})

it('uses no medieval word', async () => {
  startFakeApi()

  await openLink({ token: 'link-token' })

  expect(document.body.textContent).not.toMatch(/feudo|vadoalto|señor|reino/i)
})
