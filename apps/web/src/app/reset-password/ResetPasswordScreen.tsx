'use client'
import type { ReactElement } from 'react'
import { AccountPanel } from '@/account/AccountPanel'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { LinkRefused } from './LinkRefused'
import { NewPassword } from './NewPassword'

export interface ResetPasswordScreenProps {
  readonly token: string | undefined
}

export function ResetPasswordScreen({ token }: ResetPasswordScreenProps): ReactElement {
  const { catalog } = useSignedOutCopy()
  return (
    <AccountPanel title={catalog.passwordResetNewPasswordTitle()}>
      {token === undefined ? <LinkRefused /> : <NewPassword token={token} />}
    </AccountPanel>
  )
}
