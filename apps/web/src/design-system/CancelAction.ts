import type { Label } from './Label'

export interface CancelAction {
  readonly label: Label
  readonly accessibleName: Label
  readonly isWaiting: boolean
  readonly workingLine: Label
  readonly onCancel: () => void
}
