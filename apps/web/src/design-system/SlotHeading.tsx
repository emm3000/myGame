import type { ReactElement, ReactNode } from 'react'
import type { Label } from './Label'
import { LabelText } from './LabelText'

export function SlotHeading({
  icon,
  title,
}: {
  readonly icon: ReactNode
  readonly title: Label
}): ReactElement {
  return (
    <span className="flex items-center gap-2">
      {icon}
      <span className="font-sans text-label">
        <LabelText label={title} />
      </span>
    </span>
  )
}
