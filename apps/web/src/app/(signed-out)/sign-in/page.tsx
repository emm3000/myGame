import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { SignInScreen } from './SignInScreen'

export const metadata: Metadata = { title: en.authSignInTitle() }

export default function SignInPage(): ReactElement {
  return <SignInScreen />
}
