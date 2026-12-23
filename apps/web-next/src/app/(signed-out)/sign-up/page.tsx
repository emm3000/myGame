import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { SignUpScreen } from './SignUpScreen'

export const metadata: Metadata = { title: en.authSignUpTitle() }

export default function SignUpPage(): ReactElement {
  return <SignUpScreen />
}
