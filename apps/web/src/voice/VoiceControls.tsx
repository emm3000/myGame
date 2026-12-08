import type { ReactElement } from 'react'
import { ListenButton } from './ListenButton'
import { TakeControls } from './TakeControls'
import type { MicrophoneDenial } from './useMicrophoneDenial'

export interface VoiceControlsProps {
  readonly frame: string
  readonly spokenLines: ReadonlyArray<string>
  readonly denial: MicrophoneDenial
}

function FrameVoiceControls({ frame, spokenLines, denial }: VoiceControlsProps): ReactElement {
  return (
    <>
      <ListenButton spokenLines={spokenLines} />
      <TakeControls frame={frame} denial={denial} />
    </>
  )
}

export function VoiceControls(props: VoiceControlsProps): ReactElement {
  return <FrameVoiceControls key={props.frame} {...props} />
}
