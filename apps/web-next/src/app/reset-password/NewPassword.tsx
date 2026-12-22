import { ResetPasswordRequestSchema } from '@mygame/contracts'
import { type ReactElement, useState } from 'react'
import { AccountForm } from '@/account/AccountForm'
import { type Refusal, resetPassword } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { TextField } from '@/design-system/TextField'
import { LinkRefused } from './LinkRefused'
import { PasswordChanged } from './PasswordChanged'

const { password: passwordSchema } = ResetPasswordRequestSchema.shape

export function NewPassword({ token }: { readonly token: string }): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  const [password, setPassword] = useState('')
  const [isTooShort, setIsTooShort] = useState(false)
  const [isChanged, setIsChanged] = useState(false)
  const showConfirmation = (): void => setIsChanged(true)
  const { isSending, outcome, send } = useSend(
    () => resetPassword({ token, password }),
    showConfirmation,
  )

  const submit = (): void => {
    const isLongEnough = passwordSchema.safeParse(password).success
    setIsTooShort(!isLongEnough)
    if (isLongEnough) {
      send()
    }
  }

  if (isChanged) {
    return <PasswordChanged />
  }

  const apiRefusal = outcome?.kind === 'refused' ? outcome.refusal : undefined
  if (apiRefusal?.kind === 'TokenInvalid') {
    return <LinkRefused />
  }

  const refusal: Refusal | undefined = isTooShort ? { kind: 'WeakPassword' } : apiRefusal
  return (
    <AccountForm
      submitLine={catalog.passwordResetNewPasswordSubmit()}
      isSending={isSending}
      refusalLine={refusal && refusalLineOf(catalog, refusal)}
      onSubmit={submit}
    >
      <TextField
        label={lineLabelOf(catalog.passwordResetNewPasswordPassword(), language)}
        name="new-password"
        type="password"
        autoComplete="new-password"
        value={password}
        onChange={setPassword}
        hint={lineLabelOf(catalog.passwordResetNewPasswordPasswordHint(), language)}
      />
    </AccountForm>
  )
}
