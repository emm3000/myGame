import { en, es } from '@mygame/catalog'
import type { ApiError } from '@mygame/contracts'
import { fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { type FakeApi, refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  emailField,
  openSignUp,
  passwordField,
  press,
  signUpButton,
  typeAccount,
  watchPageLoads,
} from '../accountForms.testSupport'

const useBrowserIn = (language: string): void => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue(language)
}

beforeEach(() => {
  useBrowserIn('es-ES')
  watchPageLoads()
})

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
})

const openAnswering = async (signUpAnswer: FakeApi['signUpAnswer']): Promise<void> => {
  startFakeApi({ player: 'signedOut', signUpAnswer })
  await openSignUp()
}

const unanswered = (): Promise<Response> => new Promise(() => undefined)

const checkedScaffold = (): string | null =>
  screen.getByRole('radio', { checked: true }).getAttribute('value')

const helpChoice = (): HTMLElement => screen.getByRole('group', { name: es.scaffoldLabel() })

const signUpRefusedWith = async (kind: 'EmailTaken' | 'MalformedEmail'): Promise<void> => {
  const refusal: ApiError = { kind }
  await openAnswering(() => refusedWith(refusal))
  typeAccount('aldonza@example.com', 'piedra-y-lodo')
  await press(signUpButton())
}

it.each([
  ['EmailTaken', es.refusalEmailTaken()],
  ['MalformedEmail', es.refusalMalformedEmail()],
] as const)('marks the email when the api answers %s', async (kind, line) => {
  await signUpRefusedWith(kind)

  expect(screen.getByText(line)).toBeDefined()
  expect(emailField().getAttribute('aria-invalid')).toBe('true')
  expect(passwordField().getAttribute('aria-invalid')).toBe('false')
  expect(screen.queryByRole('alert')).toBeNull()
})

it.each([
  [
    'a password shorter than eight characters',
    'aldonza@example.com',
    'piedra7',
    'password',
    es.refusalWeakPassword(),
  ],
  ['an email with no domain', 'aldonza', 'piedra-y-lodo', 'email', es.refusalMalformedEmail()],
])('refuses %s without asking the api', async (_, email, password, field, line) => {
  const signUp = vi.fn(() => Response.json({}))
  await openAnswering(signUp)
  typeAccount(email, password)

  await press(signUpButton())

  const marked = field === 'email' ? emailField() : passwordField()
  expect(screen.getByText(line)).toBeDefined()
  expect(marked.getAttribute('aria-invalid')).toBe('true')
  expect(signUp).not.toHaveBeenCalled()
})

it('forgets what was wrong once a corrected form is sent', async () => {
  await openAnswering(unanswered)
  typeAccount('aldonza', 'piedra7')
  await press(signUpButton())
  typeAccount('aldonza@example.com', 'piedra-y-lodo')

  await press(signUpButton())

  expect(emailField().getAttribute('aria-invalid')).toBe('false')
  expect(passwordField().getAttribute('aria-invalid')).toBe('false')
})

it('says over the button what belongs to no field', async () => {
  const api = startFakeApi({ player: 'signedOut' })
  await openSignUp()
  api.isStopped = true
  typeAccount('aldonza@example.com', 'piedra-y-lodo')

  await press(signUpButton())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('asks only for an email, a password and the help language', async () => {
  const signUp = vi.fn(() => Response.json({}))
  await openAnswering(signUp)
  typeAccount('aldonza@example.com', 'piedra-y-lodo')

  await press(signUpButton())

  expect(signUp.mock.calls).toEqual([
    [{ email: 'aldonza@example.com', password: 'piedra-y-lodo', scaffold: 'es' }],
  ])
  expect(screen.getAllByRole('textbox')).toEqual([emailField()])
})

it('sends the help language picked', async () => {
  const signUp = vi.fn(() => Response.json({}))
  await openAnswering(signUp)
  typeAccount('aldonza@example.com', 'piedra-y-lodo')
  fireEvent.click(screen.getByRole('radio', { name: es.scaffoldNone() }))

  await press(signUpButton())

  expect(signUp.mock.calls).toEqual([[expect.objectContaining({ scaffold: 'none' })]])
})

it.each([
  ['es-CO', 'es'],
  ['en-US', 'none'],
])('offers the help language of a browser in %s', async (browser, scaffold) => {
  useBrowserIn(browser)

  await openAnswering(unanswered)

  expect(checkedScaffold()).toBe(scaffold)
})

it('offers the help language of the language switched to', async () => {
  useBrowserIn('en-US')
  await openAnswering(unanswered)

  fireEvent.click(screen.getByRole('button', { name: 'Español' }))

  expect(checkedScaffold()).toBe('es')
})

it('keeps the help language as it was picked while the form is being sent', async () => {
  await openAnswering(unanswered)
  typeAccount('aldonza@example.com', 'piedra-y-lodo')
  await press(signUpButton())

  fireEvent.click(screen.getByRole('radio', { name: es.scaffoldNone() }))

  expect(helpChoice().getAttribute('aria-disabled')).toBe('true')
  expect(checkedScaffold()).toBe('es')
})

it.each([
  ['es-ES', es, 'es'],
  ['en-US', en, 'en'],
] as const)(
  'says under the choice that it can change later, for a browser in %s',
  async (browser, catalog, language) => {
    useBrowserIn(browser)

    await openAnswering(unanswered)

    const [line] = shownLinesDrawnAlone(catalog.authSignUpScaffoldChange(), language)
    const choice = screen.getByRole('group', { name: catalog.scaffoldLabel() })
    expect(line).toBeDefined()
    expect(choice.nextElementSibling?.contains(line ?? null)).toBe(true)
  },
)

it('says on the button that the form is being sent', async () => {
  await openAnswering(unanswered)
  typeAccount('aldonza@example.com', 'piedra-y-lodo')

  await press(signUpButton())

  expect(
    screen.getByRole('button', { name: es.authSignUpSubmit(), description: es.authSending() }),
  ).toBeDefined()
})

it('lets the browser offer an email and a new password', async () => {
  await openAnswering(unanswered)

  expect(emailField().getAttribute('autocomplete')).toBe('email')
  expect(passwordField().getAttribute('autocomplete')).toBe('new-password')
})
