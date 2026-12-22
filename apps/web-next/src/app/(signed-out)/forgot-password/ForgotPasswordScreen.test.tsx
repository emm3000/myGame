import { es } from '@mygame/catalog'
import { cleanup, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedOut } from '@/testing/openSignedOut.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { emailField, press } from '../accountForms.testSupport'
import ForgotPasswordPage from './page'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

const askForLink = async (email: string): Promise<void> => {
  fireEvent.change(emailField(), { target: { value: email } })
  await press(screen.getByRole('button', { name: es.passwordResetRequestSubmit() }))
}

it('confirms a request in the same words for any email', async () => {
  const forgotPassword = vi.fn(() => new Response(null, { status: 202 }))
  startFakeApi({ player: 'signedOut', forgotPasswordAnswer: forgotPassword })
  await openSignedOut(ForgotPasswordPage)
  await askForLink('aldonza@example.com')
  const lineForKnownEmail = screen.getByRole('status').textContent
  cleanup()

  await openSignedOut(ForgotPasswordPage)
  await askForLink('nadie@example.com')

  expect(lineForKnownEmail).toBe(
    'Si ese correo tiene una cuenta y está confirmado, te llegará un enlace que vale una hora.',
  )
  expect(screen.getByRole('status').textContent).toBe(lineForKnownEmail)
  expect(screen.queryByLabelText(es.authEmail())).toBeNull()
  expect(forgotPassword.mock.calls).toEqual([
    [{ email: 'aldonza@example.com' }],
    [{ email: 'nadie@example.com' }],
  ])
})

it('refuses a malformed email without asking the api', async () => {
  const forgotPassword = vi.fn(() => new Response(null, { status: 202 }))
  startFakeApi({ player: 'signedOut', forgotPasswordAnswer: forgotPassword })
  await openSignedOut(ForgotPasswordPage)

  await askForLink('nombre@ejemplo')

  expect(screen.getByText('Escribe un correo válido, como nombre@ejemplo.com.')).toBeDefined()
  expect(emailField().getAttribute('aria-invalid')).toBe('true')
  expect(forgotPassword).not.toHaveBeenCalled()
})

it('stays on the form and says why when the api does not answer', async () => {
  startFakeApi({ isStopped: true })
  await openSignedOut(ForgotPasswordPage)

  await askForLink('aldonza@example.com')

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(emailField()).toHaveProperty('value', 'aldonza@example.com')
})

it('says on the button that the request is being sent', async () => {
  startFakeApi({ player: 'signedOut', forgotPasswordAnswer: () => new Promise(() => undefined) })
  await openSignedOut(ForgotPasswordPage)

  await askForLink('aldonza@example.com')

  expect(
    screen.getByRole('button', {
      name: es.passwordResetRequestSubmit(),
      description: es.authSending(),
    }),
  ).toBeDefined()
})

it('leads back to sign-in', async () => {
  startFakeApi({ player: 'signedOut' })

  await openSignedOut(ForgotPasswordPage)

  const link = screen.getByRole('link', { name: es.authSignInTitle() })
  expect(link.getAttribute('href')).toBe('/sign-in')
})

it('moves the focus to the confirmation', async () => {
  startFakeApi({ player: 'signedOut' })
  await openSignedOut(ForgotPasswordPage)

  await askForLink('aldonza@example.com')

  expect(document.activeElement).toBe(screen.getByRole('status'))
  expect(screen.getByRole('status').getAttribute('tabindex')).toBe('-1')
})

it('does not read the page again once the link is asked for, so the confirmation stays', async () => {
  const api = startFakeApi({ isStopped: true })
  await openSignedOut(ForgotPasswordPage)
  api.isStopped = false

  await askForLink('aldonza@example.com')

  expect(screen.getByRole('status')).toBeDefined()
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('uses no medieval word once the link is asked for', async () => {
  startFakeApi({ player: 'signedOut' })
  await openSignedOut(ForgotPasswordPage)

  await askForLink('aldonza@example.com')

  expect(screen.getByRole('status')).toBeDefined()
  expect(document.body.textContent).not.toMatch(/feudo|vadoalto|señor|reino/i)
})
