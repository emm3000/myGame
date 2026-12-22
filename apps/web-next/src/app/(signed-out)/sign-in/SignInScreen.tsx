'use client'
import { type ReactElement, useState } from 'react'
import { AccountForm } from '@/account/AccountForm'
import { AccountPanel } from '@/account/AccountPanel'
import { EmailField } from '@/account/EmailField'
import { signIn } from '@/api/sendApi'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { TextField } from '@/design-system/TextField'
import { TextLink } from '@/design-system/TextLink'
import { useOpenSession } from '../useOpenSession'

export function SignInScreen(): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const { isSending, outcome, send } = useOpenSession(() => signIn({ email, password }))
  return (
    <AccountPanel
      title={catalog.authSignInTitle()}
      lead={catalog.authTagline()}
      footer={
        <>
          {catalog.authSignInSwitchPrompt()}
          <TextLink href="/sign-up">{catalog.authSignInSwitchLink()}</TextLink>
        </>
      }
    >
      <AccountForm
        submitLine={catalog.authSignInSubmit()}
        isSending={isSending}
        refusal={outcome?.kind === 'refused' ? outcome.refusal : undefined}
        onSubmit={send}
      >
        <EmailField value={email} onChange={setEmail} />
        <TextField
          label={lineLabelOf(catalog.authPassword(), language)}
          name="password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={setPassword}
        />
      </AccountForm>
      <span className="flex">
        <TextLink href="/forgot-password">{catalog.authSignInForgotPassword()}</TextLink>
      </span>
    </AccountPanel>
  )
}
