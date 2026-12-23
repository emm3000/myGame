import type { ReactElement } from 'react'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { FormAlert } from '@/design-system/FormAlert'
import { lineLabelOf } from '@/design-system/lineLabelOf'

export function LinkRefused(): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  return (
    <>
      <FormAlert message={lineLabelOf(catalog.refusalTokenInvalid(), language)} />
      <span className="flex">
        <ButtonLink href="/forgot-password" tone="door" loadsPage>
          {catalog.passwordResetNewPasswordNewLink()}
        </ButtonLink>
      </span>
    </>
  )
}
