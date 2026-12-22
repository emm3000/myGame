import { VerifyEmailRequestSchema } from '@mygame/contracts'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { SignedOutCopyProvider } from '@/copy/SignedOutCopyProvider'
import { VerifyEmailScreen } from './VerifyEmailScreen'

export const metadata: Metadata = { referrer: 'no-referrer' }
export const instant = false

const { token: tokenSchema } = VerifyEmailRequestSchema.shape

export default async function VerifyEmailPage({
  searchParams,
}: PageProps<'/verify-email'>): Promise<ReactElement> {
  const { token } = await searchParams
  return (
    <SignedOutCopyProvider>
      <VerifyEmailScreen token={tokenSchema.safeParse(token).data} />
    </SignedOutCopyProvider>
  )
}
