import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { ForgotPasswordScreen } from './ForgotPasswordScreen'

export const metadata: Metadata = { title: en.passwordResetRequestTitle() }

export default function ForgotPasswordPage(): ReactElement {
  return <ForgotPasswordScreen />
}
