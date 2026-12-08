import type { ReactElement, ReactNode } from 'react'
import { SoundingIcon } from './icons/SoundingIcon'
import type { Label } from './Label'
import { LabelText } from './LabelText'

function StackedFace({
  isShown,
  children,
}: {
  readonly isShown: boolean
  readonly children: ReactNode
}): ReactElement {
  return (
    <span
      aria-hidden={isShown ? undefined : true}
      className={`col-start-1 row-start-1 inline-flex min-w-0 items-center gap-2 ${isShown ? '' : 'invisible'}`}
    >
      {children}
    </span>
  )
}

export interface SoundLabelProps {
  readonly quiet: Label
  readonly sounding: Label
  readonly isSounding: boolean
}

export function SoundLabel({ quiet, sounding, isSounding }: SoundLabelProps): ReactElement {
  return (
    <span className="grid min-w-0 place-items-center">
      <StackedFace isShown={!isSounding}>
        <LabelText label={quiet} />
      </StackedFace>
      <StackedFace isShown={isSounding}>
        {isSounding ? <SoundingIcon /> : <span className="size-icon shrink-0" />}
        <LabelText label={sounding} />
      </StackedFace>
    </span>
  )
}
