import type { ReactElement } from 'react'
import { ListenButton } from './ListenButton'
import { TakeControls } from './TakeControls'
import type { MicrophoneDenial } from './useMicrophoneDenial'
import type { ReportPlayOffer } from './usePlayOfferReport'

export interface VoiceControlsProps {
  readonly frame: string
  readonly spokenLines: ReadonlyArray<string>
  readonly denial: MicrophoneDenial
  readonly onPlayOffer?: ReportPlayOffer | undefined
}

function FrameVoiceControls({
  frame,
  spokenLines,
  denial,
  onPlayOffer,
}: VoiceControlsProps): ReactElement {
  return (
    <>
      <ListenButton spokenLines={spokenLines} />
      <TakeControls frame={frame} denial={denial} onPlayOffer={onPlayOffer} />
    </>
  )
}

export function VoiceControls(props: VoiceControlsProps): ReactElement {
  return <FrameVoiceControls key={props.frame} {...props} />
}
