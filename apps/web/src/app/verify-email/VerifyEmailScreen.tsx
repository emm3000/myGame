'use client'
import type { ReactElement } from 'react'
import { AccountPanel } from '@/account/AccountPanel'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { FormAlert } from '@/design-system/FormAlert'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { TextLink } from '@/design-system/TextLink'
import { useVerifyEmail } from './useVerifyEmail'

export function VerifyEmailScreen({ token }: { readonly token: string | undefined }): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  const outcome = useVerifyEmail(token)
  const title = catalog.verificationVerifyTitle()

  if (outcome === undefined) {
    return (
      <AccountPanel title={title}>
        <p role="status" className="m-0 font-sans text-body text-ink-muted">
          {catalog.verificationVerifyVerifying()}
        </p>
      </AccountPanel>
    )
  }

  if (outcome.kind === 'refused') {
    return (
      <AccountPanel
        title={title}
        footer={
          <TextLink href="/sign-in" loadsPage>
            {catalog.authSignInTitle()}
          </TextLink>
        }
      >
        <FormAlert message={lineLabelOf(refusalLineOf(catalog, outcome.refusal), language)} />
      </AccountPanel>
    )
  }

  return (
    <AccountPanel title={title}>
      <p role="status" className="m-0 font-sans text-body text-ink">
        {catalog.verificationVerifyVerified()}
      </p>
      <ButtonLink href="/" tone="go" loadsPage>
        {catalog.verificationVerifyToToday()}
      </ButtonLink>
    </AccountPanel>
  )
}
