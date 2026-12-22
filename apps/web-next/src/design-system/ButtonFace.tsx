import type { ReactElement, ReactNode } from 'react'
import type { ButtonState } from './ButtonState'
import { LockIcon } from './icons/LockIcon'
import { LabelText } from './LabelText'
import { WorkingDots } from './WorkingDots'

export function ButtonFace({
  state,
  workingLineId,
  children,
}: {
  readonly state: ButtonState
  readonly workingLineId: string
  readonly children: ReactNode
}): ReactElement {
  switch (state.kind) {
    case 'can':
      return <>{children}</>
    case 'working':
      return (
        <>
          <span className="sr-only">{children}</span>
          <WorkingDots />
          <span id={workingLineId} aria-hidden="true">
            <LabelText label={state.line} />
          </span>
        </>
      )
    case 'blocked':
    case 'marked':
      return (
        <>
          <LockIcon sizeClass="size-icon-small" />
          <span className="min-w-0">{children}</span>
        </>
      )
  }
}
