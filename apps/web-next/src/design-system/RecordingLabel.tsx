import type { ReactElement } from 'react'
import { RecordingIcon } from './icons/RecordingIcon'
import type { Label } from './Label'
import { SwitchLabel } from './SwitchLabel'

export interface RecordingLabelProps {
  readonly quiet: Label
  readonly recording: Label
  readonly isRecording: boolean
  readonly timeLeft: string
}

export function RecordingLabel({
  quiet,
  recording,
  isRecording,
  timeLeft,
}: RecordingLabelProps): ReactElement {
  return (
    <SwitchLabel quiet={quiet} active={recording} isActive={isRecording} mark={<RecordingIcon />}>
      <span aria-hidden="true" className="tabular-nums">
        {timeLeft}
      </span>
    </SwitchLabel>
  )
}
