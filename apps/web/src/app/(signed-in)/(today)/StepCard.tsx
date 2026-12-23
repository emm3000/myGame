import { type ReactElement, type ReactNode, useId } from 'react'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'

export interface StepCardProps {
  readonly title: Label
  readonly line: Label
  readonly children: ReactNode
}

export function StepCard({ title, line, children }: StepCardProps): ReactElement {
  const titleId = useId()
  return (
    <section
      aria-labelledby={titleId}
      className="flex flex-col gap-3 rounded-lg bg-surface-raised p-5 font-sans text-ink"
    >
      <h2 id={titleId} className="m-0 text-meta text-ink-muted">
        <LabelText label={title} />
      </h2>
      <p className="m-0 text-title wrap-anywhere">
        <LabelText label={line} />
      </p>
      {children}
    </section>
  )
}
