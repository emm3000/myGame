import type { LearnerOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { NavRow } from '@/design-system/NavRow'

export interface TextRowProps {
  readonly text: LearnerOverview['texts'][number]
}

export function TextRow({ text }: TextRowProps): ReactElement {
  return (
    <li className="border-line border-t pb-3 first:border-t-0">
      <NavRow href={`/learn/texts/${text.id}`}>
        <span lang="en" className="font-sans text-ink text-title">
          {text.title}
        </span>
      </NavRow>
    </li>
  )
}
