import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import type { ButtonState } from '@/design-system/ButtonState'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import { workingStateOf } from '@/design-system/workingStateOf'

export interface CheckButtonProps {
  readonly isChecking: boolean
  readonly blockedBy: Label | undefined
}

export function CheckButton({ isChecking, blockedBy }: CheckButtonProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const checking = fixedCopy((catalog) => catalog.reviewChecking())
  const state: ButtonState =
    isChecking || blockedBy === undefined
      ? workingStateOf(isChecking, checking)
      : { kind: 'blocked', reason: blockedBy }
  return (
    <Button type="submit" tone="go" state={state}>
      <LabelText label={fixedCopy((catalog) => catalog.reviewCheck())} />
    </Button>
  )
}
