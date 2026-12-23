import type { ReactElement } from 'react'
import { type SendOutcome, signOut } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import type { Address } from '@/design-system/Address'
import { Button } from '@/design-system/Button'
import { FormAlert } from '@/design-system/FormAlert'
import { LabelText } from '@/design-system/LabelText'
import { workingStateOf } from '@/design-system/workingStateOf'
import { useBrowserRecorder } from '@/voice/useBrowserRecorder'

const openSignIn = (): void => {
  const address: Address = '/sign-in'
  window.location.replace(address)
}

export function SignOutButton(): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const recorder = useBrowserRecorder()

  const signOutAndDeleteTakes = async (): Promise<SendOutcome> => {
    const [outcome] = await Promise.all([signOut(), recorder.deleteTakes()])
    return outcome
  }

  const { isSending, outcome, send } = useSend(signOutAndDeleteTakes, openSignIn)
  const isSignInOpening = outcome?.kind === 'accepted'
  const sending = fixedCopy((catalog) => catalog.authSending())
  return (
    <div className="flex flex-col gap-4">
      <span className="-ml-1 flex">
        <Button
          type="button"
          tone="link"
          state={workingStateOf(isSending || isSignInOpening, sending)}
          onClick={send}
        >
          <LabelText label={fixedCopy((catalog) => catalog.shellSignOut())} />
        </Button>
      </span>
      {outcome?.kind === 'refused' && (
        <FormAlert message={fixedCopy((catalog) => refusalLineOf(catalog, outcome.refusal))} />
      )}
    </div>
  )
}
