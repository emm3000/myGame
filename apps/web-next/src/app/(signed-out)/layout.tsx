import { redirect } from 'next/navigation'
import type { ReactElement, ReactNode } from 'react'
import { readSession } from '@/api/readApi'
import { SignedOutCopyProvider } from '@/copy/SignedOutCopyProvider'
import { VoiceProvider } from '@/voice/VoiceProvider'
import { DeleteTakesFirst } from './DeleteTakesFirst'

export default async function SignedOutLayout({
  children,
}: {
  readonly children: ReactNode
}): Promise<ReactElement> {
  const session = await readSession()
  if (session === 'open') {
    redirect('/')
  }
  return (
    <VoiceProvider>
      <SignedOutCopyProvider>
        {session === 'none' ? <DeleteTakesFirst>{children}</DeleteTakesFirst> : children}
      </SignedOutCopyProvider>
    </VoiceProvider>
  )
}
