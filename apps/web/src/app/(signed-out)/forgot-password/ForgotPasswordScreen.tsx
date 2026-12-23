'use client'
import { ForgotPasswordRequestSchema } from '@mygame/contracts'
import { type ReactElement, useState } from 'react'
import { AccountForm } from '@/account/AccountForm'
import { AccountPanel } from '@/account/AccountPanel'
import { ConfirmationLine } from '@/account/ConfirmationLine'
import { EmailField } from '@/account/EmailField'
import { forgotPassword } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { TextLink } from '@/design-system/TextLink'

export function ForgotPasswordScreen(): ReactElement {
  const { catalog } = useSignedOutCopy()
  const [email, setEmail] = useState('')
  const [isMalformed, setIsMalformed] = useState(false)
  const [isSent, setIsSent] = useState(false)
  const showConfirmation = (): void => setIsSent(true)
  const { isSending, outcome, send } = useSend(() => forgotPassword({ email }), showConfirmation)
  const refusalLine =
    outcome?.kind === 'refused' ? refusalLineOf(catalog, outcome.refusal) : undefined

  const submit = (): void => {
    const isEmail = ForgotPasswordRequestSchema.safeParse({ email }).success
    setIsMalformed(!isEmail)
    if (isEmail) {
      send()
    }
  }

  return (
    <AccountPanel
      title={catalog.passwordResetRequestTitle()}
      footer={<TextLink href="/sign-in">{catalog.authSignInTitle()}</TextLink>}
    >
      {isSent ? (
        <ConfirmationLine line={catalog.passwordResetRequestConfirmation()} />
      ) : (
        <AccountForm
          submitLine={catalog.passwordResetRequestSubmit()}
          isSending={isSending}
          refusalLine={refusalLine}
          onSubmit={submit}
        >
          <EmailField
            value={email}
            onChange={setEmail}
            error={isMalformed ? catalog.refusalMalformedEmail() : undefined}
          />
        </AccountForm>
      )}
    </AccountPanel>
  )
}
