import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { type MockInstance, vi } from 'vitest'
import { openSignedOut } from '@/testing/openSignedOut.testSupport'
import SignInPage from './sign-in/page'
import SignUpPage from './sign-up/page'

export const openSignIn = (): Promise<void> => openSignedOut(SignInPage)

export const openSignUp = (): Promise<void> => openSignedOut(SignUpPage)

export const emailField = (): HTMLElement => screen.getByLabelText(es.authEmail())

export const passwordField = (): HTMLElement => screen.getByLabelText(es.authPassword())

export const signInButton = (): HTMLElement =>
  screen.getByRole('button', { name: es.authSignInSubmit() })

export const signUpButton = (): HTMLElement =>
  screen.getByRole('button', { name: es.authSignUpSubmit() })

export const typeAccount = (email: string, password: string): void => {
  fireEvent.change(emailField(), { target: { value: email } })
  fireEvent.change(passwordField(), { target: { value: password } })
}

export const press = (button: HTMLElement): Promise<void> =>
  act(async () => void fireEvent.click(button))

export const watchPageLoads = (): MockInstance<(url: string | URL) => void> =>
  vi.spyOn(window.location, 'replace').mockImplementation(() => undefined)
