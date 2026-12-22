import type { ReactElement } from 'react'
import { SoundingIcon } from './icons/SoundingIcon'
import type { Label } from './Label'
import { SwitchLabel } from './SwitchLabel'

export interface SoundLabelProps {
  readonly quiet: Label
  readonly sounding: Label
  readonly isSounding: boolean
}

export function SoundLabel({ quiet, sounding, isSounding }: SoundLabelProps): ReactElement {
  return (
    <SwitchLabel quiet={quiet} active={sounding} isActive={isSounding} mark={<SoundingIcon />} />
  )
}
