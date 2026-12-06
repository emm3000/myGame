import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { workingStateOf } from '../design-system/workingStateOf'

const checkStateOf = (
  isWaiting: boolean,
  checkingLine: Label,
  blockedReason: Label | undefined,
): ButtonState =>
  blockedReason === undefined || isWaiting
    ? workingStateOf(isWaiting, checkingLine)
    : { kind: 'blocked', reason: blockedReason }

export function CheckAction({
  isWaiting,
  blockedReason,
}: {
  readonly isWaiting: boolean
  readonly blockedReason: Label | undefined
}): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const checkingLine = fixedCopy((catalog) => catalog.reviewChecking())
  return (
    <Button type="submit" tone="go" state={checkStateOf(isWaiting, checkingLine, blockedReason)}>
      <LabelText label={fixedCopy((catalog) => catalog.reviewCheck())} />
    </Button>
  )
}
