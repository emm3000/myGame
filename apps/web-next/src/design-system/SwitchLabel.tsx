import type { ReactElement, ReactNode } from 'react'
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

export interface SwitchLabelProps {
  readonly quiet: Label
  readonly active: Label
  readonly isActive: boolean
  readonly mark: ReactElement
  readonly children?: ReactNode
}

export function SwitchLabel({
  quiet,
  active,
  isActive,
  mark,
  children,
}: SwitchLabelProps): ReactElement {
  return (
    <span className="grid min-w-0 place-items-center">
      <StackedFace isShown={!isActive}>
        <LabelText label={quiet} />
      </StackedFace>
      <StackedFace isShown={isActive}>
        {isActive ? mark : <span className="size-icon shrink-0" />}
        <LabelText label={active} />
        {children}
      </StackedFace>
    </span>
  )
}
