import { type ReactElement, useState } from 'react'
import { beginPlacement, type SendOutcome, skipPlacement } from '@/api/sendApi'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import { FormAlert } from '@/design-system/FormAlert'
import { LabelText } from '@/design-system/LabelText'
import { offeredActionStateOf } from '@/design-system/offeredActionStateOf'
import { usePlacementSend } from './usePlacementSend'

type Choice = 'start' | 'skip'

export function PlacementOffered(): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const [lastSent, setLastSent] = useState<Choice>()

  const sendChoice = (choice: Choice): Promise<SendOutcome> => {
    setLastSent(choice)
    return choice === 'start' ? beginPlacement() : skipPlacement()
  }

  const { isSending, isRefused, send } = usePlacementSend(sendChoice)
  const waiting = isSending ? lastSent : undefined
  const lines = {
    sending: fixedCopy((catalog) => catalog.placementSending()),
    waitForOther: fixedCopy((catalog) => catalog.placementWaitForOther()),
  }
  return (
    <div className="flex flex-col gap-4 font-sans">
      <p className="m-0 text-body text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.placementOfferedLine())} />
      </p>
      <p className="m-0 text-body text-ink-muted">
        <LabelText label={fixedCopy((catalog) => catalog.placementOfferedSkipLine())} />
      </p>
      {isRefused && <FormAlert message={fixedCopy((catalog) => catalog.refusalUnexpected())} />}
      <Button
        type="button"
        tone="go"
        state={offeredActionStateOf('start', waiting, lines)}
        onClick={() => send('start')}
      >
        <LabelText label={fixedCopy((catalog) => catalog.placementStart())} />
      </Button>
      <Button
        type="button"
        tone="outlined"
        state={offeredActionStateOf('skip', waiting, lines)}
        onClick={() => send('skip')}
      >
        <LabelText label={fixedCopy((catalog) => catalog.placementSkip())} />
      </Button>
    </div>
  )
}
