import type { ButtonState } from '../design-system/ButtonState'
import type { Label } from '../design-system/Label'

export const offeredActionStateOf = <Action>(
  action: Action,
  waiting: Action | undefined,
  sendingLine: Label,
): ButtonState => {
  if (waiting === undefined) {
    return { kind: 'can' }
  }
  return waiting === action
    ? { kind: 'working', line: sendingLine }
    : { kind: 'blocked', reason: sendingLine }
}
