import { type ReactElement, type ReactNode, useId } from 'react'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'

export interface LearnListProps {
  readonly title: Label
  readonly children: ReactNode
}

export function LearnList({ title, children }: LearnListProps): ReactElement {
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-1">
      <h2 id={titleId} className="m-0 font-sans text-heading text-ink">
        <LabelText label={title} />
      </h2>
      <ul className="m-0 flex list-none flex-col p-0">{children}</ul>
    </section>
  )
}
