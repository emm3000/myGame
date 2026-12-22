import { VerifyEmailRequestSchema } from '@mygame/contracts'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { SignedOutCopyProvider } from '@/copy/SignedOutCopyProvider'
import { VerifyEmailScreen } from './VerifyEmailScreen'

export const metadata: Metadata = { referrer: 'no-referrer' }

export interface VerifyEmailPageProps {
  readonly searchParams: Promise<{ readonly token?: string | string[] }>
}

export default async function VerifyEmailPage({
  searchParams,
}: VerifyEmailPageProps): Promise<ReactElement> {
  const { token } = await searchParams
  const link = VerifyEmailRequestSchema.safeParse({ token })
  return (
    <SignedOutCopyProvider>
      <VerifyEmailScreen token={link.data?.token} />
    </SignedOutCopyProvider>
  )
}
