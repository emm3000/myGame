import { en } from '@mygame/catalog'
import { ResetPasswordRequestSchema } from '@mygame/contracts'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { SignedOutCopyProvider } from '@/copy/SignedOutCopyProvider'
import { ResetPasswordScreen } from './ResetPasswordScreen'

export const metadata: Metadata = {
  title: en.passwordResetNewPasswordTitle(),
  referrer: 'no-referrer',
}

const { token: tokenSchema } = ResetPasswordRequestSchema.shape

export default async function ResetPasswordPage({
  searchParams,
}: PageProps<'/reset-password'>): Promise<ReactElement> {
  const { token } = await searchParams
  return (
    <SignedOutCopyProvider>
      <ResetPasswordScreen token={tokenSchema.safeParse(token).data} />
    </SignedOutCopyProvider>
  )
}
