import type { ButtonState } from './ButtonState'
import type { Label } from './Label'

export interface OfferedActionLines {
  readonly sending: Label
  readonly waitForOther: Label
}

export const offeredActionStateOf = <Action>(
  action: Action,
  waiting: Action | undefined,
  lines: OfferedActionLines,
): ButtonState => {
  if (waiting === undefined) {
    return { kind: 'can' }
  }
  return waiting === action
    ? { kind: 'working', line: lines.sending }
    : { kind: 'blocked', reason: lines.waitForOther }
}
