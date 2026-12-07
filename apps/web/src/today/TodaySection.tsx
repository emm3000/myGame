import { type ReactElement, type ReactNode, useId } from 'react'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'

export interface TodaySectionProps {
  readonly title: Label
  readonly children: ReactNode
}

export function TodaySection({ title, children }: TodaySectionProps): ReactElement {
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-3">
      <h2 id={titleId} className="m-0 font-sans text-heading text-ink">
        <LabelText label={title} />
      </h2>
      {children}
    </section>
  )
}
