import type { ReactElement } from 'react'
import { ConfirmationLine } from '@/account/ConfirmationLine'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { ButtonLink } from '@/design-system/ButtonLink'

export function PasswordChanged(): ReactElement {
  const { catalog } = useSignedOutCopy()
  return (
    <>
      <ConfirmationLine line={catalog.passwordResetNewPasswordChanged()} />
      <ButtonLink href="/sign-in" tone="go">
        {catalog.authSignInTitle()}
      </ButtonLink>
    </>
  )
}
