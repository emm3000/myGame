import type { ReactElement } from 'react'
import type { PlayerCopy } from '@/copy/PlayerCopy'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import type { ButtonState } from '@/design-system/ButtonState'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import { workingStateOf } from '@/design-system/workingStateOf'
import { CheckButton } from './CheckButton'
import { Hint } from './Hint'
import type { Answer } from './useAnswer'
import type { HintOnRequest } from './useHint'

export interface RecallActionsProps {
  readonly isEmpty: boolean
  readonly answer: Answer
  readonly hint: HintOnRequest
  readonly askHint: () => void
}

const waitForOther = ({ fixedCopy }: PlayerCopy): Label =>
  fixedCopy((catalog) => catalog.placementWaitForOther())

function whatBlocksCheck(isEmpty: boolean, isAsking: boolean, copy: PlayerCopy): Label | undefined {
  if (isAsking) {
    return waitForOther(copy)
  }
  return isEmpty ? copy.fixedCopy((catalog) => catalog.reviewCheckEmpty()) : undefined
}

const hintStateOf = (isChecking: boolean, isAsking: boolean, copy: PlayerCopy): ButtonState =>
  isChecking
    ? { kind: 'blocked', reason: waitForOther(copy) }
    : workingStateOf(
        isAsking,
        copy.chrome((catalog) => catalog.shellSending()),
      )

export function RecallActions({
  isEmpty,
  answer,
  hint,
  askHint,
}: RecallActionsProps): ReactElement {
  const copy = usePlayerCopy()
  const { fixedCopy } = copy
  return (
    <>
      {answer.isNearMiss && (
        <p
          role="status"
          className="m-0 rounded-md bg-surface-sunken px-3 py-2 font-sans text-body text-ink"
        >
          <LabelText label={fixedCopy((catalog) => catalog.reviewNearMiss())} />
        </p>
      )}
      <div className="flex flex-col gap-3">
        <CheckButton
          isChecking={answer.isSending}
          blockedBy={whatBlocksCheck(isEmpty, hint.isAsking, copy)}
        />
        {hint.hint === undefined ? (
          <Button
            type="button"
            tone="outlined"
            state={hintStateOf(answer.isSending, hint.isAsking, copy)}
            onClick={askHint}
          >
            <LabelText label={fixedCopy((catalog) => catalog.reviewAskHint())} />
          </Button>
        ) : (
          <Hint hint={hint.hint} />
        )}
      </div>
    </>
  )
}
