import type { OpenState } from './ButtonState'
import type { Label } from './Label'

export const workingStateOf = (isWorking: boolean, line: Label): OpenState =>
  isWorking ? { kind: 'working', line } : { kind: 'can' }
