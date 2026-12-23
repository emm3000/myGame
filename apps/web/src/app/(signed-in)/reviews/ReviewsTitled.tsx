import { type ReactElement, type ReactNode, type Ref, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { focusTargetClass } from '@/design-system/focusTargetClass'
import { LabelText } from '@/design-system/LabelText'

export interface ReviewsTitledProps {
  readonly titleRef?: Ref<HTMLHeadingElement>
  readonly children: ReactNode
}

export function ReviewsTitled({ titleRef, children }: ReviewsTitledProps): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <section aria-labelledby={titleId} className="mx-auto flex w-full max-w-form flex-col gap-6">
      <h1
        id={titleId}
        ref={titleRef}
        tabIndex={-1}
        className={`m-0 font-sans text-display text-ink ${focusTargetClass}`}
      >
        <LabelText label={chrome((catalog) => catalog.reviewTitle())} />
      </h1>
      {children}
    </section>
  )
}
