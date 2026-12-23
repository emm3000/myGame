import type { FormEvent, ReactElement, ReactNode } from 'react'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { Button } from '@/design-system/Button'
import { FormAlert } from '@/design-system/FormAlert'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { workingStateOf } from '@/design-system/workingStateOf'

export interface AccountFormProps {
  readonly submitLine: string
  readonly isSending: boolean
  readonly refusalLine: string | undefined
  readonly onSubmit: () => void
  readonly children: ReactNode
}

export function AccountForm(props: AccountFormProps): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  const { submitLine, isSending, refusalLine, onSubmit, children } = props
  const sendingLine = lineLabelOf(catalog.authSending(), language)

  const submit = (event: FormEvent<HTMLFormElement>): void => {
    event.preventDefault()
    onSubmit()
  }

  return (
    <form noValidate onSubmit={submit} className="flex flex-col gap-4">
      {children}
      {refusalLine !== undefined && <FormAlert message={lineLabelOf(refusalLine, language)} />}
      <Button type="submit" tone="go" state={workingStateOf(isSending, sendingLine)}>
        {submitLine}
      </Button>
    </form>
  )
}
